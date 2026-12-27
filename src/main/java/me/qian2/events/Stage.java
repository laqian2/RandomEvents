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
        final Library.Player who;
        final Location spot;
        final List<Location> path;
        final float yaw;
        Model.Puppet it, old;
        /** 走了幾格。負的是還沒輪到他出發。 */
        double gone;
        int noted = -100, faded = -1;
        boolean there;

        One(Library.Player who, Location spot, List<Location> path, float yaw, double wait) {
            this.who = who;
            this.spot = spot;
            this.path = path;
            this.yaw = yaw;
            gone = -wait;
        }
    }

    /** 點歌的人，自己挑的就沒有名字。 */
    private record Wish(String id, UUID who, String name) {}

    final Stages.Place place;
    private final List<One> all = new ArrayList<>();
    private final Deque<Wish> line = new ArrayDeque<>();
    private final Deque<String> sung = new ArrayDeque<>();
    private final Set<UUID> told = new HashSet<>();
    private final boolean asked;
    private Wish now;
    private Song song;
    private int next, start, played, quiet;
    private boolean going, home;

    static Stage find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Stages.Place place = plugin.stages.nearest(who.getLocation(), 64);
        if (place == null || plugin.stages.on(place) != null) return null;
        Location at = place.at();
        Way way = new Way(at);
        List<Library.Player> band = band(plugin, p.kind());
        List<Location> spots = spots(way, at, WIDE);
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
    static List<Library.Player> band(EventsPlugin plugin, Kind k) {
        List<Library.Player> l = new ArrayList<>();
        if (k != null) for (String s : k.lines("", "band")) {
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
            float yaw = place.yaw();
            if (who.turn() != 0) {
                boolean left = room(way, s, yaw + who.turn()), right = room(way, s, yaw - who.turn());
                // 兩邊都放不下大的樂器，這個人就不來
                if (!left && !right) continue;
                double side = (s.getX() - center.getX()) * -Math.sin(Math.toRadians(yaw + who.turn())) + (s.getZ() - center.getZ()) * Math.cos(Math.toRadians(yaw + who.turn()));
                yaw += (float) (left && (side >= 0 || !right) ? who.turn() : -who.turn());
            }
            in.add(new One(who, s, way.path(from, s), yaw, 0));
        }
        // 坐外側的先走，才不會從坐好的人身上穿過去
        in.sort(java.util.Comparator.comparingDouble((One o) -> -flat(o.spot, center)));
        for (int i = 0; i < in.size(); i++) {
            in.get(i).gone = -i * 2.0;
            all.add(in.get(i));
        }
    }

    private static boolean room(Way way, Location s, double yaw) {
        double r = Math.toRadians(yaw);
        Way.Cell c = way.at(s.getX() - Math.sin(r) * 0.95, s.getY(), s.getZ() + Math.cos(r) * 0.95);
        return c != null && Math.abs(c.feet() - s.getY()) < 0.1;
    }

    // ==================== 走路 ====================

    @Override
    boolean step() {
        List<Player> l = near(64);
        if (near(150).isEmpty() || all.isEmpty()) return false;
        for (One o : all) {
            if (o.old != null) drop(o.old);
            o.old = null;
            if (o.it != null && !o.it.alive()) return false;
            if (o.it != null) o.it.pose(age);
        }
        if (age % BEAT == 0) for (One o : all) walk(o);
        if (home) {
            all.removeIf(o -> {
                if (o.faded < 0 || age < o.faded) return false;
                drop(o.it);
                return true;
            });
            return !all.isEmpty();
        }
        if (all.stream().allMatch(o -> o.there)) {
            going = true;
            hint();
            play(l);
        }
        return true;
    }

    private void walk(One o) {
        if (o.there && !home || o.faded >= 0) return;
        double most = o.path.size() - 1;
        if (o.it == null) {
            o.gone += 1;
            if (o.gone < 0) return;
            o.gone = 0;
            o.it = put(o.who.walks(), o.path.get(0), 1, true);
            return;
        }
        o.gone += home ? -1 : 1;
        // 回家的從最後一個開始等，gone 比路還長的還在等
        if (home && o.gone > most) return;
        if (home && o.who != null && o.there) {
            change(o, o.who.walks(), o.path.get(o.path.size() - 1).getYaw() + 180);
            o.there = false;
        }
        double d = Math.max(0, Math.min(most, o.gone));
        int i = (int) Math.min(most - 1, Math.floor(d));
        Location a = o.path.get(i), b = o.path.get(i + 1), to = a.clone().add(b.clone().subtract(a).toVector().multiply(d - i));
        to.setYaw(a.getYaw() + (home ? 180 : 0));
        if (!Ground.loaded(world, to.getX(), to.getZ())) return;
        if (!home && d >= most) {
            o.there = true;
            o.it.move(o.spot, BEAT);
            change(o, o.who.sits().equals("same") ? o.who.walks() : o.who.sits(), o.yaw);
            return;
        }
        o.it.move(to, BEAT);
        if (home && d <= 0) {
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
            One o = all.get(all.size() - 1 - i);
            o.gone = o.path.size() - 1 + 3 + i * 2.0;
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
            speak(now.name == null ? "next" : "wish", title(now.id), now.name);
            return;
        }
        next = sound(song.beats, next, age - start, this::from);
        if (next >= song.beats.size()) {
            song = null;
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
    @Override
    String voice(String sound) {
        String i = Song.instrument(sound);
        One by = plays(i);
        String as = by != null ? by.who.sounds().getOrDefault(i, i) : i;
        if (by == null && !Song.DRUMS.contains(i)) {
            as = i.equals("trumpet") ? "flute" : i.equals("didgeridoo") ? "bass" : "harp";
            if (plays(as) == null) for (String o : List.of("harp", "guitar", "bass", "flute")) if (plays(o) != null) {
                as = o;
                break;
            }
        }
        return as.equals(i) ? sound : sound.replace("note_block." + i + " ", "note_block." + as + " ");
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
        if (now.who != null && !now.who.equals(p.getUniqueId()) && !p.hasPermission("event.admin")) {
            Text.send(p, "stage-theirs", now.name);
            return true;
        }
        song = null;
        quiet = age + 60;
        grumble(p);
        return true;
    }

    @Override
    boolean patient() { return false; }
}
