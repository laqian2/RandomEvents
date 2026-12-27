package me.qian2.events;

import me.qian2.shared.Chest;
import me.qian2.shared.Text;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 舞台上的駐唱樂團：從外面走進來、坐好、一首接一首，右鍵可以點歌，演完走出去。 */
final class Stage extends Show {
    /** 坐的位置在舞台左右幾格，中間先坐。 */
    static final double[] WIDE = {0, -1.9, 1.9, -3.7, 3.7, -5.4, 5.4};
    /** 至少從幾步外走過來。 */
    static final int AWAY = 9;
    private static final int BEAT = 10;

    private static final class One {
        /** 樂手會什麼，來聽的人是 null。 */
        final Library.Player who;
        final String walks, sits, claps;
        final Location spot;
        final List<Location> path;
        final float yaw;
        Model.Puppet it, old;
        /** 走了幾格。負的是還沒輪到他出發。 */
        double gone;
        int noted = -100, faded = -1;
        boolean there, leaving;
        /** 來聽的人：再聽幾首走、拍手拍到什麼時候。 */
        int songs, clap = -1;

        One(Library.Player who, Location spot, List<Location> path, float yaw, double wait) {
            this(who, who.walks(), who.sits().equals("same") ? who.walks() : who.sits(), "", spot, path, yaw, wait);
        }

        One(Library.Player who, String walks, String sits, String claps, Location spot, List<Location> path, float yaw, double wait) {
            this.who = who;
            this.walks = walks;
            this.sits = sits;
            this.claps = claps;
            this.spot = spot;
            this.path = path;
            this.yaw = yaw;
            gone = -wait;
        }
    }

    /** 點歌的人，自己挑的就沒有名字。 */
    private record Wish(String id, UUID who, String name) {}

    final Stages.Place place;
    private final List<One> all = new ArrayList<>(), crowd = new ArrayList<>(), free = new ArrayList<>();
    private final Deque<Wish> line = new ArrayDeque<>();
    private final Deque<String> sung = new ArrayDeque<>();
    private final Set<UUID> told = new HashSet<>();
    private final boolean asked;
    private Wish now;
    private Song song;
    /** 改給整團演奏的音。 */
    private List<Beat> tune = List.of();
    private int next, start, played, quiet, invite;
    private final Shine shine;
    private boolean going, home;

