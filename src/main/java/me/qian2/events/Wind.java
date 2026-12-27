package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 大風。一波一波從上風處吹過來：遠的樹先掉葉子，再輪到身邊，然後過去。
 * 葉子只從真的有樹葉的地方飛出來，位置固定在世界上，不會跟著人跑。
 */
final class Wind extends Show {
    private static final int PACE = 10;
    /** 風走多快，一秒幾格。 */
    private static final double FRONT = 15;

    private record Gust(double from, double secs, double power) {}

    private record Tree(int x, int y, int z, Material what) {}

    private static final class Bit {
        final Model.Puppet it;
        final int born;
        int low;

        Bit(Model.Puppet it, int born) {
            this.it = it;
            this.born = born;
        }
    }

    private final Player who;
    private final List<Noise.Puff> puffs = new ArrayList<>();
    private final List<Gust> gusts = new ArrayList<>();
    private final List<Tree> trees = new ArrayList<>();
    private final List<Bit> bits = new ArrayList<>();
    private final List<String> hums = pick.list("noise"), arrive = pick.list("gust"), from = pick.list("from"), over = pick.list("over");
    private final double way, dx, dz, base, speed, reach, high, tall, steady;
    private final int count, most, stop;
    private int hum;

    static Wind find(EventsPlugin plugin, Kind.Pick p, Player who) { return Ground.outside(who.getLocation()) ? new Wind(plugin, p, who) : null; }

