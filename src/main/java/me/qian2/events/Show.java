package me.qian2.events;

import me.qian2.shared.Text;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 正在發生的一件事。全部的實體都在 puppets 裡、有標記、不存檔，結束時一次收掉。 */
abstract class Show {
    static final String TAG = "random_event";

    final EventsPlugin plugin;
    final Kind.Pick pick;
    final Random rng;
    final World world;
    final List<Model.Puppet> puppets = new ArrayList<>();
    Location center;
    int age;
    /** 整個往玩家那一側傾斜幾度，飛在高處的才看得到背上。 */
    float lean;
    private List<Player> around = List.of();
    private int looked = -100;

    Show(EventsPlugin plugin, Kind.Pick pick, Location center) {
        this.plugin = plugin;
        this.pick = pick;
        this.center = center;
        rng = plugin.rng;
        world = center.getWorld();
    }

    /** 每 2 tick 一次，回傳還要不要繼續。 */
    final boolean tick() {
        age += 2;
        Ground.level(center.getY());
        if (!rockets.isEmpty()) rockets();
        if (bowing >= 0) return (bowing -= 2) > 0;
        // 等的時候有人又走回來，就接著演
        if (step()) {
            // 有些每秒才檢查一次，連續好一陣子都說要演才算數
            if (++steady > 12) since = -1;
            return true;
        }
        steady = 0;
        if (since < 0) since = age;
        // 戲演完了。有人在看就先不收，等他轉頭或走遠；真的等太久才慢慢淡掉
        List<Model.Puppet> left = standing();
        if (left.isEmpty() || world.getPlayers().stream().noneMatch(p -> p.getLocation().distanceSquared(center) < 160 * 160)) return false;
        if (patient() && age - since < 1800) {
            for (Model.Puppet p : left) p.pose(age);
            if (age % 10 != 0 || watched()) return true;
        }
        leave();
        return bowing > 0;
    }

    private int bowing = -1, since = -1, steady;

    /** 演完後可以停在原地等人移開視線的。會移動的不行，停在半空中更怪。 */
    boolean patient() { return true; }

    private List<Model.Puppet> standing() {
        List<Model.Puppet> l = new ArrayList<>();
        for (Model.Puppet p : puppets) if (!p.faded && p.alive()) l.add(p);
        return l;
    }

    /** 有沒有人正看著。先看方向，再看有沒有被擋住。 */
    boolean watched() {
        List<Model.Puppet> l = standing();
        for (Player p : world.getPlayers()) {
            Location eye = p.getEyeLocation();
            if (l.isEmpty() || eye.distanceSquared(l.get(0).at) > 130 * 130) continue;
            org.bukkit.util.Vector look = eye.getDirection();
            for (int i = 0; i < l.size(); i += Math.max(1, l.size() / 5)) {
                Location to = l.get(i).middle();
                double d = to.distance(eye);
                if (d < 3 || look.dot(to.toVector().subtract(eye.toVector())) / d > 0.5 && Ground.sees(eye, to.getX(), to.getY(), to.getZ())) return true;
            }
        }
        return false;
    }

    /** 慢慢縮小，加一點煙，然後收掉。 */
    void leave() {
        if (bowing >= 0) return;
        List<Model.Puppet> l = standing();
        for (Model.Puppet p : l) fade(p, 24, l.size());
        bowing = l.isEmpty() ? 0 : 26;
    }

    /** many 是一起消失的有幾個，煙會分著用。 */
    void fade(Model.Puppet p, int ticks, int many) {
        p.shrink(ticks);
        String s = pick.text("poof", world.getEnvironment() == World.Environment.NETHER ? "smoke" : world.getEnvironment() == World.Environment.THE_END ? "end_rod" : "white_smoke");
        if (s.equals("none")) return;
        Noise.Puff f = Noise.Puff.of(s);
        double r = p.span();
        int n = (int) Math.max(2, Math.min(24, Math.min(r * 5, 90.0 / many)));
        new Noise.Puff(f.what(), f.data(), n, r * 0.35, r * 0.25, r * 0.35, 0.01).show(p.middle(), near(120), true);
    }

    abstract boolean step();

    private boolean said;

