package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** 在地上趕路的人和東西。路線先走一遍看通不通，再照著走；沒有碰撞，不會踩到任何機關。 */
final class Walk extends Show {
    private static final class One {
        final Model.Puppet it;
        final double back, side;
        One(Model.Puppet it, double back, double side) {
            this.it = it;
            this.back = back;
            this.side = side;
        }
    }

    private static final int BEAT = 10;
    private static final double[] TURNS = {0, 14, -14, 32, -32, 58, -58};

    private final List<Location> path;
    private final List<One> all = new ArrayList<>();
    private final double speed;
    private final Hums hums;
    private final List<Noise.Puff> trail = new ArrayList<>();
    private double gone;
    private boolean said;
    private int more, leaving = -1;

    static Walk find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        World w = who.getWorld();
        Location me = who.getLocation();
        double from = p.num("from", 32, plugin.rng), keep = p.num("keep", 7, plugin.rng), look = Math.toRadians(who.face() + 90);
        // 還沒跑到的地方，近一點開始也不會被看到冒出來
        if (who.moving()) from = Math.min(from, 20);
        List<Location> best = null;
        double most = 0;
        Location eye = who.getEyeLocation();
        for (int i = 0; i < 30 && most < 0.85; i++) {
            // 從哪一邊來都可以，但不要在眼前冒出來
            double a = look + plugin.rng.nextDouble(-Math.PI, Math.PI), r = from + plugin.rng.nextDouble(10);
            double x = me.getX() + Math.cos(a) * r, z = me.getZ() + Math.sin(a) * r;
            // 朝著從旁邊擦過去的方向走
            double h = a + (plugin.rng.nextBoolean() ? 1 : -1) * (Math.PI - Math.asin(Math.min(0.9, p.num("pass", keep + 3 + plugin.rng.nextDouble(9), plugin.rng) / r)));
            if (!who.moving() && i < 22 && Math.cos(a - look) > 0.5 && Ground.sees(eye, x, Ground.top(w, x, z, false) + 2.3, z)) continue;
            List<Location> l = go(w, x, z, h, 96, me, keep);
            if (l.size() < 34) continue;
            // 挑看得到的路線：看得到的比例，越近越好
            double score = 0;
            for (int j = 0; j < l.size(); j += 5) {
                Location q = l.get(j);
                double d = flat(q, me);
                if (d < 44 && Ground.sees(eye, q.getX(), q.getY() + 1.3, q.getZ())) score += (d < 24 ? 2 : 1) * (1.2 - 0.5 * j / l.size());
            }
            score /= Math.min(l.size(), 80) / 5.0;
            if (score > most) {
                most = score;
                best = l;
            }
        }
        return best == null || most < 0.3 ? null : new Walk(plugin, p, best, me);
    }

    /** 從這裡往這個方向，能順順走多遠就走多遠。 */
    private static List<Location> go(World w, double x, double z, double h, int most, Location me, double keep) {
        List<Location> out = new ArrayList<>();
        int y = Ground.top(w, x, z, false);
        if (y == Ground.NONE || !fine(w, x, y, z)) return out;
        for (int i = 0; i < most; i++) {
            boolean ok = false;
            for (double t : TURNS) {
                double b = h + Math.toRadians(t), nx = x + Math.cos(b), nz = z + Math.sin(b);
                int ny = Ground.top(w, nx, nz, false);
                if (ny == Ground.NONE || Math.abs(ny - y) > 1 || !fine(w, nx, ny, nz)) continue;
                if (me != null && Math.hypot(nx - me.getX(), nz - me.getZ()) < keep && Math.hypot(nx - me.getX(), nz - me.getZ()) < Math.hypot(x - me.getX(), z - me.getZ())) continue;
                Location l = new Location(w, x, y + 1, z);
                l.setYaw(Ground.yaw(nx - x, nz - z));
                out.add(l);
                x = nx;
                z = nz;
                y = ny;
                h = h + Math.toRadians(t) * 0.45;
                ok = true;
                break;
            }
            if (!ok) break;
        }
        return out;
    }

    private static boolean fine(World w, double x, int y, double z) {
        Material m = w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).getType();
        return (Ground.wild(w, x, y, z) || m == Material.DIRT_PATH) && !m.name().endsWith("_LOG") && m != Material.WATER && m != Material.LAVA;
    }

    private Walk(EventsPlugin plugin, Kind.Pick p, List<Location> path, Location me) {
        super(plugin, p, me.clone());
        this.path = path;
        speed = Math.max(0.02, num("speed", 2) / 20);
        double gap = num("gap", 1.8), scale = num("scale", 1), back = 0;
        for (String s : p.list("units")) {
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++, back += gap) all.add(new One(put(w[0], at(-back), scale * (w.length > 2 ? Kind.range(w[2], rng) : 1), true), back, all.isEmpty() ? 0 : rng.nextDouble(-0.25, 0.25)));
        }
        gone = 0;
        hums = new Hums(20);
        for (String s : p.list("trail")) trail.add(Noise.Puff.of(s));
    }

    @Override
    Location trace() { return path.get(path.size() - 1).clone(); }

    private Location at(double d) {
        int i = (int) Math.floor(Math.max(0, Math.min(path.size() - 1.001, d)));
        Location a = path.get(i), b = path.get(Math.min(path.size() - 1, i + 1));
        double k = Math.max(0, Math.min(1, d - i));
        Location l = a.clone().add((b.getX() - a.getX()) * k, 0, (b.getZ() - a.getZ()) * k);
        l.setY(k < 0.5 ? a.getY() : b.getY());
        return l;
    }

    @Override
    boolean step() {
        if (leaving >= 0) return (leaving -= 2) > 0;
        for (One o : all) o.it.pose(age);
        if (age % BEAT == 0) {
            gone += speed * BEAT;
            for (One o : all) {
                Location to = at(gone - o.back);
                double r = Math.toRadians(to.getYaw());
                to.add(Math.cos(r) * o.side, 0, Math.sin(r) * o.side);
                if (!o.it.alive() || !Ground.loaded(world, to.getX(), to.getZ())) return false;
                o.it.move(to, BEAT);
            }
            center = all.get(0).it.at.clone();
            for (Noise.Puff f : trail) f.show(center, near(48), false);
        }
        List<Player> l = near(150);
        hums.tick(center);
        if (!said && age % 20 == 0) speak(l);
        double end = path.size() - 1 + all.get(all.size() - 1).back;
        if (gone < path.size() - 2) return !l.isEmpty() && age < 20 * 60 * 6;
        // 走到底了還有人在看，就再往前走一段
        if (more < 4 && closest(center, l) < 46) {
            more++;
            Location e = path.get(path.size() - 1);
            List<Location> next = go(world, e.getX(), e.getZ(), Math.toRadians(e.getYaw() + 90), 48, null, 0);
            if (next.size() > 10) {
                path.addAll(next.subList(1, next.size()));
                return true;
            }
        }
        if (gone < end && closest(center, l) > 30) return true;
        for (One o : all) o.it.shrink(18);
        leaving = 22;
        return true;
    }

    /** 靠近了會打聲招呼，一趟一次，然後繼續走他的。 */
    private void speak(List<Player> l) {
        List<String> lines = pick.list("say");
        if (lines.isEmpty()) return;
        for (Player p : l) if (EventsPlugin.shown(p) && p.getLocation().distanceSquared(center) < 64) {
            said = true;
            String who = Text.pick(pick.text("speaker", "")), s = Text.pick(lines.get(rng.nextInt(lines.size())));
            for (Player o : l) if (o.getLocation().distanceSquared(center) < 16 * 16) o.sendMessage("§7" + (who.isEmpty() ? s : who + Text.colon() + s));
            return;
        }
    }
}
