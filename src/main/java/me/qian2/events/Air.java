package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 只有粒子的：螢火蟲、薄霧、滴水、炊煙、旋風、煙火。 */
final class Air extends Show {
    private final List<Noise.Puff> puffs = new ArrayList<>();
    private final int until, beat, count;
    private final double radius, low, high;
    private final String shape, over;
    private final Hums hums;
    private Location at;
    private double way;
    private int next = 20;

    static Air find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Location me = who.getLocation();
        String over = p.text("over", "ground");
        // 先看附近真的有沒有可以發生的地方
        if (!over.equals("ground") && !over.equals("air")) {
            int hits = 0;
            for (int i = 0; i < 40; i++) if (spot(plugin, me, over, 14, 0, 1) != null) hits++;
            if (hits < 5) return null;
        }
        Location at = null;
        String shape = p.text("shape", "around");
        if (!shape.equals("around")) for (int i = 0; i < 40 && at == null; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = p.num("distance", 40, plugin.rng);
            Location l = me.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            int y = Ground.top(l.getWorld(), l.getX(), l.getZ(), true);
            if (y == Ground.NONE || !Ground.wild(l.getWorld(), l.getX(), y, l.getZ()) || Math.abs(y - me.getY()) > 30) continue;
            if (!p.list("units").isEmpty() && !Ground.flat(l.getWorld(), l.getX(), l.getZ(), 2)) continue;
            l.setY(y + 1);
            at = l;
        }
        return !shape.equals("around") && at == null ? null : new Air(plugin, p, me, at, shape, over);
    }

    private Air(EventsPlugin plugin, Kind.Pick p, Location me, Location at, String shape, String over) {
        super(plugin, p, me.clone());
        this.at = at;
        // 炊煙底下要真的有人在煮
        if (at != null && !p.list("units").isEmpty()) scene(at, Ground.yaw(me.getX() - at.getX(), me.getZ() - at.getZ()));
        this.shape = shape;
        this.over = over;
        for (String s : p.list("particles")) puffs.add(Noise.Puff.of(s));
        until = (int) (num("minutes", 2) * 1200);
        beat = Math.max(2, (int) num("beat", 10) / 2 * 2);
        count = (int) num("count", 3);
        radius = num("radius", 14);
        low = num("low", 0.5);
        high = num("high", 2.5);
        way = rng.nextDouble(Math.PI * 2);
        hums = new Hums(10);
    }

    /** 在附近隨機找一個對的位置。 */
    private static Location spot(EventsPlugin plugin, Location me, String over, double radius, double low, double high) {
        double a = plugin.rng.nextDouble(Math.PI * 2), r = radius * Math.sqrt(plugin.rng.nextDouble());
        double x = me.getX() + Math.cos(a) * r, z = me.getZ() + Math.sin(a) * r, up = low + plugin.rng.nextDouble() * Math.max(0.01, high - low);
        if (over.equals("air")) return new Location(me.getWorld(), x, me.getY() + up, z);
        int y = Ground.top(me.getWorld(), x, z, true);
        if (y == Ground.NONE || Math.abs(y - me.getY()) > 18) return null;
        Block b = me.getWorld().getBlockAt((int) Math.floor(x), y, (int) Math.floor(z));
        if (over.equals("leaves")) {
            // 從樹葉底下往下滴
            if (!b.getType().name().endsWith("_LEAVES")) return null;
            for (int i = 0; i < 12 && b.getType().name().endsWith("_LEAVES"); i++) b = b.getRelative(0, -1, 0);
            return b.isEmpty() ? new Location(me.getWorld(), x, b.getY() + 0.95, z) : null;
        }
        if (over.equals("water") && b.getType() != Material.WATER || over.equals("ground") && b.isLiquid()) return null;
        if (!Set.contains(over) && !Kind.any(List.of(over), b.getType().name().toLowerCase(Locale.ROOT))) return null;
        return new Location(me.getWorld(), x, y + 1 + up, z);
    }

    private static final java.util.Set<String> Set = java.util.Set.of("water", "ground", "leaves", "air");

    @Override
    boolean step() {
        List<Player> l = near(90);
        if (l.isEmpty() || puffs.isEmpty()) return false;
        for (Model.Puppet p : puppets) p.pose(age);
        if (at != null && !puppets.isEmpty() && age % 20 == 0) {
            center = at;
            greet(l, 7);
        }
        // 還有人站在旁邊就先別收
        if (age > until && (puppets.isEmpty() || closest(at, l) > 30 || age > until + 12000)) return false;
        if (!pick.kind().at(Kind.time(world)) && age >= 600 && (puppets.isEmpty() || closest(at, l) > 30)) return false;
        if (at != null) hums.tick(at);
        switch (shape) {
            case "around" -> {
                if (age % beat != 0) return true;
                for (Player p : l) {
                    Location me = p.getLocation();
                    if (at == null && age % 20 == 0) hums.tick(me.clone().add(Math.cos(way) * 9, 2, Math.sin(way) * 9));
                    for (int i = 0; i < count; i++) {
                        Location s = spot(plugin, me, over, radius, low, high);
                        if (s == null) continue;
                        Noise.Puff f = puffs.get(rng.nextInt(puffs.size()));
                        double wind = pick.num("wind", 0, rng);
                        if (wind > 0) f.blow(s, List.of(p), Math.cos(way) * wind, 0.02, Math.sin(way) * wind);
                        else f.show(s, List.of(p), false);
                    }
                }
            }
            case "column" -> { if (age % beat == 0) for (Noise.Puff f : puffs) f.show(at, l, true); }
            case "whirl" -> {
                if (age % 40 == 0) way += rng.nextDouble(-0.7, 0.7);
                double nx = at.getX() + Math.cos(way) * 0.16, nz = at.getZ() + Math.sin(way) * 0.16;
                int y = Ground.top(world, nx, nz, true);
                if (y == Ground.NONE || Math.abs(y + 1 - at.getY()) > 2 || !Ground.wild(world, nx, y, nz)) way += 1.4;
                else at = new Location(world, nx, y + 1, nz);
                for (int i = 0; i < count; i++) {
                    double h = rng.nextDouble(high), a = age * 0.35 + h * 1.5 + i * 2.1, r = 0.25 + h * 0.28;
                    puffs.get(rng.nextInt(puffs.size())).show(at.clone().add(Math.cos(a) * r, h, Math.sin(a) * r), l, false);
                }
            }
            case "burst" -> {
                if (age < next) return true;
                next = age + (int) num("gap", 40);
                Location s = at.clone().add(rng.nextDouble(-14, 14), rng.nextDouble(26, 44), rng.nextDouble(-14, 14));
                puffs.get(rng.nextInt(puffs.size())).show(s, l, true);
                for (String n : pick.list("bang")) plugin.noise.play(s, n);
            }
            default -> { return false; }
        }
        return true;
    }
}
