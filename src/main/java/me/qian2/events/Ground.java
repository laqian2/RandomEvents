package me.qian2.events;

import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 只看已經載入的區塊，從不為了找地方去載入。 */
final class Ground {
    static final int NONE = Integer.MIN_VALUE;
    private static final Set<Material> WILD = EnumSet.noneOf(Material.class);

    private Ground() {}

    static void load(List<String> patterns) {
        WILD.clear();
        for (Material m : Material.values()) if (!m.isLegacy() && m.isBlock() && Kind.any(patterns, m.name().toLowerCase(Locale.ROOT))) WILD.add(m);
    }

    static boolean loaded(World w, double x, double z) { return w.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); }

    /** 最高的方塊，不算樹葉。沒載入就是 NONE。 */
    static int top(World w, double x, double z, boolean leaves) {
        return loaded(w, x, z) ? w.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z), leaves ? HeightMap.MOTION_BLOCKING : HeightMap.MOTION_BLOCKING_NO_LEAVES) : NONE;
    }

    static boolean wild(World w, double x, int y, double z) { return WILD.contains(w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).getType()); }

    /** 地是天然的、平的、周圍沒有人造的東西。 */
    static boolean open(World w, double x, double z, int radius) {
        int y = top(w, x, z, true);
        if (y == NONE) return false;
        for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) {
            int h = top(w, x + i, z + j, true);
            if (h == NONE || Math.abs(h - y) > (Math.max(Math.abs(i), Math.abs(j)) <= 1 ? 0 : 2) || !wild(w, x + i, h, z + j)) return false;
        }
        return true;
    }

    /** 放得下一小群人的天然地面，樹底下也可以，高低差最多一格。 */
    static boolean flat(World w, double x, double z, int radius) {
        int y = top(w, x, z, false);
        if (y == NONE) return false;
        for (int i = -radius; i <= radius; i++) for (int j = -radius; j <= radius; j++) {
            int h = top(w, x + i, z + j, false);
            if (h == NONE || Math.abs(h - y) > 1 || !wild(w, x + i, h, z + j) || !w.getBlockAt((int) Math.floor(x + i), h + 2, (int) Math.floor(z + j)).isPassable()) return false;
        }
        return true;
    }

    /** 從眼睛看不看得到那一點。只用地形高度估，不做真的光線追蹤，所以很便宜。 */
    static boolean sees(Location eye, double x, double y, double z) {
        World w = eye.getWorld();
        double dx = x - eye.getX(), dy = y - eye.getY(), dz = z - eye.getZ();
        int n = (int) (Math.hypot(dx, dz) / 1.5);
        for (int i = 1; i < n; i++) {
            double k = i / (double) n, px = eye.getX() + dx * k, pz = eye.getZ() + dz * k, py = eye.getY() + dy * k;
            int t = top(w, px, pz, true);
            if (t == NONE) return false;
            // 樹冠底下是空的，看得穿；地面和牆看不穿
            if (t + 1 > py && !w.getBlockAt((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)).isPassable()) return false;
        }
        return true;
    }

    /** 站在露天的地方。 */
    static boolean outside(Location l) { return l.getBlock().getLightFromSky() >= 9 && l.getY() > l.getWorld().getSeaLevel() - 12; }

    static boolean deep(Location l) { return l.getBlock().getLightFromSky() == 0 && l.getY() < l.getWorld().getSeaLevel() - 8; }

    /** 方塊真正的頂端，柵欄、半磚、水面都對。 */
    static double surface(Block b) { return b.isLiquid() ? b.getY() + 0.88 : b.isPassable() ? b.getY() + 1 : b.getBoundingBox().getMaxY(); }

    static float yaw(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(-dx, dz)); }
}
