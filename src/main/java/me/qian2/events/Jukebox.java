package me.qian2.events;

import me.qian2.shared.Text;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/** /event song：點歌、用網址加歌、拿掉加過的歌。下載和換檔都在背景，不會卡住伺服器。 */
final class Jukebox {
    private final EventsPlugin plugin;
    /** 一次抓一首。 */
    private boolean busy;

    Jukebox(EventsPlugin plugin) { this.plugin = plugin; }

    void run(CommandSender s, Player p, String[] a) {
        String what = a.length > 1 ? a[1] : "";
        if (what.isEmpty()) list(s);
        else if (what.equalsIgnoreCase("add")) add(s, a.length > 2 ? a[2] : "", String.join(" ", Arrays.copyOfRange(a, Math.min(3, a.length), a.length)));
        else if (what.matches("(?i)<?https?://.*")) add(s, what, String.join(" ", Arrays.copyOfRange(a, 2, a.length)));
        else if (what.equalsIgnoreCase("rename")) rename(s, a);
        else if (what.equalsIgnoreCase("remove")) remove(s, String.join(" ", Arrays.copyOfRange(a, 2, a.length)));
        else if (p == null) Text.send(s, "players-only");
        else {
            String id = find(String.join(" ", Arrays.copyOfRange(a, 1, a.length)));
            if (id == null) Text.send(s, "song-none");
            else play(p, id);
        }
    }

    List<String> complete(String[] a) {
        List<String> l = new ArrayList<>();
        if (a.length == 2) {
            l.add("add");
            l.add("remove");
            l.add("rename");
            l.addAll(plugin.library.known().keySet());
        } else if (a.length == 3 && (a[1].equalsIgnoreCase("remove") || a[1].equalsIgnoreCase("rename"))) {
            l.addAll(plugin.library.boxes.keySet());
            if (a[1].equalsIgnoreCase("remove")) l.add("all");
        } else if (a.length == 4 && a[1].equalsIgnoreCase("remove") && a[2].equalsIgnoreCase("all")) l.add("confirm");
        return l;
    }

    /** 名字一個一個都能點，點了就來演奏。 */
    private void list(CommandSender s) {
        Map<String, Song> all = plugin.library.known();
        Text.send(s, "song-list", all.size());
        TextComponent line = new TextComponent();
        String gap = "";
        for (Map.Entry<String, Song> e : all.entrySet()) {
            String name = Text.pick(e.getValue().name);
            line.addExtra(new TextComponent(TextComponent.fromLegacyText("§7" + gap)));
            TextComponent t = new TextComponent(TextComponent.fromLegacyText((plugin.library.boxes.containsKey(e.getKey()) ? "§b" : "§f") + (name.isEmpty() ? e.getKey() : name)));
            t.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/event song " + e.getKey()));
            line.addExtra(t);
            gap = Text.comma();
        }
        if (s instanceof Player p) p.spigot().sendMessage(line);
        else s.sendMessage(line.toLegacyText());
        Text.send(s, "song-how");
    }

    /** 打代號或名字都可以，只打一部分的話要剛好只有一首符合。 */
    private String find(String said) {
        String w = said.trim().toLowerCase(Locale.ROOT), id = w.replaceAll("[\\s.]+", "_");
        Map<String, Song> all = plugin.library.known();
        if (all.containsKey(id)) return id;
        List<String> l = all.keySet().stream().filter(k -> k.contains(id) || all.get(k).name.toLowerCase(Locale.ROOT).contains(w)).toList();
        return w.isEmpty() || l.size() != 1 ? null : l.get(0);
    }

    // ==================== 點歌 ====================

    private void play(Player p, String id) {
        Kind best = null, other = null;
        for (Kind k : plugin.library.kinds.values()) if (k.song(id) != null) {
            other = k;
            // 坐下來奏的優先，聽得比較清楚
            if (k.belongs(p.getWorld()) && (best == null || !best.id.equals("music") && k.id.equals("music"))) best = k;
        }
        Song song = plugin.library.known().get(id);
        String name = song.name.isEmpty() ? id : Text.pick(song.name);
        if (best == null) {
            Text.send(p, other == null ? "song-nobody" : other.needs("nether") ? "only-nether" : other.needs("end") ? "only-end" : "only-overworld", name);
            return;
        }
        // 舞台上正在演，就請他們下一首奏這個
        Stage stage = plugin.stages.near(p.getLocation(), 40);
        if (stage != null && stage.talks()) {
            Text.send(p, stage.wish(p, id, true), name, 1);
            return;
        }
        // 兩首一起奏會打架，附近正在奏的先請他們走
        for (Show s : plugin.shows) if (s.song() != null && s.world == p.getWorld() && Show.flat(s.center, p.getLocation()) < 110) s.leave();
        Kind.Pick pick = best.pick(id, plugin.rng);
        pick.full = true;
        if (plugin.begin(pick, p, true) == null) Text.send(p, "song-no-place", name);
        else Text.send(p, plugin.muted(p) ? "song-muted" : "song-coming", name);
    }

