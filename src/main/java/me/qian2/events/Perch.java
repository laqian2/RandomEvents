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
        /** 還在水裡，到這個時間才浮上來。 */
        int rise;
        boolean bubbled;
        double ax, az;
        int hops;
        /** 還在飛過來，落地後換成哪個造型。 */
        String lands;
    }

    private final List<One> all = new ArrayList<>();
    private final double shy;
    private final int until;
    private final String flee;
    private final Hums hums;
    private final List<Noise.Puff> glow = new ArrayList<>();
    private final boolean ring;
    private boolean off;

    static Perch find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        World w = who.getWorld();
        Location me = who.getLocation();
        List<String> on = p.list("spots");
        double shy = p.num("shy", 6, plugin.rng), far = p.num("distance", 18, plugin.rng);
        boolean flies = p.text("flies", null) != null, swims = p.yes("swims");
        Block best = null;
        int rank = 99;
        // 圍成一圈的要一小塊空地，多找幾次
        boolean ring = p.num("ring", 0, plugin.rng) > 0;
        int tries = ring ? 260 : 90;
        for (int i = 0; i < tries && rank > 0; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = plugin.rng.nextDouble(shy + 3, Math.max(shy + 4, far));
            int x = (int) Math.floor(me.getX() + Math.cos(a) * r), z = (int) Math.floor(me.getZ() + Math.sin(a) * r), y = Ground.top(w, x, z, !ring);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 14) continue;
            Block b = w.getBlockAt(x, y, z);
            int k = rank(on, b);
            if (k < rank && ring && !room(w, x + 0.5, y, z + 0.5, p.num("ring", 0, plugin.rng))) continue;
            // 會飛的從遠處飛過來停下，會游的從水裡浮上來；不會飛的只能從沒人看到的地方開始
            if (k < rank && (flies || swims && b.isLiquid() || who.hides(x + 0.5, y + 1, z + 0.5, 0.5, p.num("view", 1.2, plugin.rng))) && (i > (ring ? 130 : tries - 15) || Ground.sees(who.getEyeLocation(), x + 0.5, y + 1.3, z + 0.5)) && (b.isLiquid() || b.getRelative(0, 1, 0).isEmpty() || b.getRelative(0, 1, 0).isPassable())) {
                rank = k;
                best = b;
            }
        }
        return best == null ? null : new Perch(plugin, p, best, on, shy);
    }

    /** 圍得成一圈嗎：圈上大多是差不多高的天然地面，樹下也可以。 */
    private static boolean room(World w, double x, int y, double z, double r) {
        int bad = 0;
        for (int i = 0; i < 12 && bad < 3; i++) {
            double px = x + Math.cos(i * Math.PI / 6) * r, pz = z + Math.sin(i * Math.PI / 6) * r;
            int t = Ground.top(w, px, pz, false);
            if (t == Ground.NONE || Math.abs(t - y) > 1 || !Ground.wild(w, px, t, pz) || w.getBlockAt((int) Math.floor(px), t, (int) Math.floor(pz)).isLiquid()) bad++;
        }
        return bad < 3;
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
        for (String s : p.list("particles")) glow.add(Noise.Puff.of(s));
        double round = num("ring", 0);
        ring = round > 0;
        center.setY(Ground.surface(first));
        List<Location> spots = new ArrayList<>();
        List<String> units = new ArrayList<>();
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            for (int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1; n > 0; n--) units.add(w[0] + " 1" + (w.length > 2 ? " " + w[2] : ""));
        }
        if (ring) {
            // 圍成一圈，都面向中間
            java.util.Collections.shuffle(units, rng);
            double a0 = rng.nextDouble(Math.PI * 2);
            for (int i = 0; i < units.size(); i++) {
                double a = a0 + Math.PI * 2 * i / units.size() + rng.nextDouble(-0.12, 0.12), r = round * rng.nextDouble(0.9, 1.12), x = center.getX() + Math.cos(a) * r, z = center.getZ() + Math.sin(a) * r;
                int y = Ground.top(world, x, z, false);
                if (y == Ground.NONE || Math.abs(y - first.getY()) > 1 || !Ground.wild(world, x, y, z)) continue;
                Location l = new Location(world, x, Ground.surface(world.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z))), z);
                l.setYaw(Ground.yaw(-Math.cos(a), -Math.sin(a)));
                spots.add(l);
            }
        } else spots.add(center.clone());
        if (!ring) for (int i = 0; i < 24; i++) {
            int x = first.getX() + rng.nextInt(-3, 4), z = first.getZ() + rng.nextInt(-3, 4), y = Ground.top(world, x, z, true);
            if (y == Ground.NONE || Math.abs(y - first.getY()) > 1) continue;
            Block b = world.getBlockAt(x, y, z);
            if (rank(on, b) == 99) continue;
            Location l = new Location(world, x + 0.5, Ground.surface(b), z + 0.5);
            if (spots.stream().noneMatch(s -> s.distanceSquared(l) < 0.6)) spots.add(l);
        }
        int i = 0;
        double from = rng.nextDouble(Math.PI * 2);
        for (String s : units) {
            String[] w = s.trim().split("\\s+");
            int n = 1;
            double k = num("scale", 1) * (w.length > 2 ? Kind.range(w[2], rng) : 1);
            for (int j = 0; j < n && i < spots.size(); j++, i++) {
                One o = new One();
                o.home = spots.get(i).clone();
                Model shape = plugin.library.models.get(w[0]);
                // 浮在水上的，肚子要泡在水裡
                if (pick.yes("swims") && shape != null) o.home.subtract(0, shape.tall * k * 0.33, 0);
                if (!ring) o.home.setYaw(rng.nextFloat() * 360);
                String wings = p.text("flies", null);
                if (wings == null && pick.yes("swims")) {
                    // 先在水裡長好，再一隻一隻浮上來。水淺就潛淺一點
                    Location under = o.home.clone();
                    under.subtract(0, under.getBlock().getRelative(0, -1, 0).isLiquid() ? 1.4 : 0.7, 0);
                    under.setPitch(-35);
                    o.it = put(w[0], under, k * rng.nextDouble(0.92, 1.08), true);
                    o.rise = 48 + i * 14 + rng.nextInt(10);
                } else if (wings == null) o.it = put(w[0], o.home, k * rng.nextDouble(0.92, 1.08), true);
                else {
                    double a = from + rng.nextDouble(-0.25, 0.25), d = rng.nextDouble(24, 32);
                    Location far = o.home.clone().add(Math.cos(a) * d, rng.nextDouble(9, 14), Math.sin(a) * d);
                    far.setYaw(Ground.yaw(-Math.cos(a), -Math.sin(a)));
                    o.it = put(wings, far, k, true);
                    o.lands = w[0];
                }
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
                if (o.lands != null) {
                    land(o);
                    continue;
                }
                if (o.rise > 0) {
                    rise(o);
                    continue;
                }
                if (age >= o.next) {
                    o.next = age + 16 + rng.nextInt(70);
                    fidget(o);
                }
            }
            hums.tick(center);
            if (!glow.isEmpty() && age % 10 == 0) glow.get(rng.nextInt(glow.size())).show(center.clone().add(0, 0.4, 0), near(60), false);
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

    /** 先冒泡泡，再帶著一點水花浮上來。 */
    private void rise(One o) {
        Location top = o.home.clone();
        top.setY(center.getY() + 0.05);
        if (!o.bubbled && age >= o.rise - 14) {
            o.bubbled = true;
            Noise.Puff.of("bubble_pop 5 0.15 0.02 0.15 0.01").show(top, near(40), false);
        }
        if (age < o.rise) return;
        o.it.move(o.home, 8);
        Noise.Puff.of("splash 8 0.18 0.05 0.18 0").show(top, near(40), false);
        plugin.noise.play(top, "minecraft:entity.generic.splash 0.25 1.6~1.9");
        o.rise = 0;
        o.next = age + 24 + rng.nextInt(40);
    }

    /** 飛過來：先滑到旁邊，再換成停著的樣子。 */
    private void land(One o) {
        if (o.hops == 0) {
            if (age < 6) return;
            Location to = o.home.clone();
            to.setYaw(o.it.at.getYaw());
            o.it.move(to, 44);
            o.hops = 1;
            o.next = age + 44;
        } else if (age >= o.next) {
            Location at = o.home.clone();
            at.setYaw(o.it.at.getYaw());
            drop(o.it);
            o.it = put(o.lands, at, num("scale", 1), false);
            o.lands = null;
            o.hops = 0;
            o.next = age + 20 + rng.nextInt(60);
        }
    }

    /** 轉頭、跳一下、啄一口。 */
    private void fidget(One o) {
        Location to = o.home.clone();
        if (ring) {
            // 很安靜，只稍微動一下
            to.setYaw(to.getYaw() + rng.nextFloat() * 16 - 8);
            o.it.move(to, 16);
            o.next += 40;
            return;
        }
        int k = rng.nextInt(3);
        to.setYaw(o.it.at.getYaw() + (k == 1 ? 0 : rng.nextFloat() * 120 - 60));
        if (k == 1) to.setPitch(rng.nextBoolean() ? 32 : 0);
        if (pick.yes("swims")) {
            double r = Math.toRadians(to.getYaw() + 90), n = 0.9;
            Location t = to.clone().add(Math.cos(r) * n, 0, Math.sin(r) * n);
            Block here = world.getBlockAt(to.getBlockX(), (int) Math.floor(center.getY() - 0.05), to.getBlockZ()), next = world.getBlockAt(t.getBlockX(), here.getY(), t.getBlockZ());
            // 只在同一個水面上游，上面也不能有東西
            if (next.isLiquid() && next.getRelative(0, 1, 0).isEmpty() && Math.abs(Ground.surface(next) - Ground.surface(here)) < 0.05) {
                to = t;
                o.home = t;
            }
            to.setPitch(0);
            o.it.move(to, 24);
        } else o.it.move(to, 4);
    }

    private void leave(List<Player> l) {
        off = true;
        // 還沒停好就被嚇到的，直接從空中飛走
        for (One o : all) if (o.lands != null) o.hops = 1;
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

    /** 先縮小、冒一點煙，下一次才真的收掉。 */
    private void gone(One o) {
        if (!o.it.faded) {
            fade(o.it, 12, 1);
            o.gone = age + 14;
        } else {
            drop(o.it);
            o.it = null;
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
            if (o.hops >= 7 || !Ground.loaded(world, to.getX() + o.ax * 7, to.getZ() + o.az * 7)) {
                gone(o);
                return;
            }
            to.add(o.ax * 7, 3.4 + rng.nextDouble(), o.az * 7);
            o.it.move(to, 16);
            o.gone = age + 16;
        } else if (flee.equals("run")) {
            int y = Ground.top(world, to.getX() + o.ax * 2.4, to.getZ() + o.az * 2.4, false);
            if (o.hops >= 13 || y == Ground.NONE || Math.abs(y + 1 - to.getY()) > 1.5) {
                gone(o);
                return;
            }
            to.add(o.ax * 2.4, 0, o.az * 2.4);
            to.setY(y + 1);
            o.it.move(to, 8);
            o.gone = age + 8;
        } else {
            // 還沒浮上來就被嚇到，直接在水裡不見
            if (o.rise > 0) {
                o.rise = 0;
                o.hops = 2;
                o.it.shrink(8);
                o.gone = age + 10;
                return;
            }
            if (o.hops >= 2) {
                drop(o.it);
                o.it = null;
                return;
            }
            to.add(o.ax * 0.4, -0.9, o.az * 0.4);
            to.setPitch(40);
            o.it.shrink(9);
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
