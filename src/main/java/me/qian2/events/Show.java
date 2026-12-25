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
    static Show open(EventsPlugin plugin, Kind.Pick p, Player who) {
        return switch (p.kind().type) {
            case "fly" -> Fly.find(plugin, p, who);
            case "meteor" -> new Meteors(plugin, p, who);
            case "walk" -> Walk.find(plugin, p, who);
            case "sound" -> Far.find(plugin, p, who);
            case "perch" -> Perch.find(plugin, p, who);
            case "flutter" -> Flutter.find(plugin, p, who);
            case "air" -> Air.find(plugin, p, who);
            case "arc" -> Arc.find(plugin, p, who);
            case "still" -> Still.find(plugin, p, who);
            default -> throw new IllegalArgumentException("type: " + p.kind().type);
        };
    }

    static final List<String> TYPES = List.of("fly", "meteor", "walk", "sound", "perch", "flutter", "air", "arc", "still");
}
