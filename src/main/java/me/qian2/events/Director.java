package me.qian2.events;

import me.qian2.shared.Text;
import me.qian2.events.api.Happening;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 世界的行程表。每天天亮先排好今天會有什麼、幾點，時間到了就發生；沒人在外面就靜靜過去，之後只聽得到別人說。
 * 小動靜和聲音則是跟著每個人，隔一陣子一次。每 10 秒看一次，沒有人在線就什麼都不做。
 */
final class Director {
    /** 今天幾點要發生什麼。 */
    record Due(Kind kind, long at, int tries) {}

    private static final class Day {
        long number = -1, last = -1;
        int still;
        final List<Due> dues = new ArrayList<>();
        boolean wet;
        long dried = -10_000_000, gusted;
    }

    private static final class Person {
        Location at;
        long moved, small, sound, weather, seen;
        double vx, vz;
    }

    private final EventsPlugin plugin;
    private final Map<UUID, Day> days = new HashMap<>();
    private final Map<UUID, Person> people = new HashMap<>();
    private final Deque<String> recent = new ArrayDeque<>();
    private long checked;
    private boolean slow;

    Director(EventsPlugin plugin) { this.plugin = plugin; }

    void forget(UUID id) { people.remove(id); }

    void replan() { days.clear(); }

    /** 剛被關掉的，今天排好的也拿掉。 */
    void drop(Kind k) { for (Day d : days.values()) d.dues.removeIf(x -> x.kind.id.equals(k.id)); }

    private double often(String k, double or) { return Math.max(0, plugin.getConfig().getDouble(k, or)); }

