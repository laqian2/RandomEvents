package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** 設定檔裡的一種事件，和它的各種變化。變化裡寫到的項目會蓋過外面的。 */
final class Kind {
    static final Set<String> TIMES = Set.of("dawn", "day", "dusk", "night"), WEATHERS = Set.of("clear", "rain", "thunder", "after-rain", "before-rain"), PLACES = Set.of("cave", "cold", "hot", "water", "nether", "end", "full-moon");

    /** 挑好變化的一次。 */
    final class Pick {
        final String variant;
        /** 管理員點的歌：人要全到，也不走音。 */
        boolean full;
        private final ConfigurationSection v;

        Pick(String variant) {
            this.variant = variant;
            v = variants.get(variant);
        }

        Kind kind() { return Kind.this; }

        private ConfigurationSection has(String k) { return v != null && v.contains(k) ? v : base; }

        String text(String k, String or) { return has(k).getString(k, or); }

        boolean yes(String k) { return has(k).getBoolean(k); }

        List<String> list(String k) {
            ConfigurationSection c = has(k);
            return c.isList(k) ? c.getStringList(k) : c.contains(k) ? List.of(String.valueOf(c.get(k))) : List.of();
        }

        /** 數字可以寫成「3」或「3~7」。 */
        double num(String k, double or, Random rng) {
            Object o = has(k).get(k);
            return o == null ? or : range(String.valueOf(o), rng);
        }
    }

    final String id, name, type, size;
    final boolean absurd, indoors, town;
    /** 測試箱子裡的圖示，沒寫是 null。 */
    final org.bukkit.Material icon;
    final double weight;
    /** 奇幻世界的，預設不會自己出現。 */
    final boolean fantasy;
    private final ConfigurationSection base;
    private final Map<String, ConfigurationSection> variants = new LinkedHashMap<>();
    private final Map<String, Double> odds = new LinkedHashMap<>();
    private final List<String> when, biomes, notIn, dates;

    Kind(String id, ConfigurationSection c) {
        this.id = id;
        base = c;
        name = c.getString("name", id);
        type = c.getString("type", "");
        size = c.getString("size", "small");
        if (!EventsPlugin.SIZES.contains(size)) throw new IllegalArgumentException("size: " + size);
        absurd = c.getBoolean("absurd");
        icon = org.bukkit.Material.matchMaterial(c.getString("icon", ""));
        // 在屋裡也聽得到的。沒寫就是：遠處的、走過去真的有東西的聲音
        indoors = (type.equals("sound") || c.contains("stops")) && c.getBoolean("indoors", size.equals("sound") && c.contains("units"));
        weight = c.getDouble("weight", 10);
        fantasy = c.getString("theme", "").equals("fantasy");
        town = c.getBoolean("town");
        when = c.getStringList("when");
        for (String w : when) if (!TIMES.contains(w) && !WEATHERS.contains(w) && !PLACES.contains(w)) throw new IllegalArgumentException("when: " + w);
        biomes = c.getStringList("biomes");
        notIn = c.getStringList("not-in");
        dates = c.getStringList("dates");
        ConfigurationSection vs = c.getConfigurationSection("variants");
        if (vs != null) for (String k : vs.getKeys(false)) {
            ConfigurationSection v = vs.getConfigurationSection(k);
            if (v == null) throw new IllegalArgumentException("variants." + k);
            variants.put(k, v);
            odds.put(k, Math.max(0, v.getDouble("weight", 10)));
        }
    }

    static double range(String s, Random rng) {
        int i = s.indexOf('~');
        if (i < 0) return Double.parseDouble(s.trim());
        double a = Double.parseDouble(s.substring(0, i).trim()), b = Double.parseDouble(s.substring(i + 1).trim());
        return b <= a ? a : rng.nextDouble(a, b);
    }

    Set<String> variants() { return variants.keySet(); }

    Pick pick(String only, Random rng) {
        if (variants.isEmpty()) return new Pick("");
        if (only != null && variants.containsKey(only)) return new Pick(only);
        Map<String, Double> odds = new LinkedHashMap<>(this.odds);
        // 不是這個時段、這個月的，和最近才演過的曲子先不抽
        String time = songs.isEmpty() ? "" : time(org.bukkit.Bukkit.getWorlds().get(0));
        odds.keySet().removeIf(v -> songs.containsKey(v) && !songs.get(v).now(time));
        if (odds.keySet().stream().anyMatch(v -> songs.containsKey(v) && !sung.contains(v))) odds.keySet().removeIf(sung::contains);
        if (odds.isEmpty()) odds.putAll(this.odds);
        double sum = odds.values().stream().mapToDouble(d -> d).sum(), at = rng.nextDouble() * Math.max(sum, 1e-9);
        for (Map.Entry<String, Double> e : odds.entrySet()) if ((at -= e.getValue()) < 0) return new Pick(e.getKey());
        return new Pick(variants.keySet().iterator().next());
    }

    /** 會演奏的曲子，每一首當成一種變化。 */
    private final Map<String, Song> songs = new LinkedHashMap<>();
    private final java.util.ArrayDeque<String> sung = new java.util.ArrayDeque<>();

