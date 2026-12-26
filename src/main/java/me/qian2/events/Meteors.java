package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** 一整晚零星劃過的流星。同時最多兩三顆，各自一秒左右就收掉。 */
final class Meteors extends Show {
    private record Star(Model.Puppet it, Location to, int go, int gone) {}

    private final int until;
    private final List<Star> stars = new ArrayList<>();
    private final List<Star> sent = new ArrayList<>();
    private int next = 40;

    Meteors(EventsPlugin plugin, Kind.Pick p, Stand who) {
        super(plugin, p, who.getLocation());
        until = (int) (num("minutes", 5) * 1200);
    }

    @Override
    boolean step() {
        for (Star s : new ArrayList<>(stars)) {
            if (age == s.go || age == s.go + 1) {
                s.it.move(s.to, s.gone - s.go - 4);
                sent.add(s);
            }
            if (!s.it.faded && age >= s.gone - 8) s.it.shrink(8);
            if (age >= s.gone) {
                drop(s.it);
                stars.remove(s);
            }
        }
        boolean on = age < until && !Kind.time(world).equals("day");
        if (on && age >= next && stars.size() < 4) {
            next = age + (int) num("gap", 90);
            List<Player> l = near(150);
            l.removeIf(p -> !Ground.outside(p.getLocation()));
            if (!l.isEmpty()) star(l.get(rng.nextInt(l.size())).getLocation());
        }
        return on ? !near(1e6).isEmpty() : !stars.isEmpty();
    }

    private void star(Location me) {
        boolean huge = rng.nextInt(100) < num("huge", 6), up = pick.yes("up");
        double a = rng.nextDouble(Math.PI * 2), r = rng.nextDouble(30, 62), h = a + Math.PI / 2 * (rng.nextBoolean() ? 1 : -1) + rng.nextDouble(-0.5, 0.5), len = huge ? 95 : rng.nextDouble(45, 80), drop = rng.nextDouble(12, 26) * (up ? -1 : 1);
        Location s = me.clone().add(Math.cos(a) * r - Math.cos(h) * len / 2, rng.nextDouble(52, 72) + (up ? -20 : 0), Math.sin(a) * r - Math.sin(h) * len / 2), e = s.clone().add(Math.cos(h) * len, -drop, Math.sin(h) * len);
        int top = Ground.top(world, e.getX(), e.getZ(), true);
        if (top == Ground.NONE || top + 8 > e.getY() || !Ground.loaded(world, s.getX(), s.getZ())) return;
        s.setYaw(Ground.yaw(Math.cos(h), Math.sin(h)));
        s.setPitch((float) Math.toDegrees(Math.atan2(drop, len)));
        e.setYaw(s.getYaw());
        e.setPitch(s.getPitch());
        int take = huge ? 44 : (int) rng.nextDouble(16, 28);
        stars.add(new Star(put(pick.text("model", "meteor"), s, num("scale", 1) * (huge ? 2.2 : rng.nextDouble(0.6, 1.1)), false), e, age + 4, age + 8 + take));
        if (huge) plugin.noise.play(e, "minecraft:entity.firework_rocket.launch 5 0.5");
    }
}
