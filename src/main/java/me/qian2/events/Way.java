package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 從一個點往外找走得到的地方，屋裡也可以：會過門、上下樓梯和半磚。
 * 只看已經載入的區塊，最多看幾千格，一場只算一次。
 */
final class Way {
    private static final int MOST = 4500, FAR = 56;

    /** 走得到的一格。feet 是腳底真正的高度，from 是往中心走的下一格，steps 是離中心幾步。 */
    record Cell(int x, int y, int z, double feet, Cell from, int steps) {}

    private final World w;
    private final Map<Long, Cell> seen = new HashMap<>();
    final List<Cell> all = new ArrayList<>();

    Way(Location middle) {
        w = middle.getWorld();
        int x = middle.getBlockX(), z = middle.getBlockZ();
        // 站在半磚上時，腳在那一格裡面
        for (int y : new int[]{middle.getBlockY(), middle.getBlockY() + 1, middle.getBlockY() - 1}) {
            double f = feet(x, y, z);
            if (Double.isNaN(f) || Math.abs(f - middle.getY()) > 0.8) continue;
            spread(new Cell(x, y, z, f, null, 0));
            return;
        }
    }

    private static long key(int x, int y, int z) { return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | y + 2048 & 0xFFFL; }

    private void spread(Cell first) {
        ArrayDeque<Cell> todo = new ArrayDeque<>();
        todo.add(first);
        seen.put(key(first.x, first.y, first.z), first);
        while (!todo.isEmpty() && all.size() < MOST) {
            Cell c = todo.poll();
            all.add(c);
            if (c.steps >= FAR) continue;
            boolean[] side = new boolean[4];
            for (int i = 0; i < 8; i++) {
                int dx = new int[]{1, 0, -1, 0, 1, -1, -1, 1}[i], dz = new int[]{0, 1, 0, -1, 1, 1, -1, -1}[i];
                // 斜著走要兩邊都空著，不然會穿過牆角
                if (i >= 4 && !(side[i - 4] && side[(i - 3) % 4])) continue;
                for (int y : new int[]{c.y, c.y + 1, c.y - 1}) {
                    double f = feet(c.x + dx, y, c.z + dz);
                    if (Double.isNaN(f) || Math.abs(f - c.feet) > (i < 4 ? 1.01 : 0.2)) continue;
                    if (i < 4) side[i] = Math.abs(f - c.feet) < 0.2;
                    if (seen.containsKey(key(c.x + dx, y, c.z + dz))) break;
                    Cell n = new Cell(c.x + dx, y, c.z + dz, f, c, c.steps + 1);
                    seen.put(key(n.x, n.y, n.z), n);
                    todo.add(n);
                    break;
                }
            }
        }
    }

    /** 站在這一格，腳底多高。站不了就是 NaN。 */
    private double feet(int x, int y, int z) {
        if (!Ground.loaded(w, x, z)) return Double.NaN;
        Block b = w.getBlockAt(x, y, z);
        if (!through(w.getBlockAt(x, y + 1, z))) return Double.NaN;
        if (b.getBlockData() instanceof Stairs s && s.getHalf() == Bisected.Half.BOTTOM) return through(w.getBlockAt(x, y + 2, z)) ? y + 0.5 : Double.NaN;
        if (!through(b)) {
            double h = b.isLiquid() ? 1 : b.getBoundingBox().getMaxY() - y;
            return h <= 0.57 && !Tag.BEDS.isTagged(b.getType()) ? y + h : Double.NaN;
        }
        Block d = w.getBlockAt(x, y - 1, z);
        if (through(d) || d.isLiquid()) return Double.NaN;
        double h = d.getBoundingBox().getMaxY() - (y - 1);
        return h > 0.9 && h < 1.01 ? y - 1 + h : Double.NaN;
    }

    private static boolean through(Block b) { return !b.isLiquid() && (b.isPassable() || Tag.DOORS.isTagged(b.getType()) || Tag.FENCE_GATES.isTagged(b.getType())); }

    /** 這個位置是哪一格，走不到就是 null。 */
    Cell at(double x, double feet, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(feet + 0.01), bz = (int) Math.floor(z);
        for (int y : new int[]{by, by + 1, by - 1}) {
            Cell c = seen.get(key(bx, y, bz));
            if (c != null && Math.abs(c.feet - feet) < 1.01) return c;
        }
        return null;
    }

    int far() { return all.isEmpty() ? 0 : all.get(all.size() - 1).steps; }

    /** 直直走過去，每一步都踩得到，而且高低一樣。 */
    boolean straight(Location a, Location b) {
        double d = Show.flat(a, b);
        for (double i = 0; i <= d; i += 0.3) {
            double k = d < 0.01 ? 0 : i / d, x = a.getX() + (b.getX() - a.getX()) * k, z = a.getZ() + (b.getZ() - a.getZ()) * k;
            Vector side = b.toVector().subtract(a.toVector()).setY(0);
            if (side.lengthSquared() > 0.01) side = side.normalize().crossProduct(new Vector(0, 1, 0)).multiply(0.3);
            for (int s = -1; s <= 1; s++) {
                Cell c = at(x + side.getX() * s, a.getY(), z + side.getZ() * s);
                if (c == null || Math.abs(c.feet - a.getY()) > 0.1) return false;
            }
        }
        return true;
    }

    private Location spot(Cell c) { return new Location(w, c.x + 0.5, c.feet, c.z + 0.5); }

    /** 從外面那一格走到 to，能走直線就走直線，每一步大約一格。 */
    List<Location> path(Cell c, Location to) {
        List<Location> l = new ArrayList<>();
        for (Cell i = c; i != null; i = i.from) {
            l.add(spot(i));
            // 看得到要坐的地方就直接過去，不用先繞到正中間
            if (straight(spot(i), to)) break;
        }
        l.add(to.clone());
        List<Location> out = new ArrayList<>(List.of(l.get(0)));
        for (int i = 0; i < l.size() - 1; ) {
            int j = i + 1;
            for (int k = Math.min(l.size() - 1, i + 14); k > j; k--) if (straight(l.get(i), l.get(k))) {
                j = k;
                break;
            }
            Location a = l.get(i), b = l.get(j);
            int n = Math.max(1, (int) Math.round(Show.flat(a, b)));
            for (int k = 1; k <= n; k++) {
                Location q = a.clone().add(b.clone().subtract(a).toVector().multiply(k / (double) n));
                out.add(q);
            }
            i = j;
        }
        for (int i = 0; i < out.size(); i++) {
            Location a = out.get(Math.min(i, out.size() - 2)), b = out.get(Math.min(i, out.size() - 2) + 1);
            out.get(i).setYaw(Ground.yaw(b.getX() - a.getX(), b.getZ() - a.getZ()));
        }
        return out;
    }
}
