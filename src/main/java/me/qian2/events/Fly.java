package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 從天上經過。整群走同一條路線，一秒才送一次位置，中間由玩家的電腦補順。 */
final class Fly extends Show {
    private static final class Unit {
        final String model;
        final double x, y, z, scale;
        final boolean late;
        Model.Puppet it;
        boolean gone, fading;
        int last = Integer.MAX_VALUE;
        Unit(String model, double x, double y, double z, double scale, boolean late) {
            this.model = model;
            this.x = x;
            this.y = y;
            this.z = z;
            this.scale = scale;
            this.late = late;
        }
    }

    private final double dx, dz, half, aside, base, speed, bend, wave, waves, rise, spin, sink;
    private final Location from;
    private final int pace;
    private final boolean nose;
    private final List<Unit> units = new ArrayList<>();
    private final List<Noise.Puff> trail = new ArrayList<>();
    private final Hums hums;
    private final double ring, turn, tilt;
    private final Location lead;
    private int skip;

    static Fly find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Random rng = plugin.rng;
        World w = who.getWorld();
        Location me = who.getLocation();
        double half = Math.min(p.num("reach", 104, rng), (w.getViewDistance() - 1) * 16);
        boolean nether = Ground.nether(w);
        if (nether) half = Math.min(half, 64);
        for (int i = 0; i < (nether ? 60 : 6); i++) {
            double a = rng.nextDouble(Math.PI * 2), aside = p.num("aside", 16, rng) * (rng.nextBoolean() ? 1 : -1), dx = Math.cos(a), dz = Math.sin(a), wide = p.num("width", 6, rng);
            int top = me.getBlockY();
            boolean water = p.yes("over-water");
            // 地獄裡在岩漿上走的，高度就是岩漿面，不用量地形
            if (!nether || !water) for (double d = -half; d <= half; d += 8) for (int s = -1; s <= 1; s++) {
                int y = Ground.top(w, me.getX() + dx * d - dz * (aside + s * wide), me.getZ() + dz * d + dx * (aside + s * wide), true);
                if (y != Ground.NONE) top = Math.max(top, y);
            }
            // 山太高、有空島或高塔擋著，就換個方向
            double base = top + p.num("height", 20, rng);
            if (base > me.getY() + p.num("highest", 62, rng) || base > w.getMaxHeight() + 40) continue;
            if (water && !w.getBlockAt((int) (me.getX() - dz * aside), w.getSeaLevel() - 1, (int) (me.getZ() + dx * aside)).isLiquid()) continue;
            if (nether && !clear(w, me, dx, dz, aside, half, water ? w.getSeaLevel() + 1 : base, water)) continue;
            Fly f = new Fly(plugin, p, me, dx, dz, half, aside, water ? w.getSeaLevel() - 0.12 + p.num("height", 0, rng) : base);
            // 對正在跑的人，從比較近的地方開始，不然等牠飛到，人已經走了
            if (who.moving()) f.skip = (int) (Math.max(0, half - 52) / f.speed);
            return f;
        }
        return null;
    }

    /** 地獄裡到處是岩壁，整條路線都要是空的；在岩漿裡游的，底下要一路都是岩漿。 */
    private static boolean clear(World w, Location me, double dx, double dz, double aside, double half, double y, boolean lava) {
        int bad = 0, all = 0;
        for (double d = -half; d <= half; d += 4, all++) {
            double x = me.getX() + dx * d - dz * aside, z = me.getZ() + dz * d + dx * aside;
            int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
            if (!Ground.loaded(w, x, z) || w.getType(bx, by, bz).isSolid() || w.getType(bx, by + 2, bz).isSolid() || lava && w.getType(bx, w.getSeaLevel() - 1, bz) != org.bukkit.Material.LAVA) bad++;
        }
        return bad <= all * 0.12;
    }

    private Fly(EventsPlugin plugin, Kind.Pick p, Location me, double dx, double dz, double half, double aside, double base) {
        super(plugin, p, me.clone());
        from = me.clone();
        this.dx = dx;
        this.dz = dz;
        this.half = half;
        this.aside = aside;
        this.base = base;
        speed = Math.max(0.004, num("speed", 4) / 20);
        bend = num("bend", 6) * (rng.nextBoolean() ? 1 : -1);
        wave = num("wave", 0.6);
        waves = Math.max(4, num("wave-length", 40));
        rise = num("rise", 0);
        spin = num("spin", 0);
        sink = num("sink", 0);
        nose = p.yes("nose");
        lean = (float) (-num("lean", 0) * Math.signum(aside));
        pace = Math.max(4, Math.min(40, (int) num("pace", 20)));
        for (String s : p.list("trail")) trail.add(Noise.Puff.of(s));
        hums = new Hums((int) num("noise-after", 60));
        double gap = num("gap", 2.5), scale = num("scale", 1);
        String form = p.text("form", "loose");
        ring = form.equals("ring") ? num("ring", 8) : 0;
        turn = Math.toRadians(num("turn", 8)) / 20 * (rng.nextBoolean() ? 1 : -1);
        tilt = Math.toRadians(num("tilt", 24));
        int around = 0;
        int n = 0;
        for (String s : p.list("units")) {
            String[] part = s.split(" at ");
            String[] w = part[0].trim().split("\\s+");
            int count = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            double k = scale * (w.length > 2 ? Kind.range(w[2], rng) : 1);
            if (part.length > 1) {
                org.joml.Vector3f v = Model.vec(part[1]);
                units.add(new Unit(w[0], v.x, v.y, v.z, k, false));
                continue;
            }
            // 繞圈的：每一種自己均分一圈，後面寫的在裡面、反著轉
            if (ring > 0) {
                for (int i = 0; i < count; i++) units.add(new Unit(w[0], Math.PI * 2 * i / count, around, 0, k * rng.nextDouble(0.9, 1.1), false));
                around++;
                continue;
            }
            for (int i = 0; i < count; i++, n++) {
                boolean late = p.yes("late") && i == count - 1 && count > 2;
                double x, y, z;
                switch (form) {
                    case "v" -> {
                        int row = (n + 1) / 2;
                        x = (n % 2 == 0 ? 1 : -1) * row * gap;
                        z = -row * gap * 0.9 + rng.nextDouble(-0.3, 0.3) * gap;
                        y = rng.nextDouble(-0.25, 0.25) * gap;
                    }
                    case "line" -> {
                        x = 0;
                        y = 0;
                        z = -n * gap;
                    }
                    default -> {
                        double r = gap * Math.sqrt(n);
                        x = Math.cos(n * 2.4) * r + rng.nextDouble(-0.4, 0.4) * gap;
                        z = Math.sin(n * 2.4) * r * 1.4;
                        // 在水面和岩漿面上的高度要一樣，不然會浮空或沉下去
                        y = p.yes("over-water") ? 0 : rng.nextDouble(-0.6, 0.6) * gap;
                    }
                }
                units.add(new Unit(w[0], x, y, z - (late ? gap * 5 : 0), k * rng.nextDouble(0.94, 1.06), late));
            }
        }
        double front = units.stream().mapToDouble(u -> u.z).max().orElse(0);
        lead = spot(front, units.get(0));
    }

    private Location spot(double d, Unit u) {
        if (ring > 0) return circle(d, u);
        double turn = Math.sin(Math.PI * d / (2 * half)), side = aside + u.x + bend * turn, along = d - half;
        double y = base + u.y + wave * Math.sin(2 * Math.PI * (d / waves)) + rise * d / speed / 20 - sink * turn;
        double lean = bend * Math.PI / (2 * half) * Math.cos(Math.PI * d / (2 * half));
        Location l = new Location(world, from.getX() + dx * along - dz * side, y, from.getZ() + dz * along + dx * side);
        l.setYaw(Ground.yaw(dx - dz * lean, dz + dx * lean));
        if (nose) l.setPitch((float) -Math.toDegrees(Math.atan(wave * 2 * Math.PI / waves * Math.cos(2 * Math.PI * d / waves) + rise / speed / 20)));
        if (spin != 0) l.setYaw(l.getYaw() + (float) (spin * d / speed / 20));
        return l;
    }

    /** 在圈上的位置。最後那一段慢慢散開。x 是在圈上的角度，y 是第幾圈。 */
    private Location circle(double d, Unit u) {
        double t = d / speed, a = u.x + turn * t * (u.y > 0 ? -1.6 : 1), r = ring * (1 - 0.42 * u.y), end = Math.max(0, d / (2 * half) - 0.82) / 0.18, along = d - half;
        r *= 1 + 1.6 * end * end;
        double p = Math.cos(a) * r, q = Math.sin(a) * r, side = aside + p, front = along + q * Math.cos(tilt);
        Location l = new Location(world, from.getX() + dx * front - dz * side, base + q * Math.sin(tilt) + wave * Math.sin(t / 60 + u.x * 3), from.getZ() + dz * front + dx * side);
        if (nose) {
            // 會飛的要朝著前進的方向
            double w = u.y > 0 ? -1 : 1, s = -Math.sin(a) * w, f = Math.cos(a) * Math.cos(tilt) * w;
            l.setYaw(Ground.yaw(dx * f - dz * s, dz * f + dx * s));
        } else l.setYaw((float) Math.toDegrees(a));
        return l;
    }

    @Override
    Location trace() { return new Location(world, from.getX() + dx * half - dz * aside, base, from.getZ() + dz * half + dx * aside); }

    private double done(Unit u, int t) {
        double d = (t + skip) * speed + u.z;
        // 跟不上的那隻會慢慢追上來
        return u.late ? d + Math.min(1, Math.max(0, d / half)) * num("gap", 2.5) * 3 : d;
    }

    @Override
    boolean step() {
        boolean any = false;
        for (Unit u : units) {
            if (u.gone) continue;
            double d = done(u, age);
            if (u.it == null) {
                any = true;
                if (d < 0) continue;
                Location at = spot(d, u);
                if (!Ground.loaded(world, at.getX(), at.getZ())) {
                    if (d > half) u.gone = true;
                    continue;
                }
                u.it = put(u.model, at, u.scale, true);
                continue;
            }
            if (d > 2 * half || age >= u.last || !u.it.alive()) {
                drop(u.it);
                u.gone = true;
                continue;
            }
            any = true;
            if (!u.fading && d > 2 * half - speed * 40) {
                u.fading = true;
                fade(u.it, 38, units.size());
            }
            u.it.pose(age);
            if (age % pace == 0) {
                Location to = spot(done(u, age + pace), u);
                if (Ground.loaded(world, to.getX(), to.getZ())) u.it.move(to, pace);
                else if (u.last == Integer.MAX_VALUE) {
                    // 前面沒載入，過不去，就在這裡淡掉
                    if (!u.fading) fade(u.it, 18, units.size());
                    u.fading = true;
                    u.last = age + 20;
                }
            }
        }
        Location now = units.stream().filter(u -> u.it != null && !u.gone).map(u -> u.it.at).findFirst().orElse(null);
        if (now != null) {
            lead.setX(now.getX());
            lead.setY(now.getY());
            lead.setZ(now.getZ());
            hums.tick(lead);
            if (!trail.isEmpty() && age % 6 == 0) for (Unit u : units) if (u.it != null && !u.gone) for (Noise.Puff f : trail) f.show(u.it.at, near(110), true);
        }
        return any && !near(150).isEmpty();
    }

    @Override
    boolean patient() { return false; }
}
