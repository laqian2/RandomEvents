package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/** 順著水面漂的東西。路線沿著水走，會跟著河道轉彎，一個接一個漂過去，漂到底就熄掉。 */
final class Drift extends Show {
    private static final class One {
        final String model;
        final double back, side, scale, sway;
        Model.Puppet it;
        int last = -1;
        boolean gone;
        One(String model, double back, double side, double scale, double sway) {
            this.model = model;
            this.back = back;
            this.side = side;
            this.scale = scale;
            this.sway = sway;
        }
    }

    private static final int BEAT = 20;

    private final List<Location> path;
    private final List<One> all = new ArrayList<>();
    private final double speed;
    private final Hums hums;
    private final boolean faces;
    private double gone;

    static Drift find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        List<Location> l = Walk.route(plugin, p, who, true, 0);
        return l == null ? null : new Drift(plugin, p, l);
    }

    private Drift(EventsPlugin plugin, Kind.Pick p, List<Location> path) {
        super(plugin, p, path.get(path.size() / 2).clone());
        this.path = path;
        speed = Math.max(0.01, num("speed", 0.9) / 20);
        double gap = num("gap", 2.4), wide = num("spread", 1.6), scale = num("scale", 1), back = 0;
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++) all.add(new One(w[0], 0, rng.nextDouble(-wide, wide), scale * (w.length > 2 ? Kind.range(w[2], rng) : 1), rng.nextDouble(Math.PI * 2)));
        }
        java.util.Collections.shuffle(all, rng);
        List<One> spaced = new ArrayList<>();
        for (One o : all) {
            spaced.add(new One(o.model, back, o.side, o.scale, o.sway));
            back += gap * rng.nextDouble(0.5, 1.5);
        }
        all.clear();
        all.addAll(spaced);
        hums = new Hums(60);
        faces = p.yes("faces");
    }

    @Override
    Location trace() { return path.get(path.size() / 2).clone(); }

    /** 漂到第 d 格的地方。旁邊不是水就往中間靠。 */
    private Location at(One o, double d) {
        int i = (int) Math.max(0, Math.min(path.size() - 2, Math.floor(d)));
        Location a = path.get(i), b = path.get(i + 1), l = a.clone();
        double k = Math.max(0, Math.min(1, d - i)), side = o.side + 0.35 * Math.sin(d * 0.22 + o.sway), r = Math.toRadians(a.getYaw());
        l.add((b.getX() - a.getX()) * k, 0, (b.getZ() - a.getZ()) * k);
        for (double s = side; ; s *= 0.5) {
            Location t = l.clone().add(Math.cos(r) * s, 0, Math.sin(r) * s);
            if (Math.abs(s) < 0.2 || wet(t, s)) {
                // 燈會慢慢打轉，船要朝著前面
                t.setYaw(faces ? a.getYaw() + (float) (8 * Math.sin(d * 0.3 + o.sway)) : (float) (Math.toDegrees(o.sway) + d * 5));
                return t;
            }
        }
    }

    private boolean wet(Location t, double side) {
        // 燈有寬度，外側半格也要是水
        for (double e : new double[]{0, 0.45}) for (int q = -1; q <= 1; q += 2) {
            int x = (int) Math.floor(t.getX() + e * q), y = (int) Math.floor(t.getY() - 0.05), z = (int) Math.floor(t.getZ() + e * q);
            if (!Ground.loaded(world, x, z) || world.getType(x, y, z) != (Ground.nether(world) ? Material.LAVA : Material.WATER) || !world.getType(x, y + 1, z).isAir()) return false;
        }
        return true;
    }

    @Override
    boolean step() {
        if (age % BEAT == 0) gone += speed * BEAT;
        boolean any = false;
        One first = null;
        for (One o : all) {
            if (o.gone) continue;
            any = true;
            double d = gone - o.back;
            if (d < 0) continue;
            if (o.it == null) {
                Location l = at(o, d);
                if (!Ground.loaded(world, l.getX(), l.getZ())) return false;
                o.it = put(o.model, l, o.scale, true);
                continue;
            }
            if (!o.it.alive()) {
                o.gone = true;
                continue;
            }
            if (o.last >= 0) {
                if (age < o.last) continue;
                drop(o.it);
                o.gone = true;
                continue;
            }
            if (first == null) first = o;
            o.it.pose(age);
            if (age % BEAT != 0) continue;
            Location to = at(o, d + speed * BEAT);
            if (d + speed * BEAT * 2 >= path.size() - 1 || !Ground.loaded(world, to.getX(), to.getZ())) {
                fade(o.it, 38, 4);
                o.last = age + 40;
            }
            if (Ground.loaded(world, to.getX(), to.getZ())) o.it.move(to, BEAT);
        }
        if (first != null) {
            center = first.it.at.clone();
            hums.tick(center);
        }
        return any && age < 20 * 60 * 6 && !near(150).isEmpty();
    }

    @Override
    boolean patient() { return false; }
}