    /** 有人靠近就說一句，一次就好，然後繼續忙自己的。 */
    void greet(List<Player> l, double r) {
        List<String> lines = pick.list("say");
        if (said || lines.isEmpty()) return;
        for (Player p : l) if (EventsPlugin.shown(p) && p.getWorld() == world && p.getLocation().distanceSquared(center) < r * r) {
            said = true;
            String who = Text.pick(pick.text("speaker", "")), s = Text.pick(lines.get(rng.nextInt(lines.size())));
            for (Player o : l) if (o.getLocation().distanceSquared(center) < 16 * 16) o.sendMessage(who.isEmpty() ? "§7" + s : "§f" + who + "§7" + Text.colon() + s);
            return;
        }
    }

    /** 把 units 擺在 at 周圍，面向 face。「模型 數量 大小 at 左右 上下 前後 face 角度」，每個都會踩在自己腳下的地面。 */
    void scene(Location at, float face) {
        double r = Math.toRadians(face);
        for (String s : pick.list("units")) {
            String[] turn = s.split(" face "), part = turn[0].split(" at "), w = part[0].trim().split("\\s+");
            org.joml.Vector3f v = part.length > 1 ? Model.vec(part[1]) : new org.joml.Vector3f();
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++) {
                double x = v.x + (n > 1 ? rng.nextDouble(-1.4, 1.4) : 0), z = v.z + (n > 1 ? rng.nextDouble(-1.4, 1.4) : 0);
                Location l = at.clone().add(Math.cos(r) * x - Math.sin(r) * z, 0, Math.sin(r) * x + Math.cos(r) * z);
                int y = Ground.top(world, l.getX(), l.getZ(), false);
                l.setY((y == Ground.NONE || Math.abs(y + 1 - at.getY()) > 1.1 ? at.getY() : y + 1) + v.y);
                l.setYaw(face + (turn.length > 1 ? Float.parseFloat(turn[1].trim()) : n > 1 ? rng.nextFloat() * 360 : 0));
                put(w[0], l, num("scale", 1) * (w.length > 2 ? Kind.range(w[2], rng) : 1), true);
            }
        }
    }

    /** 事後別人說「往哪邊」時指的地方。 */
    Location trace() { return center.clone(); }

    double num(String k, double or) { return pick.num(k, or, rng); }

    /** 附近的人，每秒更新一次。 */
    List<Player> near(double r) {
        if (age - looked >= 20) {
            looked = age;
            List<Player> l = new ArrayList<>();
            for (Player p : world.getPlayers()) if (p.getLocation().distanceSquared(center) < 160 * 160) l.add(p);
            around = l;
        }
        List<Player> out = new ArrayList<>();
        for (Player p : around) if (p.isOnline() && p.getWorld() == world && flat(p.getLocation(), center) < r) out.add(p);
        return out;
    }

    /** 最近的人離多遠，沒有人就是很遠。旁觀和隱形的不算。 */
    static double closest(Location at, List<Player> l) {
        double d = 1e9;
        for (Player p : l) if (EventsPlugin.shown(p) && p.getWorld() == at.getWorld()) d = Math.min(d, p.getLocation().distance(at));
        return d;
    }

    static double flat(Location a, Location b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    Model.Puppet put(String model, Location at, double scale, boolean grow) {
        Model m = plugin.library.models.get(model);
        // 事件自己指定的衣服顏色
        java.util.Map<String, String> wear = new java.util.HashMap<>();
        for (String k : m.colors.keySet()) {
            List<String> l = pick.list("wear." + k);
            if (!l.isEmpty()) wear.put(k, l.get(rng.nextInt(l.size())));
        }
        Model.Puppet p = m.new Puppet(at, (float) scale, (float) num("view", 1.2), grow, lean, (int) num("light", 0), rng, wear);
        puppets.add(p);
        return p;
    }

    void drop(Model.Puppet p) {
        p.remove();
        puppets.remove(p);
    }

    boolean owns(Entity e) {
        for (Model.Puppet p : puppets) for (Display d : p.parts) if (d.equals(e)) return true;
        return false;
    }

    int parts() {
        int n = 0;
        for (Model.Puppet p : puppets) n += p.parts.size();
        return n;
    }

    void end() {
        for (Model.Puppet p : puppets) p.remove();
        puppets.clear();
    }

    /** 每隔一段時間發出的聲音，「聲音 音量 音高 間隔」。 */
    final class Hums {
        private final List<String> all = pick.list("noise");
        private final int[] next = new int[all.size()];

        Hums(int first) { for (int i = 0; i < next.length; i++) next[i] = first + (int) (rng.nextDouble() * gap(i) * 0.5); }

        private double gap(int i) {
            String[] p = all.get(i).trim().split("\\s+");
            return p.length > 3 ? Kind.range(p[3], rng) : 200;
        }

        void tick(Location at) {
            for (int i = 0; i < next.length; i++) if (age >= next[i]) {
                next[i] = age + (int) Math.max(4, gap(i));
                plugin.noise.play(at, all.get(i));
            }
        }
    }

    record Beat(int at, String sound) {}

    Song song() { return pick.kind().song(pick.variant); }

    /** 曲子傳多遠，1 是 16 格。 */
    double carry() { return 3; }

    /** 正在收掉。 */
    boolean bowing() { return bowing >= 0; }

    /** 有人奏了一個音。 */
    void played(String sound) {}

    /** 換成在場的人會的樂器。 */
    String voice(String sound) { return sound; }

    /** 放第 next 個音，回傳下一個是第幾個。事件每兩刻才動一次，單數刻的音晚一刻放，快的曲子才不會忽快忽慢。 */
    int sound(List<Beat> l, int next, int now, java.util.function.Function<String, Location> at) {
        if (sour && now >= 70) excuse();
        for (; next < l.size() && l.get(next).at() <= now + 1; next++) {
            String s = voice(l.get(next).sound());
            // 沒有人拿這種樂器，就沒有這個聲音
            Location from = at.apply(s);
            if (from == null) continue;
            played(s);
            Runnable go = song() != null ? () -> plugin.noise.note(from, s, carry()) : () -> plugin.noise.play(from, s);
            if (l.get(next).at() <= now) go.run();
            else org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, go, 1);
        }
        return next;
    }

    /** 被打了要怎樣。回傳有沒有理他。 */
    boolean scold(Player p) { return false; }

    /** 視線先碰到這裡的哪一個，離多遠。沒碰到是 -1。 */
    double aimed(org.bukkit.util.Vector eye, org.bukkit.util.Vector look, double reach) {
        double best = -1;
        for (Model.Puppet p : targets()) {
            if (p.faded || p.at.toVector().distanceSquared(eye) > (reach + 3) * (reach + 3)) continue;
            double w = Math.max(0.35, Math.min(0.9, p.span() * 0.8));
            org.bukkit.util.RayTraceResult r = org.bukkit.util.BoundingBox.of(p.at.clone().add(-w, -0.1, -w), p.at.clone().add(w, Math.max(0.5, p.tall()), w)).rayTrace(eye, look, reach);
            double d = r == null ? -1 : r.getHitPosition().distance(eye);
            if (d >= 0 && (best < 0 || d < best)) best = d;
        }
        return best;
    }

    /** 哪些是點得到、打得到的。 */
    List<Model.Puppet> targets() { return puppets; }

    /** 是不是有人可以搭話。 */
    boolean talks() { return false; }

    /** 被右鍵搭話，回一句。事件自己寫了 click 就用它的，同一句不連著講。 */
    void answer(Player p) {
        List<String> l = pick.list("click").isEmpty() ? plugin.library.talk.getStringList("passing") : pick.list("click");
        if (l.isEmpty()) return;
        int i = l.size() == 1 ? 0 : rng.nextInt(l.size());
        if (i == answered && l.size() > 1) i = (i + 1) % l.size();
        answered = i;
        p.sendMessage("§f" + Text.pick(pick.text("speaker", "")) + "§7" + Text.colon() + Text.pick(l.get(i)));
    }

    private int answered = -1;

    /** 這次會走音，還沒跟人解釋過。 */
    private boolean sour;

    /** 走音的時候自己講一句，讓人知道是他手生，不是聲音壞掉。一場一次，附近沒人聽就先不講。 */
    private void excuse() {
        List<String> l = pick.list("off-key-say");
        String who = Text.pick(pick.text("speaker", ""));
        List<Player> to = near(40).stream().filter(p -> !plugin.muted(p)).toList();
        if (to.isEmpty()) return;
        sour = false;
        if (l.isEmpty() || who.isEmpty()) return;
        String s = Text.pick(l.get(rng.nextInt(l.size())));
        for (Player p : to) p.sendMessage("§f" + who + "§7" + Text.colon() + s);
    }

    /** 被打的那個人回一句。 */
    void grumble(Player p) {
        List<String> l = pick.list("hit").isEmpty() ? plugin.library.talk.getStringList("hit") : pick.list("hit");
        String who = Text.pick(pick.text("speaker", ""));
        if (l.isEmpty() || who.isEmpty()) return;
        p.sendMessage("§f" + who + "§7" + Text.colon() + Text.pick(l.get(rng.nextInt(l.size()))));
    }

    /** 要演奏的東西：寫了 tune 就是曲子，不然就是 steps 一個一個的聲音。 */
    List<Beat> beats() {
        sour = false;
        Song song = song();
        if (song != null) {
            // 曲子自己有寫就照它的，不然看事件：off-key-chance 的機率才走音
            double off = song.off >= 0 ? song.off : pick.full ? 0 : rng.nextDouble() < num("off-key-chance", 1) ? num("off-key", 0) : 0;
            if (off <= 0) return song.beats;
            // 走音的：每個音都偏一點，鼓不會
            sour = true;
            List<Beat> l = new ArrayList<>();
            for (Beat b : song.beats) {
                String[] w = b.sound().split(" ");
                l.add(w[2].equals("1.0000") && (w[0].endsWith("drum") || w[0].endsWith("snare") || w[0].endsWith("hat")) ? b : new Beat(b.at(), String.format(java.util.Locale.ROOT, "%s %s %.4f", w[0], w[1], Double.parseDouble(w[2]) * Math.pow(2, rng.nextGaussian() * off / 12))));
            }
            return l;
        }
        if (pick.text("tune", null) != null) return tune(pick.text("tune", null));
        List<Beat> l = new ArrayList<>();
        for (String s : pick.list("steps")) {
            String[] w = s.trim().split("\\s+", 2);
            l.add(new Beat((int) Kind.range(w[0], rng), w[1]));
        }
        return l;
    }

    /** 一支煙火：在地上點燃，拖著火花升空，到頂才炸開。 */
    private record Rocket(Model.Puppet it, Location from, Location to, int start, int life, Noise.Puff puff) {}

    private final List<Rocket> rockets = new ArrayList<>();
    private static final int FUSE = 12, HOP = 4;

    void burst(Location at, List<Noise.Puff> puffs, List<Player> l) {
        double a = rng.nextDouble(Math.PI * 2);
        Location from = at.clone().add(Math.cos(a) * 2.4, 0, Math.sin(a) * 2.4);
        int y = Ground.loaded(world, from.getX(), from.getZ()) ? Ground.top(world, from.getX(), from.getZ(), false) : Ground.NONE;
        if (y != Ground.NONE && Math.abs(y + 1 - at.getY()) < 3) from.setY(y + 1);
        Location to = from.clone().add(rng.nextDouble(-9, 9), rng.nextDouble(26, 42), rng.nextDouble(-9, 9));
        Model.Puppet it = plugin.library.models.containsKey("rocket") ? put("rocket", from, 1, false) : null;
        rockets.add(new Rocket(it, from, to, age, (int) (to.getY() - from.getY()), puffs.get(rng.nextInt(puffs.size()))));
        plugin.noise.play(from, "minecraft:entity.creeper.primed", 1.2, 1.6);
    }

    private void rockets() {
        for (Rocket r : new ArrayList<>(rockets)) {
            int t = age - r.start - FUSE;
            List<Player> l = near(150);
            if (t < 0) {
                for (Player p : l) p.spawnParticle(org.bukkit.Particle.SMOKE, r.from.clone().add(0, 0.2, 0), 2, 0.05, 0.05, 0.05, 0.01, null, true);
                continue;
            }
            if (t < 2) for (String n : pick.list("launch").isEmpty() ? List.of("minecraft:entity.firework_rocket.launch 5 0.9~1.1") : pick.list("launch")) plugin.noise.play(r.from, n);
            if (t >= r.life) {
                rockets.remove(r);
                if (r.it != null) drop(r.it);
                r.puff.show(r.to, l, true);
                for (String n : pick.list("bang")) plugin.noise.play(r.to, n);
                continue;
            }
            // 火花跟在火箭後面，兩格一點，遠遠看是一條線
            for (int k = 0; k < 2; k++) {
                Location s = r.from.clone().add(r.to.clone().subtract(r.from).toVector().multiply(Math.max(0, (t - HOP + k) / (double) r.life)));
                for (Player p : l) {
                    p.spawnParticle(org.bukkit.Particle.FIREWORK, s, 2, 0.05, 0.1, 0.05, 0.015, null, true);
                    if (k == 0) p.spawnParticle(org.bukkit.Particle.FLAME, s, 2, 0.05, 0.1, 0.05, 0.005, null, true);
                }
            }
            if (r.it != null && t % HOP < 2) r.it.move(r.from.clone().add(r.to.clone().subtract(r.from).toVector().multiply(Math.min(1, (t + HOP) / (double) r.life))), HOP);
        }
    }

    /** 「樂器 音量 幾 tick 一個音 : 音 音 . 音」，數字是半音，. 是休息，+ 是一起彈。 */
    List<Beat> tune(String tune) {
        List<Beat> l = new ArrayList<>();
        String[] h = tune.split(":(?=[^:]*$)"), w = h[0].trim().split("\\s+");
        int step = Integer.parseInt(w[2]), at = 0;
        for (String n : h[1].trim().split("\\s+")) {
            if (!n.equals(".")) for (String c : n.split("\\+")) l.add(new Beat(at, String.format(java.util.Locale.ROOT, "%s %s %.4f", w[0], w[1], Math.pow(2, (Integer.parseInt(c) - 12) / 12.0))));
            at += step + (rng.nextInt(6) == 0 ? 1 : 0);
        }
        return l;
    }

    /** 邊走邊奏，奏完停一下再來。 */
    final class Melody {
        private final List<Beat> all = song() == null && pick.text("tune", null) == null ? List.of() : beats();
        private final int rounds = song() != null ? 1 : (int) Math.max(1, Math.round(num("repeat", 3)));
        private int next, start = 20, round;
        boolean off;

        /** 整首曲子還沒奏完。 */
        boolean busy() { return song() != null && !off && round < rounds; }

        void tick(java.util.function.Function<String, Location> at) {
            if (off || all.isEmpty() || round >= rounds) return;
            if (next == 0 && round == 0) pick.kind().sang(pick.variant);
            next = sound(all, next, age - start, at);
            if (next < all.size()) return;
            round++;
            next = 0;
            start = age + (int) num("pause", 40);
        }
    }

    // ==================== 開場 ====================

    /** 找地方開場。沒有適合的地方就是 null。 */
    static Show open(EventsPlugin plugin, Kind.Pick p, Stand who) {
        return switch (p.kind().type) {
            case "fly" -> Fly.find(plugin, p, who);
            case "meteor" -> new Meteors(plugin, p, who);
            case "walk" -> Walk.find(plugin, p, who);
            case "drift" -> Drift.find(plugin, p, who);
            case "sound" -> Far.find(plugin, p, who);
            case "perch" -> Perch.find(plugin, p, who);
            case "flutter" -> Flutter.find(plugin, p, who);
            case "air" -> Air.find(plugin, p, who);
            case "wind" -> Wind.find(plugin, p, who.player());
            case "rain" -> Rain.find(plugin, p, who.player());
            case "arc" -> Arc.find(plugin, p, who);
            case "still" -> Still.find(plugin, p, who);
            case "stage" -> Stage.find(plugin, p, who);
            default -> throw new IllegalArgumentException("type: " + p.kind().type);
        };
    }

    static final List<String> TYPES = List.of("stage", "rain", "fly", "meteor", "walk", "drift", "sound", "perch", "flutter", "air", "arc", "still", "wind");
}
