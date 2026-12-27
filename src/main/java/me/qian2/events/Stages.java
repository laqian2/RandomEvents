package me.qian2.events;

import me.qian2.shared.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 管理員設好的舞台，存在 stages.yml。晚上有人在附近，樂手就會走過來。 */
final class Stages {
    /** 面向觀眾的方向寫在 yaw。 */
    record Place(String world, double x, double y, double z, float yaw) {
        Location at() {
            World w = Bukkit.getWorld(world);
            return w == null ? null : new Location(w, x, y, z, yaw, 0);
        }

        String text() { return world + " " + String.format(java.util.Locale.ROOT, "%.1f %.2f %.1f %.0f", x, y, z, yaw); }
    }

    static final String KIND = "house_band";
    private static final int MOST = 16;
    private final EventsPlugin plugin;
    private final File file;
    final List<Place> all = new ArrayList<>();
    /** 哪一天已經演過了，和最快什麼時候再試。 */
    private final Map<Place, Long> done = new HashMap<>(), wait = new HashMap<>();

    Stages(EventsPlugin plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "stages.yml");
    }

    void load() {
        all.clear();
        for (String s : YamlConfiguration.loadConfiguration(file).getStringList("stages")) try {
            // 世界的名字可能有空白，從後面數
            String[] p = s.trim().split(" ");
            int n = p.length;
            all.add(new Place(String.join(" ", java.util.Arrays.copyOf(p, n - 4)), Double.parseDouble(p[n - 4]), Double.parseDouble(p[n - 3]), Double.parseDouble(p[n - 2]), Float.parseFloat(p[n - 1])));
        } catch (RuntimeException e) {
            plugin.getLogger().warning("stages.yml 看不懂，先略過｜not valid, skipped: " + s);
        }
    }

    private boolean save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("舞台的位置，用 /event stage 設  Where the stages are, set with /event stage", "世界 x y z 面向  world x y z facing"));
        y.set("stages", all.stream().map(Place::text).toList());
        try {
            y.save(file);
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning("stages.yml：" + e.getMessage());
            return false;
        }
    }

    Place nearest(Location l, double r) {
        Place best = null;
        for (Place p : all) {
            Location a = p.at();
            if (a == null || a.getWorld() != l.getWorld()) continue;
            double d = a.distance(l);
            if (d < r) {
                r = d;
                best = p;
            }
        }
        return best;
    }

    /** 這個舞台正在演的那一場。 */
    Stage on(Place p) {
        for (Show s : plugin.shows) if (s instanceof Stage t && t.place.equals(p)) return t;
        return null;
    }

    Stage near(Location l, double r) {
        for (Show s : plugin.shows) if (s instanceof Stage t && s.world == l.getWorld() && s.center.distance(l) < r) return t;
        return null;
    }

    void finished(Place p) { done.put(p, day(p)); }

    private static long day(Place p) {
        Location l = p.at();
        return l == null ? -1 : (Kind.clock(l.getWorld()) + 6000) / 24000;
    }

    /** 每 10 秒看一次。沒有舞台就什麼都不做。 */
    void check() {
        if (all.isEmpty()) return;
        Kind k = plugin.library.kinds.get(KIND);
        if (k == null) return;
        long now = System.currentTimeMillis();
        for (Place p : all) {
            Location l = p.at();
            if (l == null || !plugin.allowed(l.getWorld()) || !Ground.loaded(l.getWorld(), l.getX(), l.getZ()) || now < wait.getOrDefault(p, 0L) || on(p) != null) continue;
            long t = Kind.clock(l.getWorld()) % 24000, day = day(p);
            if (t < 12600 || t > 20500 || done.getOrDefault(p, -1L) == day) continue;
            Player who = null;
            for (Player o : l.getWorld().getPlayers()) if (EventsPlugin.shown(o) && !plugin.muted(o) && o.getLocation().distanceSquared(l) < 40 * 40) who = o;
            if (who == null || nearest(who.getLocation(), 40) != p) continue;
            Kind.Pick pick = k.pick(null, plugin.rng);
            // 今晚不來的，這一晚就不再問
            if (plugin.rng.nextInt(100) >= pick.num("chance", 100, plugin.rng)) done.put(p, day);
            else if (plugin.begin(pick, who, false) == null) wait.put(p, now + 60_000);
        }
    }

    // ==================== 指令 ====================

    void run(Player p, String[] a) {
        String what = a.length > 1 ? a[1].toLowerCase(java.util.Locale.ROOT) : "";
        switch (what) {
            case "" -> set(p);
            case "remove" -> {
                Place near = nearest(p.getLocation(), 24);
                if (near == null) {
                    Text.send(p, "stage-none");
                    return;
                }
                Stage s = on(near);
                if (s != null) s.leave();
                all.remove(near);
                save();
                Text.send(p, "stage-removed");
            }
            case "come" -> {
                Place near = nearest(p.getLocation(), 64);
                Kind k = plugin.library.kinds.get(KIND);
                if (near == null || k == null) Text.send(p, "stage-none");
                else if (on(near) != null) Text.send(p, "stage-already");
                else Text.send(p, plugin.begin(k.pick(null, plugin.rng), p, true) == null ? "stage-no-way" : "stage-coming");
            }
            default -> Text.send(p, "stage-how");
        }
    }

    private void set(Player p) {
        if (!p.isOnGround() || p.isInsideVehicle()) {
            Text.send(p, "stage-stand");
            return;
        }
        Kind k = plugin.library.kinds.get(KIND);
        if (k != null && !k.belongs(p.getWorld())) {
            Text.send(p, "only-overworld", Text.pick(k.name));
            return;
        }
        Location l = p.getLocation();
        Place here = new Place(l.getWorld().getName(), Math.round(l.getX() * 10) / 10.0, Math.round(l.getY() * 100) / 100.0, Math.round(l.getZ() * 10) / 10.0, Math.round(l.getYaw()));
        Way way = new Way(here.at());
        int room = Stage.spots(way, here.at(), Stage.WIDE).size();
        if (room == 0) {
            Text.send(p, "stage-stand");
            return;
        }
        // 站在舊的旁邊重設，就是換位置
        Place old = nearest(l, 6);
        if (old == null && all.size() >= MOST) {
            Text.send(p, "stage-full", MOST);
            return;
        }
        if (old != null) {
            Stage s = on(old);
            if (s != null) s.leave();
            all.remove(old);
        }
        all.add(here);
        if (!save()) {
            Text.send(p, "song-failed");
            return;
        }
        Text.send(p, "stage-set", Math.min(room, Stage.band(plugin, k).size()));
        if (way.far() < Stage.AWAY) Text.send(p, "stage-shut");
        Text.send(p, "stage-next");
    }
}
