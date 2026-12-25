package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 自己身上的小事：冷的地方吐白氣，上岸滴水。每兩秒看一次。 */
final class Self {
    private final EventsPlugin plugin;
    private final Map<UUID, Integer> wet = new HashMap<>();
    private int beat;

    Self(EventsPlugin plugin) { this.plugin = plugin; }

    void forget(UUID id) { wet.remove(id); }

    void tick() {
        beat++;
        boolean breath = plugin.getConfig().getBoolean("cold-breath", true), drip = plugin.getConfig().getBoolean("dripping", true);
        if (!breath && !drip) return;
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (!EventsPlugin.shown(p) || p.isSneaking()) continue;
            if (drip) {
                if (p.isInWater()) wet.put(p.getUniqueId(), 6);
                else if (wet.getOrDefault(p.getUniqueId(), 0) > 0) {
                    wet.merge(p.getUniqueId(), -1, Integer::sum);
                    show(p, Particle.FALLING_WATER, p.getLocation().add(0, 0.9, 0), 5, new Vector(0.22, 0.35, 0.22));
                    continue;
                }
            }
            if (!breath || (beat + p.getEntityId()) % 2 != 0 || p.isInWater() || !plugin.allowed(p.getWorld())) continue;
            Location e = p.getEyeLocation();
            if (e.getBlock().getTemperature() >= 0.15 || e.getBlock().getLightFromBlocks() > 9) continue;
            Vector d = e.getDirection();
            e.add(d.clone().multiply(0.45)).add(0, -0.18, 0);
            for (Player o : close(p)) for (int i = 0; i < 2; i++) o.spawnParticle(Particle.WHITE_SMOKE, e, 0, d.getX() * 0.04, 0.012, d.getZ() * 0.04, 1);
        }
    }

    private static void show(Player p, Particle what, Location at, int n, Vector v) { for (Player o : close(p)) o.spawnParticle(what, at, n, v.getX(), v.getY(), v.getZ(), 0); }

    private static List<Player> close(Player p) {
        List<Player> l = new ArrayList<>();
        for (Player o : p.getWorld().getPlayers()) if (o.getLocation().distanceSquared(p.getLocation()) < 24 * 24 && o.canSee(p)) l.add(o);
        return l;
    }
}
