package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** 在一小塊地方飛來飛去的：蝴蝶、蜻蜓、飛蛾。 */
final class Flutter extends Show {
    private final int until, pace;
    private final double roam, low, high;

    static Flutter find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        World w = who.getWorld();
        Location me = who.getLocation();
        List<String> on = p.list("spots");
        for (int i = 0; i < 120; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = plugin.rng.nextDouble(3, 15);
            int x = (int) Math.floor(me.getX() + Math.cos(a) * r), z = (int) Math.floor(me.getZ() + Math.sin(a) * r), y = Ground.top(w, x, z, true);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > (w.getEnvironment() == World.Environment.THE_END ? 24 : 9)) continue;
            for (Block b : List.of(w.getBlockAt(x, y + 1, z), w.getBlockAt(x, y, z))) if (Kind.any(on, b.getType().name().toLowerCase(Locale.ROOT)))
                return new Flutter(plugin, p, new Location(w, x + 0.5, y + 1, z + 0.5));
        }
        return null;
    }

    private Flutter(EventsPlugin plugin, Kind.Pick p, Location at) {
        super(plugin, p, at);
        until = (int) (num("minutes", 1.5) * 1200);
        pace = (int) Math.max(4, num("pace", 14));
        roam = num("roam", 2.6);
        low = num("low", 0.5);
        high = num("high", 1.8);
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++) put(w[0], any(), num("scale", 1), true);
        }
    }

    private Location any() { return center.clone().add(rng.nextDouble(-roam, roam), rng.nextDouble(low, high), rng.nextDouble(-roam, roam)); }

    @Override
    boolean step() {
        for (int i = 0; i < puppets.size(); i++) {
            Model.Puppet p = puppets.get(i);
            if (!p.alive()) return false;
            p.pose(age);
            if ((age + i * 6) / 2 % (pace / 2) != 0) continue;
            Location to = any();
            if (!world.getBlockAt(to).isPassable()) continue;
            to.setYaw(Ground.yaw(to.getX() - p.at.getX(), to.getZ() - p.at.getZ()));
            p.move(to, pace);
        }
        // 時間到了，等沒人看著再走
        if (age > until && (age > until + 1800 || age % 10 == 0 && !watched())) return false;
        return !near(40).isEmpty();
    }

    @Override
    boolean patient() { return false; }
}
