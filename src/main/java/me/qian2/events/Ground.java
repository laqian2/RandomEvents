package me.qian2.events;

import me.qian2.shared.Sky;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 只看已經載入的區塊，從不為了找地方去載入。 */
final class Ground {
    static final int NONE = Integer.MIN_VALUE;
    private static final Set<Material> WILD = EnumSet.noneOf(Material.class), BUILT = EnumSet.noneOf(Material.class), STREET = EnumSet.noneOf(Material.class), MACHINE = EnumSet.noneOf(Material.class);

    private Ground() {}

    /** 城鎮的街道，清單空的就是不走。旁邊有 machines 的不算街道。 */
    static void town(List<String> streets, List<String> machines) {
        fill(STREET, streets);
        fill(MACHINE, machines);
    }

    static void load(List<String> wild, List<String> built) {
        fill(WILD, wild);
        fill(BUILT, built);
    }

    private static void fill(Set<Material> to, List<String> patterns) {
        to.clear();
        for (Material m : Material.values()) if (!m.isLegacy() && m.isBlock() && Kind.any(patterns, m.name().toLowerCase(Locale.ROOT))) to.add(m);
    }

    /** 地獄的頂端是一整片屋頂，不能用「最高的方塊」，要從這個高度附近往下找地面。開場和每一步之前由外面設好。 */
    private static int level = 64, up = 8, down = 26;

    static void level(double y) { level(y, 8, 26); }

    static void level(double y, int above, int below) {
        level = (int) Math.floor(y);
        up = above;
        down = below;
    }

    /** 人站在空島上：島外的地面在很下面，走過去也看不到，不能算。開場前設好，開完就收回。 */
    private static boolean isle;

    static void isle(Location me) { isle = me != null && Sky.afloat(me.getWorld(), me.getBlockX(), me.getBlockY() - 1, me.getBlockZ()) >= 24; }

    static boolean nether(World w) { return w.getEnvironment() == World.Environment.NETHER; }

    /** 上面有三格空間的地面，岩漿也算。 */
    private static int floor(World w, int x, int z) {
        int free = 0;
        for (int y = Math.min(level + up, w.getMinHeight() + w.getLogicalHeight() - 1), end = Math.max(level - down, w.getMinHeight()); y >= end; y--) {
            Material m = w.getType(x, y, z);
            if (!m.isSolid() && m != Material.LAVA && m != Material.WATER) free++;
            else if (free >= 3) return y;
            else free = 0;
        }
        return NONE;
    }

