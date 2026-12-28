package me.qian2.events;

import me.qian2.shared.Packs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 讀 models 和 events 資料夾。寫錯的那一項略過，其他照常。 */
final class Library {
    final Map<String, Model> models = new LinkedHashMap<>();
    final Map<String, Kind> kinds = new LinkedHashMap<>();
    /** 誰會什麼樂器，照設定檔的順序。walks 是趕路，sits 是停下來演奏，marches 是邊走邊奏，none 是那時候不來。turn 是側身幾度。 */
    record Player(String walks, String sits, String marches, List<String> plays, double turn, Map<String, String> sounds) {}

    final Map<String, Player> players = new LinkedHashMap<>();
    /** songs 裡的每個資料夾和裡面的曲子。直接放在 songs 底下的是 main，路上的樂手都會。 */
    private final Map<String, Map<String, Song>> songs = new LinkedHashMap<>();
    /** 音符盒檔的曲子在哪個檔案。 */
    final Map<String, File> boxes = new java.util.TreeMap<>();
    /** 自己寫的 .yml 曲子和內建的在哪個檔案。 */
    final Map<String, File> written = new java.util.TreeMap<>();
    YamlConfiguration talk = new YamlConfiguration();
    private final EventsPlugin plugin;

    Library(EventsPlugin plugin) { this.plugin = plugin; }

