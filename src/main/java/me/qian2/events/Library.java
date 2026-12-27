package me.qian2.events;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 讀 models.yml 和 events 資料夾。寫錯的那一項略過，其他照常。 */
final class Library {
    final Map<String, Model> models = new LinkedHashMap<>();
    final Map<String, Kind> kinds = new LinkedHashMap<>();
    /** 誰會什麼樂器，照設定檔的順序。 */
    record Player(String walks, String sits, List<String> plays) {}

    final Map<String, Player> players = new LinkedHashMap<>();
    /** songs 裡的每個資料夾和裡面的曲子。直接放在 songs 底下的算 piano。 */
    private final Map<String, Map<String, Song>> songs = new LinkedHashMap<>();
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

    void load() {
        File dir = plugin.getDataFolder();
        List<String> wild = new ArrayList<>(plugin.advanced().getStringList("ground"));
        wild.addAll(plugin.advanced().getStringList("ground-nether-end"));
        Ground.load(wild, plugin.advanced().getStringList("built"));
        boolean town = plugin.getConfig().getBoolean("walk-in-town", true);
        Ground.town(town ? plugin.advanced().getStringList("streets") : List.of(), plugin.advanced().getStringList("machines"));
        YamlConfiguration m = open(new File(dir, "models.yml"));
        for (String id : m.getKeys(false)) try {
            models.put(id, new Model(id, m.getConfigurationSection(id)));
        } catch (RuntimeException e) {
            plugin.getLogger().warning("models.yml 的 " + id + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
        ConfigurationSection who = plugin.advanced().getConfigurationSection("players");
        if (who != null) for (String id : who.getKeys(false)) {
            String sits = who.getString(id + ".sits", "same");
            if (!who.getStringList(id + ".plays").isEmpty() && models.containsKey(id) && (sits.equals("same") || models.containsKey(sits))) players.put(id, new Player(id, sits, who.getStringList(id + ".plays")));
            else plugin.getLogger().warning("advanced.yml 的 players：沒有這個模型｜players: no such model " + id + " " + sits);
        }
        talk = open(new File(dir, "talk.yml"));
        songs(new File(dir, "songs"), new File(dir, "songs.yml"));
        File[] files = new File(dir, "events").listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return;
        Arrays.sort(files);
        for (File f : files) {
            YamlConfiguration y = open(f);
            for (String id : y.getKeys(false)) try {
                ConfigurationSection c = y.getConfigurationSection(id);
                if (c == null) throw new IllegalArgumentException("not a section");
                if (!c.getBoolean("enabled", true)) continue;
                Kind k = new Kind(id.toLowerCase(java.util.Locale.ROOT), c);
                k.sing(songs);
                check(k);
                if (kinds.putIfAbsent(k.id, k) != null) throw new IllegalArgumentException("重複的名字 duplicate");
            } catch (RuntimeException e) {
                plugin.getLogger().warning("events/" + f.getName() + " 的 " + id + " 看不懂，先略過｜skipped: " + e.getMessage());
            }
        }
        for (Kind k : kinds.values()) for (String v : k.variants().isEmpty() ? List.of("") : k.variants()) for (String t : k.then(v))
            if (!kinds.containsKey(t.split("\\s+")[0].split("\\.")[0])) plugin.getLogger().warning(k.id + " then：沒有｜no such event " + t);
    }

    private void songs(File dir, File old) {
        File[] l = dir.listFiles();
        if (l == null) return;
        Arrays.sort(l);
        for (File f : l) if (f.isDirectory()) {
            Map<String, Song> m = songs.computeIfAbsent(f.getName().toLowerCase(java.util.Locale.ROOT), x -> new LinkedHashMap<>());
            File[] in = f.listFiles();
            if (in == null) continue;
            Arrays.sort(in);
            for (File x : in) song(x, m);
        }
        for (File f : l) if (f.isFile()) song(f, songs.computeIfAbsent("piano", x -> new LinkedHashMap<>()));
        // 1.9.0 的 songs.yml 有改過的才會留著，照樣算數
        if (!old.exists()) return;
        YamlConfiguration y = open(old);
        File kept = new File(old.getParentFile(), ".defaults/songs.yml");
        YamlConfiguration was = kept.exists() ? open(kept) : new YamlConfiguration();
        for (String id : y.getKeys(false)) try {
            if (was.isConfigurationSection(id) && y.isConfigurationSection(id) && was.getConfigurationSection(id).getValues(true).toString().equals(y.getConfigurationSection(id).getValues(true).toString())) continue;
            Map<String, Song> m = songs.values().stream().filter(x -> x.containsKey(id)).findFirst().orElseGet(() -> songs.computeIfAbsent("piano", x -> new LinkedHashMap<>()));
            if (y.getBoolean(id + ".enabled", true)) m.put(id, Song.of(y.getConfigurationSection(id)));
            else m.remove(id);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("songs.yml 的 " + id + " 看不懂，先略過｜skipped: " + e.getMessage());
        }
    }

    private void song(File f, Map<String, Song> to) {
        String n = f.getName(), low = n.toLowerCase(java.util.Locale.ROOT);
        if (!low.endsWith(".nbs") && !low.endsWith(".yml")) return;
        String id = low.substring(0, low.length() - 4).trim().replaceAll("[\\s.]+", "_");
        try {
            if (low.endsWith(".nbs")) to.put(id, Song.nbs(f));
            else {
                YamlConfiguration y = open(f);
                if (!y.getKeys(false).isEmpty() && y.getBoolean("enabled", true)) to.put(id, Song.of(y));
            }
        } catch (java.io.IOException | RuntimeException e) {
            plugin.getLogger().warning("songs/" + f.getParentFile().getName() + "/" + n + " 看不懂，先略過｜skipped: " + e.getMessage());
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
            for (String u : p.list("stops")) if (!u.equals("same") && !models.containsKey(u)) throw new IllegalArgumentException("stops: " + u);
            for (String s : p.list("loot")) try {
                Still.item(s, plugin.rng);
            } catch (RuntimeException x) {
                throw new IllegalArgumentException("loot: " + s);
            }
            for (String s : List.of("model", "flies")) if (p.text(s, null) != null && !models.containsKey(p.text(s, null))) throw new IllegalArgumentException(s + ": " + p.text(s, null));
            if (k.type.equals("meteor") && !models.containsKey(p.text("model", "meteor"))) throw new IllegalArgumentException("model");
            if (List.of("fly", "walk", "drift", "perch", "flutter", "still", "wind").contains(k.type) && p.list("units").isEmpty()) throw new IllegalArgumentException("units");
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
