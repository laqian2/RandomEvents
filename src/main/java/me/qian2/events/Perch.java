package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 停在附近的小東西，有人靠近就跑。 */
final class Perch extends Show {
    private static final class One {
        Model.Puppet it;
        Location home;
        int next, gone = -1;
        double ax, az;
        int hops;
    }

    private final List<One> all = new ArrayList<>();
    private final double shy;
    private final int until;
    private final String flee;
    private final Hums hums;
    private boolean off;

    static Perch find(EventsPlugin plugin, Kind.Pick p, Player who) {
        World w = who.getWorld();
        Location me = who.getLocation();
        List<String> on = p.list("spots");
        double shy = p.num("shy", 6, plugin.rng), far = p.num("distance", 18, plugin.rng);
        Block best = null;
        int rank = 99;
        for (int i = 0; i < 90 && rank > 0; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = plugin.rng.nextDouble(shy + 3, Math.max(shy + 4, far));
            int x = (int) Math.floor(me.getX() + Math.cos(a) * r), z = (int) Math.floor(me.getZ() + Math.sin(a) * r), y = Ground.top(w, x, z, true);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 14) continue;
            Block b = w.getBlockAt(x, y, z);
            int k = rank(on, b);
            if (k < rank && (i > 75 || Ground.sees(who.getEyeLocation(), x + 0.5, y + 1.3, z + 0.5)) && (b.isLiquid() || b.getRelative(0, 1, 0).isEmpty() || b.getRelative(0, 1, 0).isPassable())) {
                rank = k;
                best = b;
            }
        }
        return best == null ? null : new Perch(plugin, p, best, on, shy);
    }

    /** 寫在前面的優先。 */
    private static int rank(List<String> on, Block b) {
        String n = b.getType().name().toLowerCase(Locale.ROOT);
        for (int i = 0; i < on.size(); i++) if (n.matches(on.get(i).replace("*", ".*"))) return i;
        return 99;
    }

    private Perch(EventsPlugin plugin, Kind.Pick p, Block first, List<String> on, double shy) {
        super(plugin, p, first.getLocation().add(0.5, 0, 0.5));
        this.shy = shy;
        flee = p.text("flee", "fly");
        until = (int) (num("minutes", 2.5) * 1200);
        hums = new Hums(20);
        center.setY(Ground.surface(first));
        List<Location> spots = new ArrayList<>(List.of(center.clone()));
        for (int i = 0; i < 24; i++) {
            int x = first.getX() + rng.nextInt(-3, 4), z = first.getZ() + rng.nextInt(-3, 4), y = Ground.top(world, x, z, true);
            if (y == Ground.NONE || Math.abs(y - first.getY()) > 1) continue;
            Block b = world.getBlockAt(x, y, z);
            if (rank(on, b) == 99) continue;
            Location l = new Location(world, x + 0.5, Ground.surface(b), z + 0.5);
            if (spots.stream().noneMatch(s -> s.distanceSquared(l) < 0.6)) spots.add(l);
        }
        int i = 0;
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            double k = num("scale", 1) * (w.length > 2 ? Kind.range(w[2], rng) : 1);
            for (int j = 0; j < n && i < spots.size(); j++, i++) {
                One o = new One();
                o.home = spots.get(i).clone();
                o.home.setYaw(rng.nextFloat() * 360);
                o.it = put(w[0], o.home, k * rng.nextDouble(0.92, 1.08), true);
                o.next = 40 + rng.nextInt(60);
                all.add(o);
            }
        }
    }

    @Override
    boolean step() {
        List<Player> l = near(80);
        if (!off) {
            if (l.isEmpty()) return false;
            for (One o : all) {
                if (!o.it.alive()) return false;
                o.it.pose(age);
                if (age >= o.next) {
                    o.next = age + 16 + rng.nextInt(70);
                    fidget(o);
                }
            }
            hums.tick(center);
            if (age % 4 == 0) {
                double r = shy;
                for (Player p : l) if (p.isSprinting()) r = shy * 1.6;
                if (closest(center, l) < r || age > until) leave(l);
            }
            return true;
        }
        boolean any = false;
        for (One o : all) {
            if (o.it == null) continue;
            o.it.pose(age);
            if (o.gone >= 0 && age >= o.gone) away(o);
            if (o.it != null) any = true;
        }
        return any;
    }

    /** 轉頭、跳一下、啄一口。 */
    private void fidget(One o) {
        Location to = o.home.clone();
        int k = rng.nextInt(3);
        to.setYaw(o.it.at.getYaw() + (k == 1 ? 0 : rng.nextFloat() * 120 - 60));
        if (k == 1) to.setPitch(rng.nextBoolean() ? 32 : 0);
        if (pick.yes("swims")) {
            double r = Math.toRadians(to.getYaw() + 90), n = 0.9;
            Location t = to.clone().add(Math.cos(r) * n, 0, Math.sin(r) * n);
            if (world.getBlockAt(t.getBlockX(), (int) Math.floor(to.getY() - 0.3), t.getBlockZ()).isLiquid()) {
                to = t;
                o.home = t;
            }
            to.setPitch(0);
            o.it.move(to, 24);
        } else o.it.move(to, 4);
    }

    private void leave(List<Player> l) {
        off = true;
        String s = pick.text("startled", null);
        if (s != null) plugin.noise.play(center, s);
        double fx = rng.nextDouble(-1, 1), fz = rng.nextDouble(-1, 1);
        Player by = l.stream().filter(EventsPlugin::shown).min(java.util.Comparator.comparingDouble(p -> p.getLocation().distanceSquared(center))).orElse(null);
        if (by != null) {
            fx = center.getX() - by.getLocation().getX();
            fz = center.getZ() - by.getLocation().getZ();
        }
        double n = Math.max(0.1, Math.hypot(fx, fz));
        for (One o : all) {
            double a = Math.atan2(fz / n, fx / n) + rng.nextDouble(-0.6, 0.6);
            o.ax = Math.cos(a);
            o.az = Math.sin(a);
            o.gone = age + rng.nextInt(1, 7) * 2;
        }
    }

    private void away(One o) {
        String flies = pick.text("flies", null);
        double k = num("scale", 1);
        if (o.hops == 0 && flies != null) {
            Location at = o.it.at.clone();
            drop(o.it);
            at.setPitch(0);
            at.setYaw(Ground.yaw(o.ax, o.az));
            o.it = put(flies, at, k, false);
            o.hops = 1;
            o.gone = age + 2;
            return;
        }
        Location to = o.it.at.clone();
        to.setYaw(Ground.yaw(o.ax, o.az));
        to.setPitch(0);
        if (flee.equals("fly")) {
            if (o.hops >= 4 || !Ground.loaded(world, to.getX() + o.ax * 7, to.getZ() + o.az * 7)) {
                drop(o.it);
                o.it = null;
                return;
            }
            to.add(o.ax * 7, 3.4 + rng.nextDouble(), o.az * 7);
            o.it.move(to, 16);
            if (o.hops == 3) o.it.shrink(15);
            o.gone = age + 16;
        } else if (flee.equals("run")) {
            int y = Ground.top(world, to.getX() + o.ax * 2.4, to.getZ() + o.az * 2.4, false);
            if (o.hops >= 6 || y == Ground.NONE || Math.abs(y + 1 - to.getY()) > 1.5) {
                if (o.hops < 90) {
                    o.it.shrink(6);
                    o.hops = 90;
                    o.gone = age + 8;
                } else {
                    drop(o.it);
                    o.it = null;
                }
                return;
            }
            to.add(o.ax * 2.4, 0, o.az * 2.4);
            to.setY(y + 1);
            o.it.move(to, 8);
            o.gone = age + 8;
        } else {
            if (o.hops >= 2) {
                drop(o.it);
                o.it = null;
                return;
            }
            to.add(o.ax * 0.4, -0.9, o.az * 0.4);
            to.setPitch(40);
            o.it.move(to, 8);
            plugin.noise.play(o.it.at, "minecraft:entity.fishing_bobber.splash 0.5 1.2~1.6");
            Noise.Puff.of("splash 12 0.2 0.1 0.2 0").show(o.home, near(40), false);
            o.hops = 2;
            o.gone = age + 10;
            return;
        }
        o.hops++;
    }
}