    /** songs 寫的是資料夾就整個都會，不然是單獨一首。 */
    void sing(Map<String, Map<String, Song>> all) {
        for (String s : base.isList("songs") ? base.getStringList("songs") : base.contains("songs") ? List.of(base.getString("songs")) : List.<String>of()) {
            // 以前的寫法，現在都在 main
            if (!all.containsKey(s) && List.of("nbs", "piano", "flute", "music_box", "band").contains(s)) s = "main";
            if (all.containsKey(s)) songs.putAll(all.get(s));
            else {
                String one = s;
                songs.put(s, all.values().stream().filter(m -> m.containsKey(one)).findFirst().orElseThrow(() -> new IllegalArgumentException("songs: " + one)).get(s));
            }
        }
        // 每次都走音的，不去碰說好不准走音的歌
        if (base.getDouble("off-key") > 0 && base.getDouble("off-key-chance", 1) >= 1) songs.values().removeIf(s -> s.off == 0);
        for (String s : songs.keySet()) if (odds.putIfAbsent(s, songs.get(s).weight) == null) variants.put(s, new org.bukkit.configuration.file.YamlConfiguration());
    }

    /** 會不會演奏曲子。 */
    boolean musical() { return !songs.isEmpty(); }

    /** 這個變化要演奏的曲子，沒有就是 null。 */
    Song song(String variant) { return songs.get(variant); }

    /** 記下演過了，前半數的曲子輪完之前不重來。 */
    void sang(String variant) {
        if (!songs.containsKey(variant)) return;
        sung.remove(variant);
        sung.add(variant);
        while (sung.size() > songs.size() / 2) sung.remove();
    }

    /** 地獄和終界沒有日夜，那邊的時鐘可能是停的，一律看第一個主世界的。 */
    static long clock(World w) {
        boolean own = w.getEnvironment() != World.Environment.NETHER && w.getEnvironment() != World.Environment.THE_END;
        return (own ? w : org.bukkit.Bukkit.getWorlds().get(0)).getFullTime();
    }

    static String time(World w) { return time(clock(w) % 24000); }

    static String time(long t) { return t < 1000 || t >= 22500 ? "dawn" : t < 11500 ? "day" : t < 13500 ? "dusk" : "night"; }

    /** 這種事屬於哪個世界。沒寫就是主世界。 */
    boolean belongs(World w) {
        return switch (w.getEnvironment()) {
            case NETHER -> when.contains("nether");
            case THE_END -> when.contains("end");
            default -> !when.contains("nether") && !when.contains("end");
        };
    }

    boolean cave() { return when.contains("cave"); }

    /** 這個時間可以嗎。沒寫時間就是都可以。 */
    boolean at(String time) { return when.stream().noneMatch(TIMES::contains) || when.contains(time); }

    boolean today() {
        if (dates.isEmpty()) return true;
        String now = LocalDate.now().toString();
        for (String d : dates) {
            String[] p = d.split("~");
            String from = p[0].trim(), to = p[p.length - 1].trim(), n = from.length() == 5 ? now.substring(5) : now;
            if (from.compareTo(to) <= 0 ? n.compareTo(from) >= 0 && n.compareTo(to) <= 0 : n.compareTo(from) >= 0 || n.compareTo(to) <= 0) return true;
        }
        return false;
    }

    /** 今天就是它的日子。 */
    boolean festive() { return !dates.isEmpty() && today(); }

    /** 只在滿月那晚的，今晚是不是。月亮八天一輪，第一天是滿的。 */
    boolean moon(World w) { return !when.contains("full-moon") || clock(w) / 24000 % 8 == 0; }

    /** 今天一定要有的：現實的節日，或是滿月。 */
    boolean sure(World w) { return festive() || when.contains("full-moon") && moon(w); }

    boolean needs(String token) { return when.contains(token); }

    /** 只在某些地方才有的。 */
    boolean local() { return !biomes.isEmpty() || when.contains("cold") || when.contains("hot"); }

    /** 天氣和地方可以嗎。weather 是現在的天氣加上剛停、快下。 */
    boolean fits(Location at, Set<String> weather) {
        if (!belongs(at.getWorld()) || !moon(at.getWorld())) return false;
        if (when.stream().anyMatch(WEATHERS::contains) ? when.stream().noneMatch(weather::contains) : weather.contains("rain") && !cave()) return false;
        String b = at.getBlock().getBiome().getKey().getKey();
        if (!biomes.isEmpty() && !any(biomes, b) || any(notIn, b)) return false;
        double t = at.getBlock().getTemperature();
        // 沙漠不下雨，雪地下的是雪
        if ((when.contains("rain") && !when.contains("clear") || when.contains("after-rain") || when.contains("before-rain")) && (t < 0.15 || t > 0.95)) return false;
        return (!when.contains("cold") || t < 0.15) && (!when.contains("hot") || t > 1.5) && (!town || Ground.town(at));
    }

    static boolean any(List<String> patterns, String s) {
        for (String p : patterns) if (s.matches(p.toLowerCase(Locale.ROOT).replace("*", ".*"))) return true;
        return false;
    }

    List<String> lines(String variant, String key) {
        List<String> out = new ArrayList<>(base.getStringList(key));
        ConfigurationSection v = variants.get(variant);
        // 變化自己有話要講，就先講自己的
        if (v != null && v.contains(key)) out = v.getStringList(key);
        return out;
    }

    /** 之後會接著發生什麼：「事件 幾天後 機率」。 */
    List<String> then(String variant) { return lines(variant, "then"); }
}
