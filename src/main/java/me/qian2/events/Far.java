package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;

/** 遠處傳來的聲音。寫了 units 的，走過去真的看得到是誰；沒寫的只能是看不到也合理的，像石頭裡面。 */
final class Far extends Show {

    private final java.util.ArrayList<Beat> score = new java.util.ArrayList<>();
    private final int rounds;
    private final double shy, lasts;
    private int round, start, next, ended;
    private final boolean seen;
    private boolean over, hush;

    static Far find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Location l = place(plugin, p, who);
        return l == null ? null : new Far(plugin, p, l, who.getLocation());
    }

    private static Location place(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Location me = who.getLocation();
        if (p.yes("on-trunk")) return trunk(plugin, p, who);
        boolean cave = p.kind().cave(), scene = !p.list("units").isEmpty(), wall = p.yes("in-wall");
        double under = p.num("under", 0, plugin.rng);
        for (int i = 0; i < (scene || wall ? 60 : 12); i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = p.num("distance", cave ? 14 : 34, plugin.rng);
            Location l = me.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (!Ground.loaded(l.getWorld(), l.getX(), l.getZ())) continue;
            if (cave) {
                l.add(0, plugin.rng.nextDouble(-4, 5), 0);
                // 隔著石頭傳來的，要真的在石頭裡，不然走過去什麼都沒有
                if (wall && !(l.getBlock().getType().isOccluding() && l.clone().add(0, 2, 0).getBlock().getType().isOccluding() && l.clone().add(0, -2, 0).getBlock().getType().isOccluding())) continue;
                return l;
            }
            int y = Ground.top(l.getWorld(), l.getX(), l.getZ(), !scene);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 40) continue;
            if (l.getWorld().getBlockAt(l.getBlockX(), y, l.getBlockZ()).isLiquid() && (scene || under > 0 || i < 8)) continue;
            if (scene && !Ground.flat(l.getWorld(), l.getX(), l.getZ(), (int) p.num("room", 2, plugin.rng))) continue;
            // 聲音的主人本來就該在那裡，不能在人眼前變出來
            if (scene && !who.hides(l.getX(), y + 1, l.getZ(), 1.9, p.num("view", 1.2, plugin.rng))) continue;
            l.setX(Math.floor(l.getX()) + 0.5);
            l.setZ(Math.floor(l.getZ()) + 0.5);
            l.setY(y + 1 - under);
            return l;
        }
        return null;
    }

    /** 附近一棵真的樹，樹幹上看得到的那一面。 */
    private static Location trunk(EventsPlugin plugin, Kind.Pick p, Stand who) {
        Location me = who.getLocation();
        for (int i = 0; i < 400; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = p.num("distance", 24, plugin.rng);
            int x = (int) Math.floor(me.getX() + Math.cos(a) * r), z = (int) Math.floor(me.getZ() + Math.sin(a) * r), y = Ground.top(me.getWorld(), x, z, false);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 20 || !log(me.getWorld(), x, y, z)) continue;
            // 面向人的那一側，樹葉底下露出來的樹幹
            boolean east = Math.abs(me.getX() - x) > Math.abs(me.getZ() - z);
            int dx = east ? (int) Math.signum(me.getX() - x) : 0, dz = east ? 0 : (int) Math.signum(me.getZ() - z);
            int h = y - 1;
            while (h > y - 14 && log(me.getWorld(), x, h, z) && !bare(me.getWorld(), x + dx, h, z + dz)) h--;
            if (h <= y - 14 || !log(me.getWorld(), x, h, z) || !who.hides(x + dx, h, z + dz, 0.6, p.num("view", 1, plugin.rng))) continue;
            Location l = new Location(me.getWorld(), x + 0.5 + dx * 0.22, h - 1.25, z + 0.5 + dz * 0.22);
            l.setYaw(Ground.yaw(dx, dz));
            return l;
        }
        return null;
    }

    private static boolean bare(World w, int x, int y, int z) { return w.getType(x, y, z).isAir(); }

    private static boolean log(World w, int x, int y, int z) { return w.getType(x, y, z).name().endsWith("_LOG"); }

    private Far(EventsPlugin plugin, Kind.Pick p, Location at, Location me) {
        super(plugin, p, at);
        // 有人在那裡的，就真的擺出來，面向聽到的人
        if (p.yes("on-trunk")) put(p.list("units").get(0).trim().split("\\s+")[0], at, num("scale", 1), true);
        else if (!p.list("units").isEmpty()) scene(at, Ground.yaw(me.getX() - at.getX(), me.getZ() - at.getZ()));
        seen = !puppets.isEmpty();
        rounds = song() != null ? 1 : (int) Math.max(1, Math.round(num("repeat", 1)));
        shy = num("shy", 10);
        String tune = p.text("tune", null);
        // 有人在附近時，次數到了還可以再做到第幾秒。同一種聲音很快就聽煩了，預設只有曲子會多奏一會兒
        lasts = num("lasts", 0);
        score.addAll(beats());
        start = 10;
    }

    @Override
    boolean step() {
        List<Player> l = near(120);
        double close = age % 10 == 0 ? closest(center, l) : 1e9;
        if (seen) {
            for (Model.Puppet p : puppets) if (!p.alive()) return false;
            // 被人盯著就停下來不動的，手也要停
            if (!hush) for (Model.Puppet p : puppets) p.pose(age);
            if (age % 10 == 0) {
                greet(l, 7);
                // 聲音停了，人還會多待一分鐘，讓聽到才走過來的人看得到
                if (over && (close > 34 && (close > 80 || age - ended > 1200) || age > 20 * 60 * 10) || l.isEmpty()) return false;
                // 怕生的：有人站在旁邊就停，走開再重來
                if (shy > 0 && hush != close < (hush ? shy + 3 : shy)) {
                    hush = !hush;
                    next = 0;
                    start = age + 40;
                }
            }
            if (over || hush) return true;
        } else {
            if (over || l.isEmpty()) return false;
            if (age % 10 == 0 && close < shy) return false;
        }
        // 偶爾彈錯，會停一下從頭來
        if (pick.yes("mistakes") && next > 3 && next < score.size() && age - start >= score.get(next).at() && rng.nextInt(40) == 0) {
            plugin.noise.play(ear(), score.get(next).sound().split(" ")[0], 2, 0.62);
            next = 0;
            start = age + 34;
            return true;
        }
        next = sound(score, next, age - start, s -> ear());
        if (next >= score.size()) {
            next = 0;
            start = age + (int) num("pause", 40);
            // 有人正走過來，就多做一會兒，不要等他到了才收攤
            if (++round >= rounds && !(seen && age < 20 * lasts && closest(center, l) < 60)) {
                for (String s : pick.list("finish")) plugin.noise.play(ear(), s);
                over = true;
                ended = age;
            }
        }
        return true;
    }

    /** 被打了就不出聲了，人和動物留在原地，等沒人看才走。 */
    @Override
    boolean scold(Player p) {
        if (over || !seen) return false;
        over = true;
        ended = age;
        grumble(p);
        return true;
    }

    private Location ear() { return center.clone().add(0, seen ? 1 : 0, 0); }
}
