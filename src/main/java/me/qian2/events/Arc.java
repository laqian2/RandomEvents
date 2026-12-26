package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** 雨後的彩虹，在太陽對面。擺好就不動，慢慢變明顯再慢慢變淡。 */
final class Arc extends Show {
    private final List<BlockDisplay> all = new ArrayList<>();
    private final List<Transformation> thin = new ArrayList<>(), full = new ArrayList<>();
    private final int until;
    private int end = -1;

    static Arc find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Location me = who.getLocation();
        double r = Math.min(84, (me.getWorld().getViewDistance() - 2) * 16);
        // 早上太陽在東邊，彩虹就在西邊
        double x = me.getX() + (me.getWorld().getTime() % 24000 < 6000 ? -r : r), z = me.getZ() + plugin.rng.nextDouble(-20, 20);
        for (int s = -1; s <= 1; s++) if (!Ground.loaded(me.getWorld(), x, z + s * 44)) return null;
        return new Arc(plugin, p, me, x, z);
    }

    private Arc(EventsPlugin plugin, Kind.Pick p, Location me, double x, double z) {
        super(plugin, p, me.clone());
        until = (int) (num("minutes", 2.5) * 1200);
        List<String> bands = p.list("bands");
        Location at = new Location(world, x, me.getY() - 6, z);
        int n = 13;
        for (int b = 0; b < bands.size(); b++) {
            double r = num("span", 42) - b * 1.25;
            org.bukkit.block.data.BlockData d = org.bukkit.Bukkit.createBlockData(bands.get(b));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * (i + 0.5) / n;
                Vector3f c = new Vector3f(0, (float) (Math.sin(a) * r), (float) (Math.cos(a) * r));
                Quaternionf q = new Quaternionf().rotateX((float) -a);
                float len = (float) (Math.PI * r / n * 1.02);
                Transformation[] t = new Transformation[2];
                for (int k = 0; k < 2; k++) {
                    // 沿著弧線的是 y 軸，厚度是 z 軸
                    Vector3f s = new Vector3f(0.06f, len, k == 0 ? 0.02f : 1.25f);
                    t[k] = new Transformation(new Vector3f(c).sub(new Vector3f(0.5f, 0.5f, 0.5f).mul(s).rotate(q)), q, s, new Quaternionf());
                }
                thin.add(t[0]);
                full.add(t[1]);
                all.add(world.spawn(at, BlockDisplay.class, e -> {
                    e.setPersistent(false);
                    e.addScoreboardTag(TAG);
                    e.setBlock(d);
                    e.setViewRange(2.2f);
                    e.setBrightness(new Display.Brightness(12, 15));
                    e.setTransformation(t[0]);
                }));
            }
        }
    }

    private void go(List<Transformation> to, int ticks) {
        for (int i = 0; i < all.size(); i++) {
            all.get(i).setInterpolationDuration(ticks);
            all.get(i).setInterpolationDelay(0);
            all.get(i).setTransformation(to.get(i));
        }
    }

    @Override
    boolean step() {
        if (age == 6) go(full, 240);
        if (end < 0 && (age >= until || near(110).isEmpty())) {
            end = age + (age >= until ? 244 : 64);
            go(thin, end - age - 4);
        }
        return end < 0 || age < end;
    }

    @Override
    void leave() {
        if (end >= 0 && end - age < 30) return;
        end = age + 24;
        go(thin, 20);
    }

    @Override
    boolean owns(org.bukkit.entity.Entity e) { return e instanceof BlockDisplay && all.contains(e); }

    @Override
    int parts() { return all.size(); }

    @Override
    void end() {
        all.forEach(org.bukkit.entity.Entity::remove);
        all.clear();
    }
}