    static Stage find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Stages.Place place = plugin.stages.nearest(who.getLocation(), 64);
        if (place == null || plugin.stages.on(place) != null) return null;
        Location at = place.at();
        Way way = new Way(at);
        List<Library.Player> band = band(plugin, p.kind(), !place.spots().isEmpty());
        List<Location> spots = spots(way, at, WIDE);
        if (!place.spots().isEmpty()) {
            spots = new ArrayList<>();
            // 後來被擋住走不到的，那個人就不來
            for (Stages.Spot o : place.spots()) {
                Way.Cell c = way.at(o.x(), o.y(), o.z());
                spots.add(c == null ? null : new Location(at.getWorld(), o.x(), c.feet(), o.z(), o.yaw(), 0));
            }
            if (spots.stream().allMatch(java.util.Objects::isNull)) return null;
        }
        if (spots.isEmpty() || band.isEmpty()) return null;
        // 從沒人看得到的地方走進來，近的先挑
        List<Way.Cell> far = new ArrayList<>(way.all.stream().filter(c -> c.steps() >= AWAY).toList());
        Way.Cell from = null;
        for (int i = 0; i < far.size() && from == null; i += Math.max(3, far.size() / 250)) {
            Way.Cell c = far.get(i);
            if (c.steps() >= 14 && Ground.hidden(at.getWorld(), c.x() + 0.5, c.feet(), c.z() + 0.5, 2.2, p.num("view", 1.2, plugin.rng) * 64 + 2)) from = c;
        }
        // 管理員叫來看的，沒有藏得住的地方就從最遠的那邊走過來
        if (from == null && who.asked() && !far.isEmpty()) from = far.get(far.size() - 1);
        return from == null ? null : new Stage(plugin, p, place, way, from, band, spots, who.asked());
    }

    /** 事件的 band 寫了誰就是誰，照順序坐，中間的先。 */
    static List<Library.Player> band(EventsPlugin plugin, Kind k, boolean full) {
        List<Library.Player> l = new ArrayList<>();
        List<String> who = new ArrayList<>(k == null ? List.of() : k.lines("", "band"));
        // 自己一個一個點位置的才請得到這些人
        if (k != null && full) who.addAll(k.lines("", "more"));
        for (String s : who) {
            Library.Player x = plugin.library.players.get(s);
            if (x != null && !x.sits().equals("none")) l.add(x);
        }
        return l;
    }

    /** 舞台上坐得下的位置，左右排開。 */
    static List<Location> spots(Way way, Location at, double[] wide) {
        List<Location> l = new ArrayList<>();
        double r = Math.toRadians(at.getYaw());
        for (double d : wide) {
            // 牆壁卡到的話往中間靠一點
            for (double k : new double[]{1, 0.88}) {
                double x = at.getX() + Math.cos(r) * d * k, z = at.getZ() + Math.sin(r) * d * k;
                Way.Cell c = way.at(x, at.getY(), z);
                if (c == null || c.steps() > Math.abs(d) * 2 + 3) continue;
                Location q = new Location(at.getWorld(), x, c.feet(), z);
                if (l.stream().anyMatch(o -> flat(o, q) < 1.5)) continue;
                l.add(q);
                break;
            }
        }
        return l;
    }

    private Stage(EventsPlugin plugin, Kind.Pick p, Stages.Place place, Way way, Way.Cell from, List<Library.Player> band, List<Location> spots, boolean asked) {
        super(plugin, p, place.at());
        this.place = place;
        this.asked = asked;
        List<One> in = new ArrayList<>();
        for (int i = 0; i < Math.min(band.size(), spots.size()); i++) {
            Library.Player who = band.get(i);
            Location s = spots.get(i);
            if (s == null) continue;
            Float yaw = facing(way, who, s, place.spots().isEmpty() ? place.yaw() : s.getYaw(), center);
            // 兩邊都放不下大的樂器，這個人就不來
            if (yaw == null) continue;
            in.add(new One(who, s, way.path(from, s), yaw, 0));
        }
        // 坐外側的先走，才不會從坐好的人身上穿過去
        in.sort(java.util.Comparator.comparingDouble((One o) -> place.spots().isEmpty() ? -flat(o.spot, center) : -o.path.size()));
        for (int i = 0; i < in.size(); i++) {
            in.get(i).gone = -i * 2.0;
            all.add(in.get(i));
        }
        seats(way, from);
        // 光圍著真的有坐人的範圍
        double r = Math.toRadians(place.yaw()), sx = Math.cos(r), sz = Math.sin(r), a = 0, b = 0;
        for (One o : all) {
            double d = (o.spot.getX() - center.getX()) * sx + (o.spot.getZ() - center.getZ()) * sz;
            a = Math.min(a, d);
            b = Math.max(b, d);
        }
        Location mid = center.clone().add(sx * (a + b) / 2, 0, sz * (a + b) / 2);
        mid.setYaw(place.yaw());
        shine = pick.yes("glow") ? new Shine(mid, (b - a) / 2, pick, rng) : null;
    }

    /** 坐在這裡要朝哪邊。鋼琴這種大的側著放，往比較空的那一邊轉，兩邊都放不下就是 null。 */
    static Float facing(Way way, Library.Player who, Location s, float yaw, Location middle) {
        if (who.turn() == 0) return yaw;
        boolean left = room(way, s, yaw + who.turn()), right = room(way, s, yaw - who.turn());
        if (!left && !right) return null;
        double side = (s.getX() - middle.getX()) * -Math.sin(Math.toRadians(yaw + who.turn())) + (s.getZ() - middle.getZ()) * Math.cos(Math.toRadians(yaw + who.turn()));
        return yaw + (float) (left && (side >= 0 || !right) ? who.turn() : -who.turn());
    }

    /** 先替來聽的人挑好位置和路線。free 是還沒有人用的。 */
    private void seats(Way way, Way.Cell from) {
        List<String> looks = pick.list("guests");
        int most = (int) Math.round(num("crowd", 0));
        if (looks.isEmpty() || most <= 0) return;
        double r = Math.toRadians(place.yaw()), fx = -Math.sin(r), fz = Math.cos(r), front = Math.max(0, all.stream().mapToDouble(o -> (o.spot.getX() - center.getX()) * fx + (o.spot.getZ() - center.getZ()) * fz).max().orElse(0));
        List<Way.Cell> near = new ArrayList<>(way.all.stream().filter(c -> {
            double x = c.x() + 0.5 - center.getX(), z = c.z() + 0.5 - center.getZ(), ahead = x * fx + z * fz - front, side = Math.abs(x * fz - z * fx);
            return ahead > 2.6 && ahead < 8 && side < ahead * 0.9 + 1 && Math.abs(c.feet() - center.getY()) < 1.6 && world.getBlockAt(c.x(), c.y(), c.z()).isEmpty();
        }).toList());
        Collections.shuffle(near, rng);
        for (Way.Cell c : near) {
            if (free.size() >= most + 2) break;
            Location q = new Location(world, c.x() + rng.nextDouble(0.3, 0.7), c.feet(), c.z() + rng.nextDouble(0.3, 0.7));
            if (free.stream().anyMatch(o -> flat(o.spot, q) < 1.4) || all.stream().anyMatch(o -> flat(o.spot, q) < 1.8)) continue;
            String[] w = looks.get(rng.nextInt(looks.size())).trim().split("\\s+");
            if (w.length < 2 || !java.util.Arrays.stream(w).allMatch(plugin.library.models::containsKey)) continue;
            float yaw = Ground.yaw(center.getX() - q.getX(), center.getZ() - q.getZ()) + rng.nextInt(-12, 13);
            free.add(new One(null, w[0], w[1], w.length > 2 ? w[2] : w[1], q, way.path(from, q), yaw, 0));
        }
        seated = Math.min(most, free.size());
    }

    private int seated;

    /** 有人路過聽到就過來，聽幾首再走。 */
    private void crowd() {
        for (One o : crowd) {
            if (o.old != null) drop(o.old);
            o.old = null;
            if (o.it != null) o.it.pose(age);
            if (o.there && !o.leaving && o.clap >= 0) {
                if (age % 4 == 0 && !o.claps.equals(o.sits) && rng.nextInt(3) > 0) plugin.noise.play(o.it.at.clone().add(0, 1.2, 0), "minecraft:block.bamboo.hit 0.45 1.5~1.9");
                if (age >= o.clap) {
                    o.clap = -1;
                    change(o, o.sits, o.yaw);
                    if (--o.songs <= 0 || home) go(o, rng.nextInt(4));
                }
            }
            if (home && o.there && !o.leaving && o.clap < 0) go(o, 3 + rng.nextInt(10));
        }
        crowd.removeIf(o -> {
            if (o.faded < 0 || age < o.faded) return false;
            drop(o.it);
            return true;
        });
        // 還沒出門就收工了，就不用來了
        if (home) crowd.removeIf(o -> o.it == null);
        if (age % BEAT == 0) for (One o : crowd) walk(o);
        if (home || song == null || crowd.size() >= seated || free.isEmpty() || age < invite) return;
        One o = free.remove(rng.nextInt(free.size()));
        o.gone = -1;
        o.songs = rng.nextInt(2, 6);
        // 有玩家站在那裡就算了
        if (closest(o.spot, near(30)) > 1.3 && Ground.hidden(world, o.path.get(0).getX(), o.path.get(0).getY(), o.path.get(0).getZ(), 2, 78)) crowd.add(o);
        else free.add(o);
        invite = age + rng.nextInt(120, 700);
    }

    private void go(One o, int wait) {
        o.leaving = true;
        o.gone = o.path.size() - 1 + 1 + wait;
    }

    @Override
    List<Model.Puppet> targets() { return all.stream().map(o -> o.it).filter(java.util.Objects::nonNull).toList(); }

    private static boolean room(Way way, Location s, double yaw) {
        double r = Math.toRadians(yaw);
        Way.Cell c = way.at(s.getX() - Math.sin(r) * 0.95, s.getY(), s.getZ() + Math.cos(r) * 0.95);
        return c != null && Math.abs(c.feet() - s.getY()) < 0.1;
    }

    // ==================== 走路 ====================

    @Override
    boolean step() {
        List<Player> l = near(64);
        if (near(150).isEmpty() || all.isEmpty() && !home) return false;
        for (One o : all) {
            if (o.old != null) drop(o.old);
            o.old = null;
            if (o.it != null && !o.it.alive()) return false;
            if (o.it != null) o.it.pose(age);
        }
        crowd();
        if (age % BEAT == 0) for (One o : all) walk(o);
        if (home) {
            all.removeIf(o -> {
                if (o.faded < 0 || age < o.faded) return false;
                drop(o.it);
                return true;
            });
            return !all.isEmpty() || !crowd.isEmpty();
        }
        if (all.stream().allMatch(o -> o.there)) {
            going = true;
            hint();
            play(l);
            if (shine != null) shine.tick(age, l.stream().filter(p -> flat(p.getLocation(), center) < 40).toList(), song != null && age >= start);
        }
        return true;
    }

    private void walk(One o) {
        if (o.there && !o.leaving || o.faded >= 0) return;
        double most = o.path.size() - 1;
        if (o.it == null) {
            o.gone += 1;
            if (o.gone < 0) return;
            o.gone = 0;
            o.it = put(o.walks, o.path.get(0), 1, true);
            return;
        }
        o.gone += o.leaving ? -1 : 1;
        // 回家的從最後一個開始等，gone 比路還長的還在等
        if (o.leaving && o.gone > most) return;
        if (o.leaving && o.there) {
            change(o, o.walks, o.path.get(o.path.size() - 1).getYaw() + 180);
            o.there = false;
        }
        double d = Math.max(0, Math.min(most, o.gone));
        int i = (int) Math.min(most - 1, Math.floor(d));
        Location a = o.path.get(i), b = o.path.get(i + 1), to = a.clone().add(b.clone().subtract(a).toVector().multiply(d - i));
        to.setYaw(a.getYaw() + (o.leaving ? 180 : 0));
        if (!Ground.loaded(world, to.getX(), to.getZ())) return;
        if (!o.leaving && d >= most) {
            o.there = true;
            o.it.move(o.spot, BEAT);
            change(o, o.sits, o.yaw);
            return;
        }
        o.it.stride(to, BEAT);
        if (o.leaving && d <= 0) {
            fade(o.it, 24, 1);
            o.faded = age + 26;
        }
    }

    /** 換一個姿勢，衣服不變。舊的晚一拍才收，中間不會空掉。 */
    private void change(One o, String model, float yaw) {
        Model.Puppet was = o.it;
        Location at = o.spot.clone();
        at.setYaw(yaw);
        if (plugin.library.models.get(model) == was.model()) {
            was.move(at, 8);
            return;
        }
        o.it = plugin.library.models.get(model).new Puppet(at, 1, (float) num("view", 1.2), false, 0, (int) num("light", 0), rng, was.picked);
        puppets.add(o.it);
        o.old = was;
    }

    /** 收工，走出去。 */
    private void pack() {
        if (home) return;
        home = true;
        song = null;
        now = null;
        plugin.stages.finished(place);
        speak("bye");
        // 坐中間的先走，最外側的墊後
        for (int i = 0; i < all.size(); i++) {
            go(all.get(all.size() - 1 - i), 2 + i * 2);
        }
    }

    // ==================== 演奏 ====================

    private void play(List<Player> l) {
        if (song == null) {
            if (age < quiet) return;
            long t = Kind.clock(world) % 24000;
            boolean late = !asked && t > 23000 | t < 12000;
            if (late || line.isEmpty() && played >= num("set", 6)) {
                pack();
                return;
            }
            now = line.isEmpty() ? own() : line.poll();
            song = now == null ? null : plugin.library.known().get(now.id);
            if (song == null) {
                if (now == null) pack();
                return;
            }
            next = 0;
            start = age + 60;
            played++;
            sung.remove(now.id);
            sung.add(now.id);
            while (sung.size() > plugin.library.known().size() / 2) sung.poll();
            Song.Swap swap = new Song.Swap(song.beats, this::like);
            tune = song.beats.stream().map(b -> new Beat(b.at(), swap.apply(b.sound()))).toList();
            if (pick.yes("arrange")) {
                Set<String> have = new HashSet<>();
                for (One o : all) have.addAll(o.who.plays());
                tune = Arrange.fill(tune, have, song.meter);
            }
            if (shine != null) shine.song(now.id, tune.stream().mapToInt(Beat::at).distinct().count() * 20.0 / Math.max(20, song.ticks()));
            speak(now.name == null ? "next" : "wish", title(now.id), now.name);
            return;
        }
        next = sound(tune, next, age - start, this::from);
        if (next >= tune.size()) {
            song = null;
            if (shine != null) shine.end(age);
            for (One o : crowd) if (o.there && !o.leaving) {
                o.clap = age + rng.nextInt(50, 90);
                change(o, o.claps, o.yaw);
            }
            quiet = age + (int) num("pause", 80);
        }
    }

    /** 沒人點就自己挑：這個時段的，最近沒演過的。 */
    private Wish own() {
        Map<String, Song> known = plugin.library.main();
        String t = Kind.time(world);
        List<String> l = new ArrayList<>(known.keySet());
        l.removeIf(s -> known.get(s).weight <= 0);
        List<String> fit = new ArrayList<>(l);
        fit.removeIf(s -> !known.get(s).now(t) || sung.contains(s));
        if (fit.isEmpty()) fit = l;
        if (fit.isEmpty()) return null;
        double sum = fit.stream().mapToDouble(s -> known.get(s).weight).sum(), at = rng.nextDouble() * sum;
        for (String s : fit) if ((at -= known.get(s).weight) < 0) return new Wish(s, null, null);
        return new Wish(fit.get(0), null, null);
    }

    @Override
    Song song() { return song; }

    @Override
    double carry() { return num("carry", 2); }

    /** 沒有人拿的樂器，換成在場最像的。 */
    private String like(String i) {
        One by = plays(i);
        if (by != null) return by.who.sounds().getOrDefault(i, i);
        if (Song.DRUMS.contains(i)) return i;
        String as = i.equals("trumpet") ? "flute" : i.equals("didgeridoo") ? "bass" : "harp";
        if (plays(as) == null) for (String o : List.of("harp", "guitar", "bass", "flute")) if (plays(o) != null) return o;
        return as;
    }

    private One plays(String i) {
        One best = null;
        for (One o : all) if (o.who.plays().contains(i) && (best == null || o.who.plays().size() < best.who.plays().size())) best = o;
        return best;
    }

    private Location from(String sound) {
        One o = plays(Song.instrument(sound));
        return o == null ? null : o.it.at.clone().add(0, 1, 0);
    }

    @Override
    void played(String sound) {
        One o = plays(Song.instrument(sound));
        if (o != null && shine != null) shine.note(o.it.at, Song.instrument(sound), Song.DRUMS.contains(Song.instrument(sound)) ? 0 : Song.heard(sound), age);
        if (o == null || age - o.noted < 6 || !plugin.advanced().getBoolean("music-notes", true)) return;
        o.noted = age;
        double note = Song.DRUMS.contains(Song.instrument(sound)) ? rng.nextInt(25) : 12 + 12 * Math.log(Double.parseDouble(sound.substring(sound.lastIndexOf(' ') + 1))) / Math.log(2);
        Location at = o.it.at.clone().add(rng.nextDouble(-0.25, 0.25), o.it.tall() + 0.35, rng.nextDouble(-0.25, 0.25));
        for (Player p : near(48)) p.spawnParticle(org.bukkit.Particle.NOTE, at, 0, Math.max(0, Math.min(24, note)) / 24, 0, 0, 1, null, true);
    }

    // ==================== 點歌 ====================

    private String title(String id) {
        Song s = plugin.library.known().get(id);
        return s == null || s.name.isEmpty() ? id : Text.pick(s.name);
    }

    /** 對舞台附近的人講一句。%s 依序是歌名、點歌的人。 */
    private void speak(String key, Object... a) {
        List<String> l = pick.list(key);
        if (l.isEmpty()) return;
        String t = Text.pick(l.get(rng.nextInt(l.size())));
        for (int i = 0; i < a.length; i++) if (a[i] != null) t = t.replace(i == 0 ? "{song}" : "{player}", "§f" + a[i] + "§7");
        for (Player p : near(28)) if (!plugin.muted(p)) p.sendMessage("§f" + Text.pick(pick.text("speaker", "")) + "§7" + Text.colon() + t);
    }

    /** 走近的人第一次提示可以點歌，一場一次。 */
    private void hint() {
        if (age % 20 != 0) return;
        for (Player p : near(7)) if (EventsPlugin.shown(p) && told.add(p.getUniqueId())) p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(TextComponent.fromLegacyText("§7" + Text.say("stage-hint"))));
    }

    @Override
    boolean talks() { return going && !home; }

    @Override
    void answer(Player p) {
        if (!p.hasPermission("event.request")) return;
        Chest.Owner o = new Chest.Owner(plugin, "event.request", Text::say);
        Map<String, Song> known = plugin.library.known();
        List<String> ids = new ArrayList<>(known.keySet());
        // 自己加的排前面
        ids.sort(java.util.Comparator.comparing((String s) -> !plugin.library.boxes.containsKey(s)));
        List<Chest.Slot> l = new ArrayList<>();
        if (song != null) l.add(Chest.act(o, () -> Chest.icon(Material.ARROW, Text.say("stage-skip"), Text.say("stage-now", now == null ? "-" : title(now.id)), now == null || now.name == null ? "" : Text.say("stage-by", now.name)), () -> {
            if (skip(p)) Text.send(p, "stage-skipped");
        }, null));
        for (String id : ids) {
            Song s = known.get(id);
            Material m = Chest.material(Material.MUSIC_DISC_13, DISCS[Math.floorMod(id.hashCode(), DISCS.length)]);
            l.add(Chest.act(o, () -> Chest.icon(m, title(id), Text.say("stage-long", s.ticks() / 1200, String.format("%02d", s.ticks() / 20 % 60))), () -> Text.send(p, wish(p, id, false), title(id), Math.max(1, line.size())), null));
        }
        List<String> how = new ArrayList<>(List.of(Text.say("stage-pick")));
        if (now != null) how.add(Text.say("stage-now", title(now.id)));
        int n = 0;
        for (Wish w : line) if (++n <= 8) how.add("§8" + n + " §7" + title(w.id));
        Chest.open(o, p, Text.say("stage-title"), l, how, null);
    }

    private static final String[] DISCS = {"music_disc_cat", "music_disc_blocks", "music_disc_chirp", "music_disc_far", "music_disc_mall", "music_disc_mellohi", "music_disc_stal", "music_disc_strad", "music_disc_ward", "music_disc_wait", "music_disc_otherside", "music_disc_relic"};

    /** 點一首，回傳要說什麼。first 是管理員點的，插到最前面。 */
    String wish(Player p, String id, boolean first) {
        if (home || bowing() || !plugin.library.known().containsKey(id)) return "stage-over";
        if (line.stream().anyMatch(w -> w.id.equals(id))) return "stage-twice";
        if (!first && (line.size() >= num("line", 12) || line.stream().filter(w -> p.getUniqueId().equals(w.who)).count() >= num("each", 2))) return "stage-enough";
        Wish w = new Wish(id, p.getUniqueId(), p.getName());
        if (first) line.addFirst(w);
        else line.add(w);
        return "stage-wished";
    }

    /** 打他就換下一首，別人點的不能這樣打掉。 */
    @Override
    boolean scold(Player p) {
        if (!talks() || song == null || age - start < 20) return false;
        if (skip(p)) grumble(p);
        return true;
    }

    /** 換下一首。別人點的只有管理員能換。回傳有沒有換。 */
    boolean skip(Player p) {
        if (home || song == null) {
            Text.send(p, home ? "stage-over" : "stage-between");
            return false;
        }
        if (now.who != null && !now.who.equals(p.getUniqueId()) && !p.hasPermission("event.admin")) {
            Text.send(p, "stage-theirs", now.name);
            return false;
        }
        song = null;
        quiet = age + 40;
        return true;
    }

    @Override
    boolean patient() { return false; }
}
