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
            l.addAll(plugin.library.known().keySet());
        } else if (a.length == 3 && a[1].equalsIgnoreCase("remove")) l.addAll(plugin.library.boxes.keySet());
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
        Path dir = plugin.getDataFolder().toPath().resolve("songs");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Runnable then;
            try {
                then = save(s, Fetch.get(from), name, dir, taken);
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
    private Runnable save(CommandSender s, Fetch.File f, String wanted, Path dir, Set<String> taken) throws IOException {
        byte[] d = f.data();
        String lead = "";
        boolean cut = false;
        if (Midi.is(d)) {
            Midi.Made m = Midi.convert(d);
            d = m.nbs();
            lead = m.lead();
            cut = m.cut();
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
        String base = clean(wanted.isBlank() ? f.name().replaceFirst("(?i)\\.(midi?|kar|nbs)$", "") : wanted), name = base;
        for (int i = 2; taken.contains(name.toLowerCase(Locale.ROOT)); i++) name = base + "_" + i;
        Files.createDirectories(dir);
        Path box = dir.resolve(name + ".nbs");
        Files.write(box, d, StandardOpenOption.CREATE_NEW);
        plugin.library.settings(dir.resolve(name + ".yml").toFile(), name + ".nbs", song, lead);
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
        return n.isEmpty() ? "song" : n.matches("(?i)con|prn|aux|nul|com\\d|lpt\\d|add|remove|example") ? n + "_song" : n;
    }

    // ==================== 拿掉 ====================

    private void remove(CommandSender s, String said) {
        String id = said.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s.]+", "_");
        File box = plugin.library.boxes.get(id);
        if (box == null) {
            Text.send(s, plugin.library.known().containsKey(id) ? "song-built-in" : "song-none", id);
            return;
        }
        // 不刪，搬到 backup，後悔了可以搬回來
        Path to = plugin.getDataFolder().toPath().resolve("backup/songs");
        String bare = box.getName().substring(0, box.getName().length() - 4);
        File[] l = box.getParentFile().listFiles((d, n) -> n.toLowerCase(Locale.ROOT).matches(java.util.regex.Pattern.quote(bare.toLowerCase(Locale.ROOT)) + "\\.(nbs|yml|midi?|kar)"));
        try {
            Files.createDirectories(to);
            if (l != null) for (File f : l) Files.move(f.toPath(), to.resolve(f.getName()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            plugin.getLogger().warning("songs/" + box.getName() + "：" + e.getMessage());
            Text.send(s, "song-failed");
            return;
        }
        plugin.reload();
        Text.send(s, "song-removed", id);
    }
}