    static boolean loaded(World w, double x, double z) { return w.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); }

    /** 這件事所在那一層的地面。頭上有空島時是島底下的地，人在島上就是島面。leaves 是樹葉也算。沒載入就是 NONE。 */
    static int top(World w, double x, double z, boolean leaves) { return top(w, x, z, level, leaves); }

    private static int top(World w, double x, double z, double near, boolean leaves) {
        if (nether(w)) return loaded(w, x, z) ? floor(w, (int) Math.floor(x), (int) Math.floor(z)) : NONE;
        if (!loaded(w, x, z)) return NONE;
        int y = Sky.top(w, (int) Math.floor(x), (int) Math.floor(z), near, leaves);
        return isle && y < near - 24 ? NONE : y;
    }

    /** 真的最高的方塊，空島也算。在天上飛的要避開。 */
    static int peak(World w, double x, double z) {
        if (nether(w)) return top(w, x, z, true);
        return loaded(w, x, z) ? w.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z), HeightMap.MOTION_BLOCKING) : NONE;
    }

    static boolean wild(World w, double x, int y, double z) { return WILD.contains(w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).getType()); }

    /** 可以走的街道：底下是實心的（不是屋頂和橋），旁邊沒有紅石和機器。 */
    static boolean street(World w, double x, int y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (STREET.isEmpty() || !STREET.contains(w.getType(bx, y, bz)) || w.getType(bx, y - 1, bz).isAir() || w.getType(bx, y - 2, bz).isAir()) return false;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            if (!loaded(w, bx + i, bz + j)) return false;
            for (int k = 0; k <= 2; k += 2) if (MACHINE.contains(w.getType(bx + i, y + k, bz + j))) return false;
        }
        return true;
    }

    /** 腳邊一圈沒有紅石和機器。 */
    static boolean quiet(World w, double x, int y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!loaded(w, bx + i, bz + j) || MACHINE.contains(w.getType(bx + i, y, bz + j))) return false;
        return true;
    }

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
            if (h == NONE || Math.abs(h - y) > 1 || !wild(w, x + i, h, z + j) && !(street(w, x + i, h, z + j) && surface(w.getBlockAt((int) Math.floor(x + i), h, (int) Math.floor(z + j))) > h + 0.99) || !w.getBlockAt((int) Math.floor(x + i), h + 2, (int) Math.floor(z + j)).isPassable()) return false;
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
            if (nether(w)) {
                if (!loaded(w, px, pz) || w.getType((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)).isOccluding()) return false;
                continue;
            }
            int t = top(w, px, pz, py, true);
            if (t == NONE) return false;
            // 樹冠底下是空的，看得穿；地面和牆看不穿
            if (t + 1 > py && !w.getBlockAt((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz)).isPassable()) return false;
        }
        return true;
    }

    /**
     * 東西現在出現在這裡，會不會有人看到它憑空冒出來。每個人都算：離得比 reach 遠（遊戲根本不會畫出來）、
     * 不在視線方向、或被地形擋住，才算看不到。tall 是大概多高。
     */
    static boolean hidden(World w, double x, double y, double z, double tall, double reach) {
        for (Player p : w.getPlayers()) {
            if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
            Location eye = p.getEyeLocation();
            double dx = x - eye.getX(), dy = y + tall / 2 - eye.getY(), dz = z - eye.getZ(), d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > reach) continue;
            if (d < 4) return false;
            org.bukkit.util.Vector look = eye.getDirection();
            if ((look.getX() * dx + look.getY() * dy + look.getZ() * dz) / d < 0.3) continue;
            if (sees(eye, x, y + tall, z) || sees(eye, x, y + 0.5, z)) return false;
        }
        return true;
    }

    /** 站在露天的地方。 */
    static boolean outside(Location l) {
        return switch (l.getWorld().getEnvironment()) {
            case NETHER -> roomy(l);
            case THE_END -> peak(l.getWorld(), l.getX(), l.getZ()) <= l.getY() + 2;
            default -> bright(l);
        };
    }

    /** 地獄沒有天空，頭上和四周夠空曠就算在外面。走道和房子裡不算。 */
    private static boolean roomy(Location l) {
        World w = l.getWorld();
        int x = l.getBlockX(), y = l.getBlockY() + 1, z = l.getBlockZ(), wide = 0;
        for (int i = 1; i <= 6; i++) if (w.getType(x, y + i, z).isSolid()) return false;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            boolean free = true;
            for (int i = 2; i <= 8 && free; i += 2) free = loaded(w, x + d[0] * i, z + d[1] * i) && !w.getType(x + d[0] * i, y + 1, z + d[1] * i).isSolid();
            if (free) wide++;
        }
        return wide >= 2;
    }

    private static boolean normal(Location l) { return l.getWorld().getEnvironment() != World.Environment.NETHER && l.getWorld().getEnvironment() != World.Environment.THE_END; }

    private static boolean bright(Location l) { return l.getBlock().getLightFromSky() >= 9 && l.getY() > l.getWorld().getSeaLevel() - 12; }

    static boolean deep(Location l) { return normal(l) && l.getBlock().getLightFromSky() == 0 && l.getY() < l.getWorld().getSeaLevel() - 8; }

    /** 在屋裡：照不太到天光，但離地面不遠。 */
    static boolean indoors(Location l) {
        if (!normal(l) || outside(l) || l.getY() <= l.getWorld().getSeaLevel() - 12) return false;
        int y = peak(l.getWorld(), l.getX(), l.getZ());
        return y != NONE && y - l.getY() <= 24;
    }

    /** 周圍有不少人造的方塊，是有人住的地方，不是山洞。數到夠了就停。 */
    static boolean settled(Location l, int enough) {
        if (enough <= 0) return false;
        World w = l.getWorld();
        int n = 0, x = l.getBlockX(), y = l.getBlockY(), z = l.getBlockZ();
        for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++) {
            if (!loaded(w, x + i, z + j)) continue;
            for (int k = -2; k <= 4; k++) if (BUILT.contains(w.getType(x + i, y + k, z + j)) && ++n >= enough) return true;
        }
        return false;
    }

    /** 這裡算不算城鎮：四周有不少人蓋的東西。 */
    static boolean town(Location l) { return settled(l, 12); }

    /** 水面多高，流動的水比較低。 */
    private static double water(Block b) {
        int n = b.getBlockData() instanceof org.bukkit.block.data.Levelled l ? l.getLevel() : 0;
        return n >= 8 ? 1 : (8 - n) / 9.0;
    }

    /** 方塊真正的頂端，柵欄、半磚、水面都對。 */
    static double surface(Block b) { return b.isLiquid() ? b.getY() + water(b) : b.isPassable() ? b.getY() + 1 : b.getBoundingBox().getMaxY(); }

    static float yaw(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(-dx, dz)); }
}