    private YamlConfiguration open(File f) {
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(f);
        } catch (Exception e) {
            plugin.getLogger().warning(f.getName() + " 看不懂，先略過｜not valid, skipped: " + String.valueOf(e.getMessage()).split("\n")[0]);
        }
        return y;
    }

    /** 這個人拿的樂器彈不出的聲音，換成什麼。 */
    private static Map<String, String> sounds(ConfigurationSection c) {
        Map<String, String> m = new LinkedHashMap<>();
        if (c != null) for (String k : c.getKeys(false)) if (Song.LOW.containsKey(k) && Song.LOW.containsKey(c.getString(k, ""))) m.put(k, c.getString(k));
        return m;
    }

    void load() {
        File dir = plugin.getDataFolder();
        List<String> wild = new ArrayList<>(plugin.advanced().getStringList("ground"));
        wild.addAll(plugin.advanced().getStringList("ground-nether-end"));
        Ground.load(wild, plugin.advanced().getStringList("built"));
        boolean town = plugin.getConfig().getBoolean("walk-in-town", true);
        Ground.town(town ? plugin.advanced().getStringList("streets") : List.of(), plugin.advanced().getStringList("machines"));
        for (Packs.Entry m : plugin.packs.read("models", EventsPlugin.MODELS, null).values()) try {
            models.put(m.id(), new Model(m.id(), m.s()));
        } catch (RuntimeException e) {
            plugin.getLogger().warning(m.file() + " 的 " + m.id() + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
        ConfigurationSection who = plugin.advanced().getConfigurationSection("players");
        if (who != null) for (String id : who.getKeys(false)) {
            String sits = who.getString(id + ".sits", "same"), marches = who.getString(id + ".marches", id);
            if (!who.getStringList(id + ".plays").isEmpty() && models.containsKey(id) && (List.of("same", "none").contains(sits) || models.containsKey(sits)) && (marches.equals("none") || models.containsKey(marches))) players.put(id, new Player(id, sits, marches, who.getStringList(id + ".plays"), who.getDouble(id + ".turn"), sounds(who.getConfigurationSection(id + ".sounds"))));
            else plugin.getLogger().warning("advanced.yml 的 players：沒有這個模型｜players: no such model " + id + " " + sits);
        }
        talk = open(new File(dir, "talk.yml"));
        songs(new File(dir, "songs"), new File(dir, "songs.yml"));
        for (Packs.Entry e : plugin.packs.read("events", EventsPlugin.EVENTS, null).values()) try {
            Kind k = new Kind(e.id().toLowerCase(java.util.Locale.ROOT), e.s());
            k.sing(songs);
            check(k);
            if (kinds.putIfAbsent(k.id, k) != null) throw new IllegalArgumentException("重複的名字 duplicate");
        } catch (RuntimeException x) {
            plugin.getLogger().warning(e.file() + " > " + e.id() + " 看不懂，先略過｜skipped: " + x.getMessage());
        }
        for (Kind k : kinds.values()) for (String v : k.variants().isEmpty() ? List.of("") : k.variants()) for (String t : k.then(v))
            if (!kinds.containsKey(t.split("\\s+")[0].split("\\.")[0])) plugin.getLogger().warning(k.id + " then：沒有｜no such event " + t);
    }

    /** 名字有特別意思的資料夾：迎親、地獄、終界的人才會。放在哪一層都算。 */
    private static final List<String> OWN = List.of("nether", "end", "wedding");

    private void songs(File dir, File old) {
        Map<String, Song> main = songs.computeIfAbsent("main", x -> new LinkedHashMap<>());
        songs(dir, main, 0);
        // 1.9.0 的 songs.yml 有改過的才會留著，照樣算數
        if (!old.exists()) return;
        YamlConfiguration y = open(old);
        File kept = new File(old.getParentFile(), ".defaults/songs.yml");
        YamlConfiguration was = kept.exists() ? open(kept) : new YamlConfiguration();
        for (String id : y.getKeys(false)) try {
            if (was.isConfigurationSection(id) && y.isConfigurationSection(id) && was.getConfigurationSection(id).getValues(true).toString().equals(y.getConfigurationSection(id).getValues(true).toString())) continue;
            Map<String, Song> m = songs.values().stream().filter(x -> x.containsKey(id)).findFirst().orElseGet(() -> main);
            if (y.getBoolean(id + ".enabled", true)) m.put(id, Song.of(y.getConfigurationSection(id)));
            else m.remove(id);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("songs.yml 的 " + id + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
    }

    /** 每一首，照代號排。 */
    Map<String, Song> known() {
        Map<String, Song> all = new java.util.TreeMap<>();
        for (Map<String, Song> m : songs.values()) m.forEach(all::putIfAbsent);
        return all;
    }

    /** 路上的樂手會的，不含迎親、地獄、終界的。 */
    Map<String, Song> main() { return songs.getOrDefault("main", Map.of()); }

    /** 不能再用的代號：每一首曲子，和 songs 裡已經有的檔案，關掉的也算。 */
    java.util.Set<String> taken() {
        java.util.Set<String> out = new java.util.HashSet<>(known().keySet());
        try (java.util.stream.Stream<java.nio.file.Path> l = java.nio.file.Files.walk(new File(plugin.getDataFolder(), "songs").toPath(), 6)) {
            l.filter(f -> !f.getParent().endsWith(".original")).forEach(f -> out.add(f.getFileName().toString().replaceFirst("\\.[^.]*$", "").toLowerCase(java.util.Locale.ROOT)));
        } catch (java.io.IOException | java.io.UncheckedIOException e) {
            // 讀不到就只看已經認得的
        }
        return out;
    }

    /** 剛加進來的一首，不用整個重讀，正在發生的事不會中斷。 */
    void learn(String id, Song s, File box) {
        songs.computeIfAbsent("main", x -> new LinkedHashMap<>()).put(id, s);
        boxes.put(id, box);
        for (Kind k : kinds.values()) k.sing(songs);
    }

    /** 自己開的資料夾只是拿來整理，裡面的一樣大家都會。內建的在 example，最先讀，同一個代號寫了兩次時用後面的，所以使用者的會贏。 */
    private void songs(File dir, Map<String, Song> to, int deep) {
        File[] l = dir.listFiles();
        if (l == null || deep > 5) return;
        Arrays.sort(l, java.util.Comparator.comparing((File f) -> !f.getName().equalsIgnoreCase("example")).thenComparing(f -> f));
        for (File f : l) if (f.isDirectory() && !f.getName().startsWith(".")) {
            String name = f.getName().toLowerCase(java.util.Locale.ROOT);
            Map<String, Song> m = songs.computeIfAbsent(name, x -> new LinkedHashMap<>());
            songs(f, m, deep + 1);
            if (!OWN.contains(name)) to.putAll(m);
        }
        for (File f : l) if (f.isFile()) song(f, to);
    }

    private void song(File f, Map<String, Song> to) { song(f, to, ""); }

    /** MIDI 換成同名的音符盒檔。已經有的就不再換，想重換把 .nbs 刪掉。 */
    private void midi(File f, String bare, Map<String, Song> to) {
        File box = new File(f.getParentFile(), bare + ".nbs");
        if (box.exists()) return;
        try {
            if (f.length() > 4_000_000) throw new IllegalArgumentException("太大 too large");
            Midi.Made m = Midi.convert(java.nio.file.Files.readAllBytes(f.toPath()));
            java.nio.file.Files.write(box.toPath(), m.nbs());
            song(box, to, m.lead());
        } catch (java.io.IOException | RuntimeException e) {
            plugin.getLogger().warning("songs/" + f.getName() + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
    }

    private void song(File f, Map<String, Song> to, String lead) {
        String n = f.getName(), low = n.toLowerCase(java.util.Locale.ROOT);
        if (low.matches(".*\\.(midi?|kar)")) {
            midi(f, n.substring(0, n.lastIndexOf('.')), to);
            return;
        }
        boolean box = low.endsWith(".nbs");
        if (!box && !low.endsWith(".yml")) return;
        String id = low.substring(0, low.length() - 4).trim().replaceAll("[\\s.]+", "_"), bare = n.substring(0, n.length() - 4);
        // 音符盒檔的設定寫在同名的 .yml，沒有就幫他放一份
        File set = box ? new File(f.getParentFile(), bare + ".yml") : f;
        try {
            YamlConfiguration y = set.exists() ? open(set) : new YamlConfiguration();
            if (box) boxes.put(id, f);
            if (box && !set.exists()) y.set("lead", lead);
            if (!y.getBoolean("enabled", true)) return;
            if (box) {
                Song s = Song.nbs(f, y);
                to.put(id, s);
                if (!set.exists()) settings(set, n, s, lead);
            } else if (y.contains("parts")) {
                if (!new File(f.getParentFile(), bare + ".nbs").exists()) {
                    to.put(id, Song.of(y));
                    written.put(id, f);
                }
            } else if (!y.getKeys(false).isEmpty() && !new File(f.getParentFile(), bare + ".nbs").exists() && !new File(f.getParentFile(), bare + ".NBS").exists()) throw new IllegalArgumentException("沒有 parts，也沒有同名的 .nbs｜no parts and no .nbs of that name");
        } catch (java.io.IOException | RuntimeException e) {
            plugin.getLogger().warning("songs/" + plugin.getDataFolder().toPath().resolve("songs").relativize(f.toPath()).toString().replace('\\', '/') + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
    }

    /** lead 是換檔時認出來的主旋律，沒有就空著讓他自己判斷。 */
    void settings(File to, String name, Song s, String lead) {
        try (java.io.InputStream in = plugin.getResource("song-settings.yml")) {
            java.nio.file.Files.writeString(to.toPath(), new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).replace("{name}", name).replace("{plays}", String.join(", ", s.needs)).replace("{lead}", s.lead.isEmpty() ? "-" : s.lead).replace("lead: \"\"", lead.isEmpty() ? "lead: \"\"" : "lead: " + lead));
        } catch (java.io.IOException e) {
            plugin.getLogger().warning(to.getName() + "：" + e.getMessage());
        }
    }

    /** 載入時就檢查聲音、粒子、模型都存在，不要等到演到一半才出錯。 */
    private void check(Kind k) {
        if (!Show.TYPES.contains(k.type)) throw new IllegalArgumentException("type: " + k.type);
        List<String> vs = new ArrayList<>(k.variants());
        if (vs.isEmpty()) vs.add("");
        for (String v : vs) {
            Kind.Pick p = k.pick(v, plugin.rng);
            for (String u : p.list("units")) if (!models.containsKey(u.trim().split("\\s+")[0])) throw new IllegalArgumentException("units: " + u);
            for (String end : List.of("front", "back")) for (String u : p.list(end)) if (!models.containsKey(u.trim().split("\\s+")[0])) throw new IllegalArgumentException(end + ": " + u);
            for (String c : List.of("cloth", "pants", "cape", "skin")) p.list("wear." + c).forEach(Model::check);
            for (String u : p.list("stops")) if (!u.equals("same") && !models.containsKey(u)) throw new IllegalArgumentException("stops: " + u);
            for (String s : p.list("loot")) try {
                Still.item(s, plugin.rng);
            } catch (RuntimeException x) {
                throw new IllegalArgumentException("loot: " + s);
            }
            for (String s : List.of("model", "flies")) if (p.text(s, null) != null && !models.containsKey(p.text(s, null))) throw new IllegalArgumentException(s + ": " + p.text(s, null));
            if (k.type.equals("meteor") && !models.containsKey(p.text("model", "meteor"))) throw new IllegalArgumentException("model");
            if (List.of("fly", "walk", "drift", "perch", "flutter", "still").contains(k.type) && p.list("units").isEmpty()) throw new IllegalArgumentException("units");
            for (String s : List.of("noise", "finish", "bang")) for (String n : p.list(s)) Noise.check(n);
            for (String n : p.list("steps")) Noise.check(n.trim().split("\\s+", 2)[1]);
            if (p.text("startled", null) != null) Noise.check(p.text("startled", null));
            if (p.text("tune", null) != null) {
                String[] w = p.text("tune", null).split("\\s+");
                Noise.check(w[0] + " " + w[1]);
                Integer.parseInt(w[2]);
            }
            if (!p.text("poof", "none").equals("none")) Noise.Puff.of(p.text("poof", ""));
            for (String n : p.list("particles")) Noise.Puff.of(n);
            for (String n : p.list("trail")) Noise.Puff.of(n);
        }
    }

    /** 有沒有哪一種是山洞裡才有的。內建的沒有，自己加了才會去管山洞。 */
    boolean caves() {
        for (Kind k : kinds.values()) if (k.cave()) return true;
        return false;
    }
}
