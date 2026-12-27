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
        Model.Puppet p = plugin.library.models.get(model).new Puppet(at, (float) scale, (float) num("view", 1.2), grow, lean, (int) num("light", 0), rng);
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

    /** 要演奏的東西：寫了 tune 就是曲子，不然就是 steps 一個一個的聲音。 */
    List<Beat> beats() {
        if (pick.text("tune", null) != null) return tune(pick.text("tune", null));
        List<Beat> l = new ArrayList<>();
        for (String s : pick.list("steps")) {
            String[] w = s.trim().split("\\s+", 2);
            l.add(new Beat((int) Kind.range(w[0], rng), w[1]));
        }
        return l;
    }

    /** 在天上散開的一朵煙火。 */
    void burst(Location at, List<Noise.Puff> puffs, List<Player> l) {
        Location s = at.clone().add(rng.nextDouble(-14, 14), rng.nextDouble(26, 44), rng.nextDouble(-14, 14));
        puffs.get(rng.nextInt(puffs.size())).show(s, l, true);
        for (String n : pick.list("bang")) plugin.noise.play(s, n);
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
        private final List<Beat> all = pick.text("tune", null) == null ? List.of() : tune(pick.text("tune", null));
        private int next, start = 20;

        void tick(Location at) {
            while (next < all.size() && age - start >= all.get(next).at()) plugin.noise.play(at, all.get(next++).sound());
            if (all.isEmpty() || next < all.size()) return;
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
            case "arc" -> Arc.find(plugin, p, who);
            case "still" -> Still.find(plugin, p, who);
            default -> throw new IllegalArgumentException("type: " + p.kind().type);
        };
    }

    static final List<String> TYPES = List.of("fly", "meteor", "walk", "drift", "sound", "perch", "flutter", "air", "arc", "still", "wind");
}