    void check() {
        long now = System.currentTimeMillis(), took = now - checked;
        checked = now;
        // 200 tick 應該是 10 秒。伺服器忙就先讓開
        slow = took > 10_900 && took < 120_000;
        if (took > 13_000 && took < 120_000) plugin.fade();
        Map<World, List<Player>> by = new HashMap<>();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            Person x = people.computeIfAbsent(p.getUniqueId(), k -> {
                Person n = new Person();
                n.moved = now;
                n.small = now + 20_000;
                n.sound = now + 60_000;
                n.weather = now + 90_000;
                return n;
            });
            Location at = p.getLocation();
            if (x.at == null || x.at.getWorld() != at.getWorld() || x.at.distanceSquared(at) > 4 || Math.abs(x.at.getYaw() - at.getYaw()) > 12) x.moved = now;
            // 這十秒平均往哪裡跑。傳送不算
            double dt = (now - x.seen) / 1000.0;
            boolean jumped = x.at == null || x.at.getWorld() != at.getWorld() || dt > 20 || Show.flat(x.at, at) > 40 * Math.max(1, dt);
            x.vx = jumped ? 0 : (at.getX() - x.at.getX()) / Math.max(1, dt);
            x.vz = jumped ? 0 : (at.getZ() - x.at.getZ()) / Math.max(1, dt);
            x.seen = now;
            x.at = at;
            if (plugin.allowed(p.getWorld())) by.computeIfAbsent(p.getWorld(), w -> new ArrayList<>()).add(p);
        }
        for (Map.Entry<World, List<Player>> e : by.entrySet()) world(e.getKey(), e.getValue(), now);
    }

    /** 這種事要圍著哪一點安排：慢慢走過來的要抓遠一點。 */
    Stand stand(Player p, String type, boolean asked) {
        Person x = people.get(p.getUniqueId());
        return x == null ? Stand.of(p, 0, 0, 0, asked) : Stand.of(p, x.vx, x.vz, type.equals("walk") || type.equals("drift") || type.equals("still") ? 8 : 6, asked);
    }

    /** 沒在掛機。 */
    private boolean awake(Player p, long now) {
        Person x = people.get(p.getUniqueId());
        return x != null && EventsPlugin.shown(p) && !p.isSleeping() && now - x.moved < plugin.advanced().getLong("idle-minutes", 3) * 60_000;
    }

    private void world(World w, List<Player> all, long now) {
        Day d = days.computeIfAbsent(w.getUID(), k -> new Day());
        long t = Kind.clock(w);
        List<Player> out = new ArrayList<>(), in = new ArrayList<>();
        for (Player p : all) if (awake(p, now)) {
            if (Ground.outside(p.getLocation())) out.add(p);
            else if (homely(p.getLocation())) in.add(p);
        }
        // 天氣的因果：快下雨先起風，雨停了才有後續
        boolean wet = sky(w).contains("rain");
        if (d.wet && !wet) {
            d.dried = now;
            for (Player p : apart(out, 90)) plugin.later(100 + plugin.rng.nextInt(200), () -> weather(p, "after-rain", 2));
            for (Player p : apart(in, 90)) plugin.later(100 + plugin.rng.nextInt(200), () -> weather(p, "after-rain", 1));
        } else if (!wet && now - d.gusted > 600_000 && sky(w).contains("before-rain")) {
            d.gusted = now;
            for (Player p : apart(out, 90)) weather(p, "before-rain", 1);
        }
        d.wet = wet;
        // 時間停住的世界沒有「天」，改用機率
        d.still = t == d.last ? d.still + 1 : 0;
        long day = t / 24000;
        if (d.still >= 3) {
            for (String s : List.of("big", "road")) if (plugin.rng.nextDouble() < often(s + "-per-day", 1) / 120) begin(s, out);
        } else {
            if (day != d.number) {
                long before = d.number;
                for (Due x : d.dues) missed(w, x, all, x.at);
                plan(w, d, day, t % 24000, before < 0);
            }
            for (Due x : new ArrayList<>(d.dues)) {
                if (x.at > t) continue;
                d.dues.remove(x);
                if (t - x.at > 2400) missed(w, x, all, x.at);
                else if (!run(x.kind, out) && !(x.kind.today() && (x.tries < 4 || x.kind.sure(w) && x.tries < 30 && x.kind.at(Kind.time(w))) && d.dues.add(new Due(x.kind, t + 300, x.tries + 1)))) missed(w, x, all, x.at);
            }
        }
        d.last = t;
        for (Memory.Later l : new ArrayList<>(plugin.memory.later)) {
            if (!l.world().equals(w.getName()) || l.day() > day || out.isEmpty() || plugin.rng.nextInt(12) != 0) continue;
            String[] k = l.what().split("\\.");
            Kind kind = plugin.library.kinds.get(k[0]);
            if (kind == null || plugin.off(kind) || day - l.day() > 4) plugin.memory.remove(l);
            else for (Player p : shuffled(out)) if (kind.at(Kind.time(w)) && kind.fits(p.getLocation(), sky(w)) && plugin.begin(kind.pick(k.length > 1 ? k[1] : null, plugin.rng), p, false) != null) {
                plugin.memory.remove(l);
                break;
            }
        }
        for (Player p : all) {
            Person x = people.get(p.getUniqueId());
            if (!awake(p, now)) continue;
            if (now >= x.small) little(p, "small", all, now);
            else if (now >= x.sound) little(p, "sound", all, now);
            else if (now >= x.weather) little(p, "weather", all, now);
        }
    }

    private boolean soon(World w) { return !w.hasStorm() && w.getClearWeatherDuration() <= 0 && w.getWeatherDuration() > 0 && w.getWeatherDuration() < 1500; }

    Set<String> sky(World w) {
        // 地獄和終界沒有天氣
        if (w.getEnvironment() != World.Environment.NORMAL && w.getEnvironment() != World.Environment.CUSTOM) return Set.of("clear");
        Set<String> s = new HashSet<>();
        if (w.hasStorm()) s.add(w.isThundering() ? "thunder" : "rain");
        if (w.hasStorm()) s.add("rain");
        else {
            s.add("clear");
            Day d = days.get(w.getUID());
            if (d != null && System.currentTimeMillis() - d.dried < 240_000) s.add("after-rain");
            if (soon(w)) s.add("before-rain");
        }
        return s;
    }

    private void plan(World w, Day d, long day, long from, boolean first) {
        d.number = day;
        d.dues.clear();
        for (String s : List.of("big", "road")) {
            double n = often(s + "-per-day", 1);
            int count = (int) n + (plugin.rng.nextDouble() < n % 1 ? 1 : 0);
            if (n > 0) feast(w, d, s, day, from);
            // 剛開機的那天先排一個，不用等到隔天
            for (int i = 0; i < Math.min(20, count); i++) for (int t = 0; t < 30; t++) {
                long at = plugin.rng.nextInt(24000);
                if (at < from + 200) continue;
                Kind k = choose(w, s, null, Kind.time(at), Set.of("clear"));
                if (k == null || d.dues.stream().anyMatch(x -> x.kind == k)) continue;
                d.dues.add(new Due(k, day * 24000 + at, 0));
                break;
            }
        }
        d.dues.sort(Comparator.comparingLong(Due::at));
    }

    /** 節日當天和滿月的事不抽籤，每晚一定排一次。 */
    private void feast(World w, Day d, String size, long day, long from) {
        List<Kind> l = new ArrayList<>();
        for (Kind k : plugin.library.kinds.values()) if (k.size.equals(size) && k.festive() && plugin.weight(k) > 0 && k.belongs(w)) l.add(k);
        if (!l.isEmpty()) sure(d, l.get(plugin.rng.nextInt(l.size())), day, from);
        l.clear();
        for (Kind k : plugin.library.kinds.values()) if (k.size.equals(size) && k.needs("full-moon") && k.today() && k.moon(w) && plugin.weight(k) > 0 && k.belongs(w)) l.add(k);
        if (!l.isEmpty()) sure(d, l.get(plugin.rng.nextInt(l.size())), day, from);
    }

    private void sure(Day d, Kind k, long day, long from) {
        // 先試剛入夜的時候，太晚的話大家都睡了
        for (int t = 0; t < 200; t++) {
            long at = t < 100 ? 12800 + plugin.rng.nextInt(2500) : plugin.rng.nextInt(24000);
            if (at < from + 200 || !k.at(Kind.time(at))) continue;
            d.dues.add(new Due(k, day * 24000 + at, 0));
            return;
        }
    }

    /** 今天的行程，給管理員看。 */
    List<Due> today(World w) {
        Day d = days.get(w.getUID());
        return d == null ? List.of() : d.dues;
    }

    private List<Player> shuffled(List<Player> l) {
        List<Player> x = new ArrayList<>(l);
        java.util.Collections.shuffle(x, plugin.rng);
        return x;
    }

    /** 每一群人只挑一個當代表。 */
    private List<Player> apart(List<Player> l, double far) {
        List<Player> x = new ArrayList<>();
        for (Player p : shuffled(l)) if (x.stream().noneMatch(o -> Show.flat(o.getLocation(), p.getLocation()) < far)) x.add(p);
        return x;
    }

    /** 照行程發生。那裡不適合就換一個差不多的。 */
    private boolean run(Kind k, List<Player> out) {
        if (slow) return false;
        for (Player p : shuffled(out)) {
            if (k.fits(p.getLocation(), sky(p.getWorld())) && k.at(Kind.time(p.getWorld())) && plugin.begin(k.pick(null, plugin.rng), p, false) != null) return true;
            // 節日和滿月的不拿別的來代替，等一下再試
            if (k.sure(p.getWorld())) continue;
            for (int i = 0; i < 3; i++) {
                Kind other = choose(p.getWorld(), k.size, p, Kind.time(p.getWorld()), sky(p.getWorld()));
                if (other != null && plugin.begin(other.pick(null, plugin.rng), p, false) != null) return true;
            }
        }
        return false;
    }

    private void begin(String size, List<Player> out) {
        for (Player p : shuffled(out)) for (int i = 0; i < 3; i++) {
            Kind k = choose(p.getWorld(), size, p, Kind.time(p.getWorld()), sky(p.getWorld()));
            if (k != null && plugin.begin(k.pick(null, plugin.rng), p, false) != null) return;
        }
    }

    private void weather(Player p, String which, int most) {
        if (!p.isOnline() || slow || !plugin.allowed(p.getWorld())) return;
        List<Kind> l = new ArrayList<>();
        boolean open = Ground.outside(p.getLocation());
        for (Kind k : plugin.library.kinds.values()) if (k.needs(which) && (k.indoors || open) && k.fits(p.getLocation(), Set.of("clear", which)) && k.at(Kind.time(p.getWorld())) && plugin.weight(k) > 0) l.add(k);
        java.util.Collections.shuffle(l, plugin.rng);
        for (Kind k : l) if (most > 0 && plugin.begin(k.pick(null, plugin.rng), p, false) != null) most--;
    }

    private void little(Player p, String size, List<Player> all, long now) {
        double minutes = Math.max(0.2, often(size + "-minutes", size.equals("weather") ? 8 : 3));
        long wait = (long) (minutes * 60_000 * plugin.rng.nextDouble(0.5, 1.5));
        Location me = p.getLocation();
        Set<String> sky = sky(p.getWorld());
        // 地底的基地不是山洞，不會有別人在旁邊挖礦
        boolean cave = plugin.library.caves() && Ground.deep(me) && !Ground.settled(me, plugin.advanced().getInt("built-count", 45)), ok = false;
        // 在屋裡，天色暗了或雨剛停，聽得到外面
        boolean in = size.equals("sound") && homely(me) && (sky.contains("after-rain") || !Kind.time(p.getWorld()).equals("day"));
        if (!slow && (cave || in || Ground.outside(me))) for (int i = 0; i < 4 && !ok; i++) {
            Kind k = choose(p.getWorld(), size, p, Kind.time(p.getWorld()), sky);
            ok = k != null && plugin.begin(k.pick(null, plugin.rng), p, false) != null;
        }
        if (!ok) wait = Math.min(wait, 40_000);
        for (Player o : all) if (Show.flat(o.getLocation(), me) < 60) {
            Person x = people.get(o.getUniqueId());
            if (x == null) continue;
            if (size.equals("weather")) x.weather = now + wait;
            else if (size.equals("small")) x.small = now + wait;
            else x.sound = now + wait;
        }
    }

    private boolean homely(Location l) { return plugin.getConfig().getBoolean("indoors-sounds", true) && Ground.indoors(l); }

    /** 先決定離不離譜，再照權重抽。最近出現過的先跳過。 */
    private Kind choose(World w, String size, Player p, String time, Set<String> sky) {
        boolean cave = p != null && Ground.deep(p.getLocation()), in = p != null && !cave && Ground.indoors(p.getLocation());
        for (int round = 0; round < 2; round++) {
            boolean absurd = round == 0 && plugin.rng.nextDouble() * 100 < often("absurd", 5);
            List<Kind> l = new ArrayList<>();
            double sum = 0;
            for (Kind k : plugin.library.kinds.values()) {
                if ((in ? !k.indoors || time.equals("day") && !k.needs("after-rain") : !k.size.equals(size)) || k.absurd != absurd || plugin.weight(k) <= 0 || heard(k) || k.cave() != cave || !k.belongs(w) || !k.today() || !k.moon(w) || !k.at(time) || recent.contains(k.id) || p != null && !k.fits(p.getLocation(), sky)) continue;
                l.add(k);
                sum += plugin.weight(k);
            }
            double at = plugin.rng.nextDouble() * sum;
            for (Kind k : l) if ((at -= plugin.weight(k)) < 0) return k;
            if (!absurd && round == 0) break;
        }
        // 種類不多的地方，全都出現過就重來
        if (p != null && !recent.isEmpty()) recent.removeLast();
        return null;
    }

    /** 同一種聲音隔很久才會再來。 */
    private boolean heard(Kind k) {
        Long t = k.size.equals("sound") ? sounded.get(k.id) : null;
        return t != null && System.currentTimeMillis() - t < plugin.advanced().getLong("sound.again-minutes", 30) * 60_000;
    }

    private final Map<String, Long> sounded = new HashMap<>();

    void did(Kind k) {
        if (k.size.equals("sound")) sounded.put(k.id, System.currentTimeMillis());
        recent.remove(k.id);
        recent.addFirst(k.id);
        while (recent.size() > 9) recent.removeLast();
    }

    /** 沒人看到的事也算發生過，之後會有人說起。 */
    private void missed(World w, Due x, List<Player> all, long at) {
        if (all.isEmpty() || !x.kind.today() || x.kind.local()) return;
        Location l = all.get(plugin.rng.nextInt(all.size())).getLocation();
        double a = plugin.rng.nextDouble(Math.PI * 2);
        Kind.Pick p = x.kind.pick(null, plugin.rng);
        plugin.memory.add(new Happening(x.kind.id, p.variant, Text.pick(x.kind.name), l.clone().add(Math.cos(a) * 300, 0, Math.sin(a) * 300), at, List.of()));
        plugin.follow(p, w);
    }
}