    private Wind(EventsPlugin plugin, Kind.Pick p, Player who) {
        super(plugin, p, who.getLocation());
        this.who = who;
        for (String s : p.list("particles")) puffs.add(Noise.Puff.of(s));
        way = rng.nextDouble(Math.PI * 2);
        dx = Math.cos(way);
        dz = Math.sin(way);
        base = center.getX() * dx + center.getZ() * dz;
        speed = num("speed", 7);
        reach = Math.max(12, Math.min(48, num("radius", 38)));
        high = num("high", 6);
        tall = num("particle-high", high);
        steady = num("steady", 0);
        count = (int) num("count", 3);
        int n = 0;
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            n += w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
        }
        most = n;
        double t = 0.5, end = num("minutes", 2.5) * 60;
        while (t < end) {
            double secs = rng.nextDouble(6, 10);
            gusts.add(new Gust(t, secs, rng.nextDouble(0.7, 1)));
            t += secs + num("calm", 7);
        }
        Gust last = gusts.get(gusts.size() - 1);
        stop = (int) ((last.from + last.secs + reach * 2 / FRONT) * 20);
        for (int i = 0; i < 6; i++) look();
    }

    /** 這個地方的風吹到第幾秒了。上風處比較早。 */
    private double clock(double x, double z) { return age / 20.0 - (x * dx + z * dz - base + reach) / FRONT; }

    /** 這個地方現在風多大，0 到 1。 */
    private double force(double x, double z) {
        double s = clock(x, z), f = steady * Math.max(0, Math.min(1, Math.min(age / 100.0, (stop - age) / 120.0)));
        for (Gust g : gusts) if (s > g.from && s < g.from + g.secs) {
            double k = Math.sin(Math.PI * (s - g.from) / g.secs);
            f = Math.max(f, g.power * k * k);
        }
        return f;
    }

    /** 隨手看附近幾個地方，記下哪裡有樹葉或花草。 */
    private void look() {
        if (from.isEmpty()) return;
        Location me = who.getLocation();
        trees.removeIf(t -> Math.hypot(t.x - me.getX(), t.z - me.getZ()) > reach + 12);
        for (int i = 0; i < 24 && trees.size() < 60; i++) {
            double a = rng.nextDouble(Math.PI * 2), r = reach * Math.sqrt(rng.nextDouble());
            int x = (int) Math.floor(me.getX() + Math.cos(a) * r), z = (int) Math.floor(me.getZ() + Math.sin(a) * r), y = Ground.top(world, x, z, true);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 40) continue;
            for (int k = 0; k <= 1; k++) {
                Material m = world.getType(x, y + k, z);
                if (!m.isAir() && Kind.any(from, m.name().toLowerCase(Locale.ROOT))) {
                    trees.add(new Tree(x, y + k, z, m));
                    break;
                }
            }
        }
    }

    /** 從樹葉的下風面離開，那裡要是空的。 */
    private Location edge(Tree t) {
        if (world.getType(t.x, t.y, t.z) != t.what) return null;
        if (!t.what.name().endsWith("_LEAVES")) return new Location(world, t.x + 0.5, t.y + 0.4, t.z + 0.5);
        int down = rng.nextInt(3);
        for (double k = 1; k <= 7; k++) {
            double x = t.x + 0.5 + dx * k, z = t.z + 0.5 + dz * k;
            if (!Ground.loaded(world, x, z)) return null;
            Material m = world.getType((int) Math.floor(x), t.y - down, (int) Math.floor(z));
            if (m.isAir()) return new Location(world, x, t.y - down + rng.nextDouble(), z);
            if (!m.name().endsWith("_LEAVES")) return null;
        }
        return null;
    }

    private void launch() {
        if (bits.size() >= most || age > stop) return;
        Tree t = null;
        Location at;
        if (from.isEmpty()) {
            // 沙漠的風滾草：從上風處很遠的地方滾過來
            double side = rng.nextDouble(-reach * 0.6, reach * 0.6), x = who.getLocation().getX() - dx * reach * 0.9 - dz * side, z = who.getLocation().getZ() - dz * reach * 0.9 + dx * side;
            int y = Ground.top(world, x, z, false);
            if (y == Ground.NONE || force(x, z) < 0.3) return;
            at = new Location(world, x, y + 1.25, z);
        } else {
            if (trees.isEmpty()) return;
            t = trees.get(rng.nextInt(trees.size()));
            if (force(t.x, t.z) < 0.35) return;
            at = edge(t);
            if (at == null) return;
        }
        List<String> l = pick.list("units");
        String[] w = l.get(rng.nextInt(l.size())).trim().split("\\s+");
        at.setYaw(rng.nextFloat() * 360);
        // 葉子就是那棵樹的葉子
        Map<String, String> like = t != null && t.what.name().endsWith("_LEAVES") ? Map.of("leaf", t.what.name().toLowerCase(Locale.ROOT)) : Map.of();
        Model.Puppet p = plugin.library.models.get(w[0]).new Puppet(at, (float) (num("scale", 1) * (w.length > 2 ? Kind.range(w[2], rng) : 1)), (float) num("view", 1), true, 0, 0, rng, like);
        puppets.add(p);
        bits.add(new Bit(p, age));
    }

    @Override
    boolean step() {
        if (!who.isOnline() || who.getWorld() != world) return false;
        center = who.getLocation();
        if (age > stop && bits.isEmpty()) return false;
        List<Player> l = near(60);
        for (Bit b : bits) if (!b.it.faded) b.it.pose(age);
        if (age % PACE == 0) {
            for (Bit b : List.copyOf(bits)) {
                Model.Puppet p = b.it;
                if (!p.alive()) return false;
                if (p.faded) {
                    drop(p);
                    bits.remove(b);
                    continue;
                }
                double f = force(p.at.getX(), p.at.getZ()), go = speed * (0.12 + f) * PACE / 20 * rng.nextDouble(0.8, 1.2), side = rng.nextDouble(-0.6, 0.6) * (0.3 + f);
                Location to = p.at.clone().add(dx * go - dz * side, f > 0.35 ? rng.nextDouble(-0.6, 0.6) : -0.7, dz * go + dx * side);
                int top = Ground.top(world, to.getX(), to.getZ(), false);
                double floor = top == Ground.NONE ? p.at.getY() : top + (from.isEmpty() ? 1.25 : 1.1);
                if (to.getY() <= floor) {
                    to.setY(floor);
                    b.low++;
                } else b.low = 0;
                // 落地一會兒、飛太遠、飛太久的就收掉
                if (from.isEmpty() ? flat(to, center) > reach * 1.3 : b.low > (f > 0.3 ? 8 : 3) || flat(to, center) > reach + 14 || age - b.born > 20 * 18 || age > stop + 80) p.shrink(PACE - 2);
                else {
                    to.setYaw(p.at.getYaw() + rng.nextFloat() * 90 - 45);
                    p.move(to, PACE);
                }
            }
            for (int i = 0; i < 4; i++) launch();
        }
        if (age % 20 == 0) look();
        if (age % 4 == 0) {
            shed(l);
            for (Player p : l) if (Ground.outside(p.getLocation())) spray(p);
        }
        sounds(l);
        return true;
    }

    /** 被吹到的樹一直掉小葉子，遠遠就看得到風走到哪裡。 */
    private void shed(List<Player> l) {
        for (int i = 0; i < 3 && !trees.isEmpty(); i++) {
            Tree t = trees.get(rng.nextInt(trees.size()));
            if (!t.what.name().endsWith("_LEAVES") || force(t.x, t.z) < 0.35) continue;
            Location at = edge(t);
            if (at == null) continue;
            String n = t.what.name();
            Particle what = n.startsWith("CHERRY") ? Particle.CHERRY_LEAVES : n.startsWith("PALE_OAK") ? Particle.PALE_OAK_LEAVES : Particle.TINTED_LEAVES;
            Object data = what == Particle.TINTED_LEAVES ? org.bukkit.Color.fromRGB(n.startsWith("BIRCH") ? 0x80A755 : n.startsWith("SPRUCE") ? 0x619961 : 0x59AE30) : null;
            for (Player p : l) p.spawnParticle(what, at, 2, 0.8, 0.6, 0.8, 0, data, true);
        }
    }

    /** 貼著地的草屑、沙和雪。一半在身邊，一半在遠一點的地方。 */
    private void spray(Player p) {
        if (puffs.isEmpty()) return;
        Location me = p.getLocation();
        for (int i = 0; i < count * 2; i++) {
            double a = rng.nextDouble(Math.PI * 2), r = i % 2 == 0 ? rng.nextDouble(2, 11) : rng.nextDouble(11, 28), x = me.getX() + Math.cos(a) * r, z = me.getZ() + Math.sin(a) * r, f = force(x, z);
            if (rng.nextDouble() > f) continue;
            int top = Ground.top(world, x, z, false);
            if (top == Ground.NONE || Math.abs(top - me.getY()) > 14) continue;
            if (!over.isEmpty() && !Kind.any(over, world.getType((int) Math.floor(x), top, (int) Math.floor(z)).name().toLowerCase(Locale.ROOT))) continue;
            puffs.get(rng.nextInt(puffs.size())).blow(new Location(world, x, top + 1 + rng.nextDouble(0.1, tall), z), List.of(p), dx * (0.3 + f * 0.7), rng.nextDouble(-0.02, 0.06), dz * (0.3 + f * 0.7));
        }
    }

    /** 風到之前先從上風處聽到，到了才大聲。躲進屋裡會變小。 */
    private void sounds(List<Player> l) {
        for (Player p : l) {
            Location me = p.getLocation();
            double s = clock(me.getX(), me.getZ()), in = Ground.outside(me) ? 1 : 0.35;
            if (!arrive.isEmpty()) for (Gust g : gusts) for (int k = 0; k < 2; k++) {
                double when = g.from + (k == 0 ? -1.2 : g.secs * 0.25);
                if (s < when || s >= when + 0.1) continue;
                String[] n = arrive.get(rng.nextInt(arrive.size())).trim().split("\\s+");
                double far = k == 0 ? 14 : 5;
                plugin.noise.only(p, me.clone().add(-dx * far, 2, -dz * far), n[0], Kind.range(n[1], rng) * (k == 0 ? 0.5 : 1) * g.power * in, Kind.range(n[2], rng));
            }
        }
        if (age < hum || hums.isEmpty()) return;
        String[] n = hums.get(rng.nextInt(hums.size())).trim().split("\\s+");
        hum = age + (int) (n.length > 3 ? Kind.range(n[3], rng) : 60);
        for (Player p : l) {
            Location me = p.getLocation();
            double f = force(me.getX(), me.getZ());
            if (f < 0.25) continue;
            plugin.noise.only(p, me.clone().add(-dx * 6, 2, -dz * 6), n[0], Kind.range(n[1], rng) * (0.4 + f) * (Ground.outside(me) ? 1 : 0.35), Kind.range(n[2], rng));
        }
    }

    @Override
    boolean patient() { return false; }
}
