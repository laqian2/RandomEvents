package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * 事情要圍著哪一點安排。站著的人就是他自己；在跑、在騎、在飛的人，是他幾秒後會到的地方，
 * 不然路人還沒走近，他就已經跑遠了。
 */
record Stand(Player player, Location at, Location eye, double speed, float face, boolean asked) {
    /** asked 是管理員叫來看的，可以直接出現在眼前。ahead 是要抓幾秒後。vx、vz 是一秒移動幾格。 */
    static Stand of(Player p, double vx, double vz, double ahead, boolean asked) {
        Location me = p.getLocation();
        // 只留方向，不要抬頭低頭的角度，不然照著擺的東西會整個歪掉
        me.setPitch(0);
        double v = Math.hypot(vx, vz);
        if (v < 1.5) return new Stand(p, me, p.getEyeLocation(), 0, me.getYaw(), asked);
        World w = me.getWorld();
        Ground.level(me.getY());
        // 不超過看得清楚的距離，也不跑到沒載入的地方
        for (double d = Math.min(80, v * ahead); d >= 0; d -= 16) {
            double x = me.getX() + vx / v * d, z = me.getZ() + vz / v * d;
            int y = Ground.top(w, x, z, false);
            if (y == Ground.NONE || !Ground.loaded(w, x + vx / v * 32, z + vz / v * 32)) continue;
            // 在洞裡跑就不能抓地面
            if (Ground.deep(me)) y = me.getBlockY() - 1;
            Location l = new Location(w, x, y + 1, z);
            l.setYaw(Ground.yaw(vx, vz));
            return new Stand(p, l, l.clone().add(0, 1.6, 0), v, l.getYaw(), asked);
        }
        return new Stand(p, me, p.getEyeLocation(), 0, me.getYaw(), asked);
    }

    /** 可以在這裡出現嗎：不會被人看到憑空冒出來。 */
    boolean hides(double x, double y, double z, double tall, double view) { return asked || Ground.hidden(at.getWorld(), x, y, z, tall, view * 64 + 2); }

    boolean moving() { return speed > 0; }

    Location getLocation() { return at.clone(); }

    Location getEyeLocation() { return eye.clone(); }

    World getWorld() { return at.getWorld(); }
}