    // ==================== 加歌 ====================

    private void add(CommandSender s, String url, String name) {
        if (url.isEmpty()) {
            Text.send(s, "song-add-how");
            return;
        }
        if (busy) {
            Text.send(s, "song-busy");
            return;
        }
        busy = true;
        Text.send(s, "song-getting");
        String from = url.replaceAll("^<|>$", "");
        Set<String> taken = new HashSet<>(plugin.library.taken());
        // 自己取的名字跟以前加過的一樣，就是要換掉那首
        File same = name.isBlank() ? null : plugin.library.boxes.get(clean(name).toLowerCase(Locale.ROOT));
        Path dir = plugin.getDataFolder().toPath().resolve("songs");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Runnable then;
            try {
                then = save(s, Fetch.get(from), name, dir, taken, same);
            } catch (Fetch.Refused e) {
                then = () -> Text.send(s, e.key, e.args);
            } catch (IllegalArgumentException | java.nio.BufferUnderflowException | IndexOutOfBoundsException e) {
                then = () -> Text.send(s, "song-broken", e instanceof IllegalArgumentException && e.getMessage() != null ? e.getMessage() : "?");
            } catch (InterruptedException e) {
                return;
            } catch (IOException | RuntimeException | LinkageError e) {
                plugin.getLogger().log(Level.INFO, "抓不到歌｜could not get the song: " + e);
                then = () -> Text.send(s, "song-failed");
            }
            Runnable last = then;
            if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> {
                busy = false;
                last.run();
            });
        });
    }

    /** 在背景：認檔案、換成音符盒檔、讀一次確定沒壞，才存起來。回傳的在主執行緒做。 */
    private Runnable save(CommandSender s, Fetch.File f, String wanted, Path dir, Set<String> taken, File same) throws IOException {
        byte[] d = f.data();
        String lead = "", title = "";
        boolean cut = false;
        if (Midi.is(d)) {
            Midi.Made m = Midi.convert(d);
            d = m.nbs();
            lead = m.lead();
            cut = m.cut();
            title = m.title();
        } else refuse(d);
        YamlConfiguration c = new YamlConfiguration();
        c.set("lead", lead);
        Song song;
        try {
            song = Song.nbs(d, c);
        } catch (RuntimeException e) {
            if (Midi.is(f.data())) throw e;
            throw new Fetch.Refused("song-not-music");
        }
        String own = f.name().replaceFirst("(?i)\\.(midi?|kar|nbs)$", "");
        // 網站的檔名常常只是編號，那就用檔案裡寫的歌名
        if (own.matches("[\\d_ -]*") && !title.isEmpty()) own = title;
        String base = clean(wanted.isBlank() ? own : wanted), name = same != null ? same.getName().substring(0, same.getName().length() - 4) : base;
        if (same == null) for (int i = 2; taken.contains(name.toLowerCase(Locale.ROOT)); i++) name = base + "_" + i;
        Files.createDirectories(dir);
        Path box = same != null ? same.toPath() : dir.resolve(name + ".nbs"), set = box.resolveSibling(name + ".yml");
        // 換掉舊的，不留備份
        if (same != null) wipe(same);
        Files.write(box, d, StandardOpenOption.CREATE_NEW);
        plugin.library.settings(set.toFile(), name + ".nbs", song, lead);
        String id = name.toLowerCase(Locale.ROOT), secs = String.format(Locale.ROOT, "%d:%02d", song.ticks() / 1200, song.ticks() / 20 % 60);
        boolean shorter = cut;
        return () -> {
            plugin.library.learn(id, song, box.toFile());
            plugin.getLogger().info("songs/" + id + ".nbs (" + s.getName() + ")");
            Text.send(s, "song-added", id, secs, song.needs.size());
            if (shorter) Text.send(s, "song-cut");
            if (s instanceof Player p && p.isOnline() && !p.isDead()) play(p, id);
        };
    }

    /** 常貼錯的東西，直接說是什麼。 */
    private static void refuse(byte[] d) throws Fetch.Refused {
        String h = new String(d, 0, Math.min(d.length, 300), java.nio.charset.StandardCharsets.ISO_8859_1), t = h.stripLeading();
        if (t.startsWith("<") || t.startsWith("\u00ef\u00bb\u00bf<")) throw new Fetch.Refused("song-page");
        if (h.startsWith("PK") || h.startsWith("Rar!") || h.startsWith("7z")) throw new Fetch.Refused("song-zip");
        if (h.startsWith("ID3") || h.startsWith("RIFF") || h.startsWith("OggS") || h.startsWith("fLaC") || h.startsWith("ftyp", 4) || h.startsWith("\u00ff\u00fb") || h.startsWith("\u00ff\u00f3")) throw new Fetch.Refused("song-video");
    }

    /** 可以當檔名的名字。各國文字都留著，其他的變底線。 */
    static String clean(String s) {
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFC).replaceAll("[^\\p{L}\\p{M}\\p{N}-]+", "_").replaceAll("^[_-]+|[_-]+$", "");
        if (n.codePointCount(0, n.length()) > 40) n = n.substring(0, n.offsetByCodePoints(0, 40));
        // Windows 不能用的名字，和指令、範例會撞到的
        return n.isEmpty() ? "song" : n.matches("(?i)con|prn|aux|nul|com\\d|lpt\\d|add|remove|rename|example|all|all_confirm") ? n + "_song" : n;
    }

    // ==================== 改名、拿掉 ====================

    /** 只改顯示的名字，寫在同名的 .yml，檔名不動。 */
    private void rename(CommandSender s, String[] a) {
        String id = a.length < 4 ? null : find(a[2]), name = String.join(" ", Arrays.copyOfRange(a, Math.min(3, a.length), a.length)).replaceAll("[\"\\\\§]", "").trim();
        File box = id == null ? null : plugin.library.boxes.get(id);
        if (a.length < 4 || name.isEmpty()) {
            Text.send(s, "song-rename-how");
            return;
        }
        if (box == null) {
            Text.send(s, id == null ? "song-none" : "song-built-in", id == null ? a[2] : id);
            return;
        }
        Path set = box.toPath().resolveSibling(box.getName().substring(0, box.getName().length() - 4) + ".yml");
        try {
            List<String> l = Files.exists(set) ? new ArrayList<>(Files.readAllLines(set)) : new ArrayList<>();
            l.removeIf(x -> x.startsWith("name:"));
            int at = 0;
            while (at < l.size() && l.get(at).startsWith("#")) at++;
            l.add(at, "name: \"" + name + "\"");
            Files.write(set, l);
        } catch (IOException e) {
            plugin.getLogger().warning("songs/" + set.getFileName() + "：" + e.getMessage());
            Text.send(s, "song-failed");
            return;
        }
        plugin.library.known().get(id).name = name;
        Text.send(s, "song-renamed", id, name);
    }

    /** 真的刪掉，不留備份。all 是把自己加的全部刪掉，要再打一次 confirm 才算數。 */
    private void remove(CommandSender s, String said) {
        String id = said.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s.]+", "_");
        if (id.isEmpty()) {
            Text.send(s, "song-remove-how");
            return;
        }
        if (id.equals("all") || id.equals("all_confirm")) {
            Set<File> mine = new HashSet<>(plugin.library.boxes.values());
            Path sample = plugin.getDataFolder().toPath().resolve("songs/example");
            for (File f : plugin.library.written.values()) if (!f.toPath().startsWith(sample)) mine.add(f);
            if (mine.isEmpty()) Text.send(s, "song-none-added");
            else if (id.equals("all")) Text.send(s, "song-remove-all", mine.size());
            else {
                boolean ok = true;
                for (File f : mine) ok &= wipe(f);
                for (String d : List.of("songs/.original", "backup/songs")) ok &= empty(plugin.getDataFolder().toPath().resolve(d));
                plugin.reload();
                Text.send(s, ok ? "song-removed-all" : "song-failed", mine.size());
            }
            return;
        }
        String found = find(said);
        File f = found == null ? null : plugin.library.boxes.getOrDefault(found, plugin.library.written.get(found));
        if (f == null) {
            Text.send(s, "song-none");
            return;
        }
        String name = plugin.library.known().get(found).name;
        boolean ok = wipe(f);
        plugin.reload();
        Text.send(s, ok ? "song-removed" : "song-failed", name.isEmpty() ? found : Text.pick(name));
    }

    /** 同名的音符盒檔、設定、MIDI 和以前留的備份都刪掉。 */
    private boolean wipe(File f) {
        String bare = f.getName().replaceFirst("\\.[^.]*$", "");
        Path data = plugin.getDataFolder().toPath();
        boolean ok = true;
        for (Path d : List.of(f.getParentFile().toPath(), data.resolve("songs/.original"), data.resolve("backup/songs"))) for (String end : List.of("nbs", "yml", "mid", "midi", "kar")) {
            File[] l = d.toFile().listFiles((x, n) -> n.equalsIgnoreCase(bare + "." + end));
            if (l != null) for (File x : l) ok &= delete(x);
        }
        for (String d : List.of("songs/.original", "backup/songs")) {
            String[] left = data.resolve(d).toFile().list();
            if (left != null && left.length == 0) delete(data.resolve(d).toFile());
        }
        return ok;
    }

    /** 清空我們自己放備份的資料夾，只刪歌的檔案。 */
    private boolean empty(Path d) {
        File[] l = d.toFile().listFiles((x, n) -> n.toLowerCase(Locale.ROOT).matches(".*\\.(nbs|yml|midi?|kar)"));
        boolean ok = true;
        if (l != null) for (File x : l) ok &= delete(x);
        String[] left = d.toFile().list();
        if (left != null && left.length == 0) delete(d.toFile());
        return ok;
    }

    private boolean delete(File f) {
        try {
            Files.deleteIfExists(f.toPath());
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning(f.getName() + "：" + e.getMessage());
            return false;
        }
    }
}
