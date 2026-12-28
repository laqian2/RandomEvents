package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 在地上趕路的人和東西。路線先走一遍看通不通，再照著走；沒有碰撞，不會踩到任何機關。 */
final class Walk extends Show {
    private static final class One {
        Model.Puppet it;
        final String walks;
        /** 會什麼樂器，不是演奏的人是 null。 */
        final Library.Player who;
        /** 上次冒音符是什麼時候。 */
        int noted = -100;
        final double scale;
        final double back, side;
        One(Model.Puppet it, double back, double side, String walks, double scale, Library.Player who) {
            this.it = it;
            this.back = back;
            this.side = side;
            this.walks = walks;
            this.who = who;
            this.scale = scale;
        }
    }

    private static final int BEAT = 10;
    private static final double[] TURNS = {0, 14, -14, 32, -32, 58, -58};

    private final List<Location> path;
    private final List<One> all = new ArrayList<>();
    private final double speed;
    private final Hums hums;
    private final List<Noise.Puff> trail = new ArrayList<>();
    private final Melody melody = new Melody();
    private double gone;
    private int more;
    private final List<Library.Player> cast;

    static Walk find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        List<Library.Player> cast = cast(plugin, p);
        if (!p.list("stops").isEmpty()) {
            int[] stop = new int[1];
            // 人多的隊伍要走得夠遠才坐得開；附近沒有那麼長的路，就站近一點
            double line = (Math.max(1, cast.size()) - 1) * p.num("gap", 1.8, plugin.rng);
            List<Location> l = visit(plugin, p, who, stop, (int) Math.ceil(line));
            if (l == null && line > 8) l = visit(plugin, p, who, stop, 0);
            if (l == null) return null;
            Walk w = new Walk(plugin, p, l, who.getLocation(), false, cast, line <= stop[0] ? 1 : stop[0] / line);
            w.stop = stop[0];
            return w;
        }
        // 隊伍很長的要先在看不到的地方排好，不然會全部疊在起點
        double line = 0;
        for (String s : units(p, cast)) {
            String[] w = s.trim().split("\\s+");
            line += w.length > 1 ? Kind.range(w[1].substring(w[1].indexOf('~') + 1), plugin.rng) : 1;
        }
        line = (line - 1) * p.num("gap", 1.8, plugin.rng);
        List<Location> l = route(plugin, p, who, false, line > 9 ? (int) Math.ceil(line) : 0);
        return l == null ? null : new Walk(plugin, p, l, who.getLocation(), line > 9, cast, 1);
    }

    /** 照曲子用到的樂器湊人，有幾種就幾個人。有時全部湊齊，有時只來幾個，拿主旋律的一定會來。不用湊的是空的。 */
    private static List<Library.Player> cast(EventsPlugin plugin, Kind.Pick p) {
        Song song = p.kind().song(p.variant);
        if (song == null || !p.yes("players")) return List.of();
        List<Library.Player> l = new ArrayList<>();
        Library.Player first = null;
        boolean stops = !p.list("stops").isEmpty();
        List<Library.Player> all = plugin.library.players.values().stream().filter(x -> !(stops ? x.sits() : x.marches()).equals("none")).toList();
        // 一個人就奏得完的，例如鋼琴獨奏，多半只來一個，會的人輪流。有鼓的是樂團，各找各的
        List<String> tune = song.needs.stream().filter(i -> !Song.DRUMS.contains(i)).toList();
        List<Library.Player> solo = tune.isEmpty() || tune.size() < song.needs.size() || plugin.rng.nextInt(3) == 0 ? List.of() : all.stream().filter(x -> x.plays().containsAll(tune)).toList();
        if (!solo.isEmpty()) l.add(solo.get(plugin.rng.nextInt(solo.size())));
        for (String i : song.needs) {
            Library.Player x = tune.contains(i) && !solo.isEmpty() ? l.get(0) : best(all, i, l, plugin.rng);
            if (x == null) continue;
            if (!l.contains(x)) l.add(x);
            if (i.equals(song.lead)) first = x;
        }
        if (l.isEmpty()) return l;
        Library.Player lead = first == null ? l.get(0) : first;
        l.remove(lead);
        if (song.players.equals("alone")) l.clear();
        else if (song.players.equals("mixed") && !p.full && plugin.rng.nextDouble() >= p.num("full", 0.5, plugin.rng)) l.removeIf(x -> plugin.rng.nextBoolean() && !(song.box && song.part.entrySet().stream().filter(e -> x.plays().contains(e.getKey())).mapToDouble(Map.Entry::getValue).sum() >= 0.1));
        l.add(0, lead);
        return l;
    }

    /** 這個樂器找誰：專門的優先，再來是已經要來的人，都沒有就從會的人裡抽一個。 */
    private static Library.Player best(List<Library.Player> all, String i, List<Library.Player> coming, java.util.Random rng) {
        List<Library.Player> can = all.stream().filter(x -> x.plays().contains(i)).toList();
        for (Library.Player x : can) if (x.plays().size() <= 2) return x;
        for (Library.Player x : can) if (coming.contains(x)) return x;
        if (can.isEmpty()) return null;
        // 鼓只認第一個，其他的是迎親和地獄的
        return Song.DRUMS.contains(i) ? can.get(0) : can.get(rng.nextInt(can.size()));
    }

    /** 有人沒來時，那一部由在場能彈和弦的人補上。只有吹的和打的就不補，一支笛子吹不出兩個音。 */
    private String cover() {
        for (String i : List.of("harp", "guitar", "pling", "iron_xylophone", "chime")) if (plays(i) != null) return i;
        return "";
    }

    /** 在場的人裡，這個聲音歸誰。會的樂器少的是專門的，讓他來。 */
    private One plays(String i) {
        One best = null;
        for (One o : all) if (o.who != null && o.who.plays().contains(i) && (best == null || o.who.plays().size() < best.who.plays().size())) best = o;
        return best;
    }

    private static List<String> units(Kind.Pick p, List<Library.Player> cast) {
        boolean stops = !p.list("stops").isEmpty();
        if (cast.isEmpty()) return p.list("units");
        // 帶隊的走最前面，跟著的走最後面，他們不奏樂。會坐下來的不帶，沒有坐著的樣子
        List<String> l = new ArrayList<>(stops ? List.of() : p.list("front"));
        for (Library.Player x : cast) l.add((stops ? x.walks() : x.marches()) + " 1");
        if (!stops) l.addAll(p.list("back"));
        return l;
    }

    /** 在場的人沒辦法演奏這首的大半時，主奏的人改用自己的樂器來奏，不然會整首沒聲音。空的是不用換。 */
    private String lead;
    private Song.Swap swap;
    private Song swapped;

    @Override
    String voice(String sound) {
        Song song = song();
        if (song == null) return sound;
        if (lead == null) {
            lead = "";
            List<Library.Player> here = all.stream().map(o -> o.who).filter(java.util.Objects::nonNull).toList();
            // 鼓不算，不然鼓多的歌會只剩鼓聲
            List<String> tune = song.beats.stream().map(b -> Song.instrument(b.sound())).filter(i -> !Song.DRUMS.contains(i)).toList();
            long can = tune.stream().filter(i -> here.stream().anyMatch(x -> x.plays().contains(i))).count();
            if (cast.isEmpty() && !here.isEmpty() && can < tune.size() * 0.4) lead = here.stream().map(x -> x.plays().get(0)).filter(i -> !Song.DRUMS.contains(i)).findFirst().orElse("");
        }
        if (swap == null || swapped != song) {
            swapped = song;
            swap = new Song.Swap(song.beats, i -> {
                One by = cast.isEmpty() ? null : plays(i);
                String as = by != null ? by.who.sounds().getOrDefault(i, "") : lead.isEmpty() && !cast.isEmpty() ? cover() : lead;
                return as.isEmpty() ? i : as;
            });
        }
        return sound.contains("note_block.") ? swap.apply(sound) : sound;
    }

    /** 奏的人頭上冒一個音符，顏色照音高，跟音符盒一樣。快的曲子不用每個音都冒。 */
    @Override
    void played(String sound) {
        if (!sound.contains("note_block.") || !plugin.advanced().getBoolean("music-notes", true)) return;
        String i = Song.instrument(sound);
        One o = plays(i);
        if (o == null || age - o.noted < 6) return;
        o.noted = age;
        double note = Song.DRUMS.contains(i) ? rng.nextInt(25) : 12 + 12 * Math.log(Double.parseDouble(sound.substring(sound.lastIndexOf(' ') + 1))) / Math.log(2);
        Location at = o.it.at.clone().add(rng.nextDouble(-0.25, 0.25), o.it.tall() + 0.35, rng.nextDouble(-0.25, 0.25));
        for (Player p : near(48)) p.spawnParticle(org.bukkit.Particle.NOTE, at, 0, Math.max(0, Math.min(24, note)) / 24, 0, 0, 1, null, true);
    }

    /** 這個聲音從誰身上發出來。 */
    private Location from(String sound) {
        String i = sound.contains("note_block.") ? Song.instrument(sound) : "";
        One by = plays(i);
        if (by != null) return by.it.at.clone().add(0, 1, 0);
        boolean known = all.stream().anyMatch(o -> o.who != null);
        // 只有一個人，就只有他手上那種樂器的聲音
        return known && !i.isEmpty() ? null : ear();
    }

    /** 走過來停一下再走的：先挑停的地方，再從那裡往兩邊找路，一邊是來的，一邊是走的。 */
    private static List<Location> visit(EventsPlugin plugin, Kind.Pick p, Stand who, int[] stop, int line) {
        World w = who.getWorld();
        Location me = who.getLocation(), eye = who.getEyeLocation();
        double view = p.num("view", 1.2, plugin.rng);
        // 地獄的平地小，路可以短一點
        int least = Ground.nether(w) ? 8 : 14, tries = Ground.nether(w) ? 300 : 110;
        for (int i = 0; i < tries; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = p.num("stop-at", 26, plugin.rng), x = me.getX() + Math.cos(a) * r, z = me.getZ() + Math.sin(a) * r;
            Ground.level(me.getY());
            int y = Ground.top(w, x, z, false);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 24 || !Ground.flat(w, x, z, 1)) continue;
            // 先挑看得到的，真的沒有才放在轉角後面
            if (i < tries * 2 / 3 && !Ground.sees(eye, x, y + 1.3, z)) continue;
            double h = plugin.rng.nextDouble(Math.PI * 2);
            List<Location> in = go(w, x, z, h, 72, me, 5, false);
            int j = Math.max(least, line);
            while (j < in.size() && !who.hides(in.get(j).getX(), in.get(j).getY(), in.get(j).getZ(), 2.2, view)) j++;
            if (j >= in.size()) continue;
            Ground.level(y);
            List<Location> out = go(w, x, z, h + Math.PI + plugin.rng.nextDouble(-1, 1), 60, me, 5, false);
            if (out.size() < least) continue;
            List<Location> all = new ArrayList<>(in.subList(1, j + 1));
            java.util.Collections.reverse(all);
            for (Location q : all) q.setYaw(q.getYaw() + 180);
            stop[0] = all.size();
            all.addAll(out);
            Ground.level(me.getY());
            return all;
        }
        Ground.level(me.getY());
        return null;
    }

    /** 找一條從旁邊經過的路。water 是水面，line 是隊伍多長，這一段都要在沒人看到的地方。 */
    static List<Location> route(EventsPlugin plugin, Kind.Pick p, Stand who, boolean water, int line) {
        World w = who.getWorld();
        Location me = who.getLocation();
        double from = p.num("from", 32, plugin.rng), keep = p.num("keep", 7, plugin.rng), look = Math.toRadians(who.face() + 90);
        // 還沒跑到的地方，近一點開始也不會被看到冒出來
        if (who.moving()) from = Math.min(from, 20);
        List<Location> best = null;
        double most = 0;
        Location eye = who.getEyeLocation();
        boolean climb = p.yes("climb");
        double tall = Math.max(2.2, p.num("tall", 2.2, plugin.rng));
        for (int i = 0; i < (climb ? 90 : 48) && most < 0.85; i++) {
            // 從哪一邊來都可以，但不要在眼前冒出來
            double a = look + plugin.rng.nextDouble(-Math.PI, Math.PI), r = from + plugin.rng.nextDouble(10) + (i % 3 == 2 ? plugin.rng.nextDouble(36) : 0);
            double x = me.getX() + Math.cos(a) * r, z = me.getZ() + Math.sin(a) * r;
            // 朝著從旁邊擦過去的方向走
            double h = a + (plugin.rng.nextBoolean() ? 1 : -1) * (Math.PI - Math.asin(Math.min(0.9, p.num("pass", keep + 3 + plugin.rng.nextDouble(9), plugin.rng) / r)));
            int y = Ground.top(w, x, z, false);
            if (y == Ground.NONE || !who.hides(x, y + 1, z, water ? 0.6 : tall, p.num("view", 1.2, plugin.rng))) continue;
            Ground.level(me.getY());
            List<Location> l = go(w, x, z, h, 96 + line, me, keep, water);
            Ground.level(me.getY());
            // 很高的不要從樹葉、屋簷和招牌裡面穿過去
            if (tall > 3) for (int j = 0; j < l.size(); j++) if (!headroom(l.get(j), (int) Math.ceil(tall))) {
                l = l.subList(0, j);
                break;
            }
            if (l.size() < (Ground.nether(w) ? 20 : tall > 3 ? 26 : 34) + line) continue;
            if (climb) {
                // 要真的往上走。一路往下的倒過來走就好，沒有高低差的不要
                double up = l.get(l.size() - 1).getY() - l.get(0).getY();
                if (Math.abs(up) < 5) continue;
                if (up < 0) {
                    java.util.Collections.reverse(l);
                    for (Location q : l) q.setYaw(q.getYaw() + 180);
                }
            }
            boolean open = false;
            for (int j = climb ? 0 : 3; j <= line && !open; j += 3) open = !who.hides(l.get(j).getX(), l.get(j).getY(), l.get(j).getZ(), 2.2, p.num("view", 1.2, plugin.rng));
            if (open) continue;
            // 挑看得到的路線：看得到的比例，越近越好
            double score = 0;
            for (int j = line; j < l.size(); j += 5) {
                Location q = l.get(j);
                double d = flat(q, me);
                if (d < 44 && Ground.sees(eye, q.getX(), q.getY() + 1.3, q.getZ())) score += (d < 24 ? 2 : 1) * (1.2 - 0.5 * (j - line) / l.size());
            }
            score /= Math.min(l.size() - line, 80) / 5.0;
            // 爬得越高越好看
            if (climb && score > 0.3) score = 0.3 + (score - 0.3) * Math.max(0.2, Math.min(1, (l.get(l.size() - 1).getY() - l.get(line).getY()) / 14));
            if (score > most) {
                most = score;
                best = l;
            }
        }
        return most < 0.3 ? null : best;
    }

    /** 這裡往上這麼高、四周一格都是空的。 */
    private static boolean headroom(Location l, int tall) {
        World w = l.getWorld();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!Ground.loaded(w, l.getX() + dx, l.getZ() + dz)) return false;
            for (int y = 2; y < tall; y++) if (!w.getBlockAt(l.getBlockX() + dx, l.getBlockY() + y, l.getBlockZ() + dz).isPassable()) return false;
        }
        return true;
    }

    /** 從這裡往這個方向，能順順走多遠就走多遠。 */
    static List<Location> go(World w, double x, double z, double h, int most, Location me, double keep, boolean water) {
        List<Location> out = new ArrayList<>();
        int y = Ground.top(w, x, z, false);
        if (y == Ground.NONE || !fine(w, x, y, z, water)) return out;
        for (int i = 0; i < most; i++) {
            boolean ok = false;
            for (double t : TURNS) {
                double b = h + Math.toRadians(t), nx = x + Math.cos(b), nz = z + Math.sin(b);
                Ground.level(y, 4, 2);
                int ny = Ground.top(w, nx, nz, false);
                if (ny == Ground.NONE || Math.abs(ny - y) > (water ? 0 : 1) || !fine(w, nx, ny, nz, water)) continue;
                if (me != null && Math.hypot(nx - me.getX(), nz - me.getZ()) < keep && Math.hypot(nx - me.getX(), nz - me.getZ()) < Math.hypot(x - me.getX(), z - me.getZ())) continue;
                Location l = new Location(w, x, water || !Ground.wild(w, x, y, z) ? Ground.surface(w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z))) : y + 1, z);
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

    private static boolean fine(World w, double x, int y, double z, boolean water) {
        if (water) return w.getType((int) Math.floor(x), y, (int) Math.floor(z)) == (Ground.nether(w) ? Material.LAVA : Material.WATER) && w.getType((int) Math.floor(x), y + 1, (int) Math.floor(z)).isAir();
        Material m = w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).getType();
        return (Ground.wild(w, x, y, z) || m == Material.DIRT_PATH || Ground.street(w, x, y, z)) && !m.name().endsWith("_LOG") && m != Material.WATER && m != Material.LAVA && Ground.quiet(w, x, y + 1, z);
    }

    private Walk(EventsPlugin plugin, Kind.Pick p, List<Location> path, Location me, boolean formed, List<Library.Player> cast, double close) {
        super(plugin, p, me.clone());
        this.path = path;
        speed = Math.max(0.02, num("speed", 2) / 20);
        double wide = num("spread", 0.25), gap = num("gap", 1.8) * close, scale = num("scale", 1), back = 0;
        // 先排好隊的，領頭的一開始就在隊伍那麼長的地方
        gone = 0;
        if (formed) for (String s : units(p, cast)) {
            String[] w = s.trim().split("\\s+");
            gone += (w.length > 1 ? Kind.range(w[1].substring(w[1].indexOf('~') + 1), rng) : 1) * gap;
        }
        if (formed) gone = Math.max(0, gone - gap);
        this.cast = cast;
        int row = -(p.list("stops").isEmpty() ? p.list("front").size() : 0);
        for (String s : units(p, cast)) {
            int nth = row++;
            boolean plays = nth >= 0 && nth < cast.size();
            String[] w = s.trim().split("\\s+");
            int n = w.length > 1 ? (int) Math.round(Kind.range(w[1], rng)) : 1;
            for (int i = 0; i < n; i++, back += gap) {
                double k = scale * (w.length > 2 ? Kind.range(w[2], rng) : 1);
                all.add(new One(put(w[0], at(gone - back), k, true), back, all.isEmpty() ? 0 : rng.nextDouble(-wide, wide), w[0], k, plays ? cast.get(nth) : cast.isEmpty() ? plugin.library.players.get(w[0]) : null));
            }
        }
        this.me = me.clone();
        for (String s : p.list("burst")) puffs.add(Noise.Puff.of(s));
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

    /** 這一段路有沒有高低差。走在旁邊的腳下是另一塊地，一律當作有。 */
    private boolean rough(One o, double from, double to) {
        if (Math.abs(o.side) > 0.4) return true;
        int a = (int) Math.floor(Math.max(0, from - 1)), b = (int) Math.min(path.size() - 1, Math.ceil(to + 1));
        for (int i = a; i < b; i++) if (path.get(i).getY() != path.get(i + 1).getY()) return true;
        return false;
    }

    /** 這個人走到路線的 d 時，腳踩在哪裡。 */
    private Location foot(One o, double d) {
        Location to = at(d);
        double r = Math.toRadians(to.getYaw());
        to.add(Math.cos(r) * o.side, 0, Math.sin(r) * o.side);
        // 走在旁邊的踩自己腳下的地，那邊太高太低就靠回來
        if (Math.abs(o.side) > 0.4 && !tread(to, 1.1)) {
            to.subtract(Math.cos(r) * o.side, 0, Math.sin(r) * o.side);
            tread(to, 2.1);
        } else if (Math.abs(o.side) <= 0.4 && rough(o, d, d)) tread(to, 2.1);
        return to;
    }

    /** 高度改成腳下那一格的，差太多就不動。 */
    private boolean tread(Location to, double most) {
        if (!Ground.loaded(world, to.getX(), to.getZ())) return true;
        Ground.level(to.getY(), 4, 4);
        int y = Ground.top(world, to.getX(), to.getZ(), false);
        if (y == Ground.NONE || Math.abs(y + 1 - to.getY()) > most) return false;
        org.bukkit.block.Block b = world.getBlockAt(to.getBlockX(), y, to.getBlockZ());
        if (b.isLiquid()) return false;
        to.setY(Ground.surface(b));
        return true;
    }

    @Override
    boolean step() {
        while (!old.isEmpty()) drop(old.remove(0));
        for (One o : all) o.it.pose(age);
        if (sat >= 0) {
            if (stay()) return true;
            if (all.stream().anyMatch(o -> !o.it.alive())) return false;
            for (One o : all) change(o, o.walks, at(gone - o.back).getYaw());
            rested = age - sat;
            sat = -1;
            stop = -1;
        }
        if (age % BEAT == 0) {
            if (stop >= 0 && gone >= stop) {
                sit();
                return true;
            }
            double before = gone;
            gone += speed * BEAT * (hurt ? 1.6 : 1);
            if (stop >= 0) gone = Math.min(gone, stop);
            for (One o : all) {
                Location to = foot(o, gone - o.back);
                if (!o.it.alive() || !Ground.loaded(world, to.getX(), to.getZ())) return false;
                double far = gone - before;
                if (far < 0.2 || !rough(o, before - o.back, gone - o.back)) {
                    o.it.move(to, BEAT);
                    continue;
                }
                // 有高低差就分三小步，每一步的高度看前後，先抬腳再過去、過去了才落地，不會從方塊裡穿過去
                double[] h = new double[5];
                List<Location> l = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    Location q = i == 3 ? to : foot(o, before + far * i / 3 - o.back);
                    h[i] = q.getY();
                    if (i > 0 && i < 4) l.add(q.clone());
                }
                for (int i = 1; i < 4; i++) l.get(i - 1).setY(Math.max(h[i], Math.max(h[i - 1] > h[i] + 1.6 ? h[i] : h[i - 1], h[i + 1] > h[i] + 1.6 ? h[i] : h[i + 1])));
                o.it.steps(l, BEAT);
            }
            center = all.get(0).it.at.clone();
            for (Noise.Puff f : trail) f.show(center, near(48), false);
        }
        List<Player> l = near(150);
        if (!hurt) hums.tick(center);
        if (walks && !hurt) melody.tick(this::from);
        if (age % 20 == 0) greet(l, 8);
        double end = path.size() - 1 + all.get(all.size() - 1).back;
        if (gone < path.size() - 2) return !l.isEmpty() && age - rested < 20 * 60 * 6;
        // 走到底了還有人在看，就再往前走一段
        if (more < 14 && (more < 4 && closest(center, l) < 46 || walks && melody.busy() || watched())) {
            more++;
            Location e = path.get(path.size() - 1);
            for (int t : new int[]{0, 50, -50, 100, -100, 180}) {
                Ground.level(e.getY());
                List<Location> next = go(world, e.getX(), e.getZ(), Math.toRadians(e.getYaw() + 90 + t), 48, null, 0, false);
                if (next.size() <= 10) continue;
                path.addAll(next.subList(1, next.size()));
                return true;
            }
        }
        return gone < end && closest(center, l) > 30;
    }

    // ==================== 停下來 ====================

    /** 走到路線的第幾格停，-1 是不停。sat 是什麼時候坐下的。 */
    private int stop = -1, sat = -1, rested, next, start, round, rounds = 1, ended = -1, flash;
    private final Location me;
    private final List<Beat> score = new ArrayList<>();
    private final List<Noise.Puff> puffs = new ArrayList<>();
    private final List<Model.Puppet> old = new ArrayList<>();
    private final boolean walks = pick.list("stops").isEmpty();

    private void sit() {
        sat = age;
        start = age + 40;
        flash = age + 60;
        score.addAll(beats());
        pick.kind().sang(pick.variant);
        rounds = song() != null ? 1 : (int) Math.max(1, Math.round(num("repeat", 1)));
        List<String> as = cast.isEmpty() ? pick.list("stops") : cast.stream().map(Library.Player::sits).toList();
        double x = 0, z = 0;
        for (One o : all) {
            x += o.it.at.getX() / all.size();
            z += o.it.at.getZ() / all.size();
        }
        boolean each = pick.yes("face-each-other") && all.size() > 1;
        for (int i = 0; i < all.size(); i++) {
            One o = all.get(i);
            String m = i < as.size() ? as.get(i) : "same";
            Location at = o.it.at;
            float yaw = each ? Ground.yaw(x - at.getX(), z - at.getZ()) : Ground.yaw(me.getX() - at.getX(), me.getZ() - at.getZ());
            // 鋼琴這種大的要側著放，不然會把人擋住；往比較空的那一邊轉
            if (o.who != null && o.who.turn() != 0) yaw += o.who.turn() * (room(o, yaw + o.who.turn()) >= room(o, yaw - o.who.turn()) ? 1 : -1);
            change(o, m.equals("same") ? o.walks : m, yaw);
        }
    }

    /** 面向這邊的話，前面一格離其他人多遠。 */
    private double room(One o, double yaw) {
        double r = Math.toRadians(yaw), x = o.it.at.getX() - Math.sin(r), z = o.it.at.getZ() + Math.cos(r), least = 99;
        for (One q : all) if (q != o) least = Math.min(least, Math.hypot(q.it.at.getX() - x, q.it.at.getZ() - z));
        return least;
    }

    /** 同一個人換一個姿勢，衣服不變。舊的晚一拍才收，中間不會空掉。 */
    private void change(One o, String model, float yaw) {
        Model.Puppet was = o.it;
        Location at = was.at.clone();
        at.setYaw(yaw);
        if (plugin.library.models.get(model) == was.model()) {
            was.move(at, 8);
            return;
        }
        o.it = plugin.library.models.get(model).new Puppet(at, (float) o.scale, (float) num("view", 1.2), false, 0, (int) num("light", 0), rng, was.picked);
        puppets.add(o.it);
        old.add(was);
    }

    /** 演奏、聊天、放煙火。回傳還要不要待著。 */
    private boolean stay() {
        for (One o : all) if (!o.it.alive()) return false;
        List<Player> l = near(150);
        if (l.isEmpty()) return false;
        if (age % 20 == 0) greet(l, 8);
        double secs = (age - sat) / 20.0;
        if (!puffs.isEmpty() && ended < 0 && age >= flash) {
            flash = age + (int) num("burst-every", 40);
            burst(center, puffs, l);
        }
        if (ended >= 0) return !hurt && age - ended < 100;
        // 偶爾彈錯，會停一下從頭來
        if (pick.yes("mistakes") && next > 3 && next < score.size() && age - start >= score.get(next).at() && rng.nextInt(40) == 0) {
            plugin.noise.play(ear(), score.get(next).sound().split(" ")[0], 2, 0.62);
            next = 0;
            start = age + 34;
            return true;
        }
        next = sound(score, next, age - start, this::from);
        if (next < score.size()) return true;
        if (!score.isEmpty()) {
            next = 0;
            start = age + (int) num("pause", 40);
            round++;
        }
        // 有人在附近聽，就多待一會兒
        if (secs >= num("stay", 0) && (score.isEmpty() || round >= rounds) && !(secs < num("lasts", 0) && closest(center, l) < 50)) {
            for (String s : pick.list("finish")) plugin.noise.play(ear(), s);
            ended = age;
        }
        return true;
    }

    /** 被扁了：不演了，起身快步走掉。走著奏樂的也一樣。 */
    private boolean hurt;

    @Override
    boolean scold(Player p) {
        if (hurt) return false;
        hurt = true;
        melody.off = true;
        if (ended < 0) ended = age;
        grumble(p);
        return true;
    }

    @Override
    boolean talks() { return !hurt && !pick.text("speaker", "").isBlank(); }

    private Location ear() { return center.clone().add(0, 1, 0); }

    @Override
    boolean patient() { return false; }
}
