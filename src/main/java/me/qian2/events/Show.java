package me.qian2.events;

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
        return step();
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
            for (Player o : l) if (o.getLocation().distanceSquared(center) < 16 * 16) o.sendMessage("§7" + (who.isEmpty() ? s : who + Text.colon() + s));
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

    // ==================== 開場 ====================

    /** 找地方開場。沒有適合的地方就是 null。 */
    static Show open(EventsPlugin plugin, Kind.Pick p, Stand who) {
        return switch (p.kind().type) {
            case "fly" -> Fly.find(plugin, p, who);
            case "meteor" -> new Meteors(plugin, p, who);
            case "walk" -> Walk.find(plugin, p, who);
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

    static final List<String> TYPES = List.of("fly", "meteor", "walk", "sound", "perch", "flutter", "air", "arc", "still", "wind");
}
