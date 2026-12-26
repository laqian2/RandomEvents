package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** 一陣一陣的大風。葉子真的往同一邊飛過去，飛遠了就回到上風處再來一次，所以片數固定。 */
final class Wind extends Show {
    private static final int PACE = 10;

    private final Player who;
    private final List<Noise.Puff> puffs = new ArrayList<>();
    private final List<String> gusts = pick.list("noise");
    private final double way, speed, wide, high;
    private final int until, count;
    private int blow;

    static Wind find(EventsPlugin plugin, Kind.Pick p, Player who) { return Ground.outside(who.getLocation()) ? new Wind(plugin, p, who) : null; }

    private Wind(EventsPlugin plugin, Kind.Pick p, Player who) {
        super(plugin, p, who.getLocation());
        this.who = who;
        for (String s : p.list("particles")) puffs.add(Noise.Puff.of(s));
        way = rng.nextDouble(Math.PI * 2);
        speed = num("speed", 7);
        wide = num("radius", 15);
        high = num("high", 6);
        count = (int) num("count", 3);
        until = (int) (num("minutes", 2.5) * 1200);
        blow = 10;
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++) put(w[0], upwind(rng.nextDouble(-wide, wide)), num("scale", 1) * (w.length > 2 ? Kind.range(w[2], rng) : 1), true);
        }
    }

    /** 沿著風向 along 的地方，左右和高低隨機，不會在地底下。 */
    private Location upwind(double along) {
        double side = rng.nextDouble(-wide, wide);
        Location l = center.clone().add(Math.cos(way) * along - Math.sin(way) * side, 0, Math.sin(way) * along + Math.cos(way) * side);
        return lift(l, center.getY() + rng.nextDouble(0.3, high));
    }

    private Location lift(Location l, double y) {
        int top = Ground.top(world, l.getX(), l.getZ(), false);
        l.setY(top == Ground.NONE ? y : Math.max(y, top + 1.25));
        return l;
    }

    /** 現在風多大，0 到 1。開始和結束都慢慢來。 */
    private double force() {
        double fade = Math.min(1, Math.min(age / 160.0, (until - age) / 200.0)), wave = Math.sin(age / 52.0) * 0.32 + Math.sin(age / 19.0) * 0.1;
        return Math.max(0, fade * (0.6 + wave));
    }

    @Override
    boolean step() {
        if (age > until || !who.isOnline() || who.getWorld() != world) return false;
        List<Player> l = near(60);
        double f = force();
        if (age % PACE == 0) {
            center = who.getLocation();
            for (int i = 0; i < puppets.size(); i++) {
                Model.Puppet p = puppets.get(i);
                if (!p.alive()) return false;
                double along = (p.at.getX() - center.getX()) * Math.cos(way) + (p.at.getZ() - center.getZ()) * Math.sin(way);
                // 飛遠的縮到不見後拿掉，在上風處放一片新的。不能搬回去，不然會看到它一路倒著飛
                if (p.faded) {
                    p.remove();
                    p = p.again(upwind(-wide), rng);
                    puppets.set(i, p);
                } else if (along > wide || flat(p.at, center) > wide * 2) p.shrink(PACE - 2);
                double go = speed * (0.35 + f) * PACE / 20 * rng.nextDouble(0.8, 1.2), side = rng.nextDouble(-0.7, 0.7);
                Location to = p.at.clone().add(Math.cos(way) * go - Math.sin(way) * side, 0, Math.sin(way) * go + Math.cos(way) * side);
                lift(to, p.at.getY() + rng.nextDouble(-0.9, 0.75) + (p.at.getY() > center.getY() + high ? -0.6 : 0));
                to.setYaw(p.at.getYaw() + rng.nextFloat() * 90 - 45);
                p.move(to, PACE);
            }
        }
        for (Model.Puppet p : puppets) if (!p.faded) p.pose(age);
        if (age % 4 == 0 && !puffs.isEmpty()) for (Player p : l) {
            if (!Ground.outside(p.getLocation())) continue;
            for (int i = 0; i < Math.round(count * f * 1.6); i++) {
                Location s = p.getLocation().add(rng.nextDouble(-9, 9) - Math.cos(way) * 7, rng.nextDouble(0.2, high), rng.nextDouble(-9, 9) - Math.sin(way) * 7);
                int top = Ground.top(world, s.getX(), s.getZ(), false);
                if (top != Ground.NONE && s.getY() < top + 1) s.setY(top + 1.2);
                puffs.get(rng.nextInt(puffs.size())).blow(s, List.of(p), Math.cos(way) * (0.3 + f * 0.7), rng.nextDouble(-0.02, 0.05), Math.sin(way) * (0.3 + f * 0.7));
            }
        }
        if (age >= blow && !gusts.isEmpty() && f > 0.15) {
            String[] g = gusts.get(rng.nextInt(gusts.size())).trim().split("\\s+");
            blow = age + (int) (g.length > 3 ? Kind.range(g[3], rng) : 60);
            for (Player p : l) {
                // 躲進屋裡，風聲變小
                double in = Ground.outside(p.getLocation()) ? 1 : 0.35;
                plugin.noise.only(p, p.getLocation().add(-Math.cos(way) * 6, 2, -Math.sin(way) * 6), g[0], Kind.range(g[1], rng) * (0.4 + f) * in, Kind.range(g[2], rng));
            }
        }
        return !l.isEmpty();
    }

    @Override
    boolean patient() { return false; }
}
