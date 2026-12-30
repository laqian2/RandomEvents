package me.qian2.events;

import me.qian2.shared.Packs;
import me.qian2.shared.AutoUpdate;
import me.qian2.shared.Chest;
import me.qian2.shared.Text;
import me.qian2.shared.Updates;
import me.qian2.events.api.Happening;
import me.qian2.events.api.HappeningEvent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;

/** 世界日常。只用展示實體、粒子和聲音，不碰方塊、生物、天氣和時間。 */
public final class EventsPlugin extends JavaPlugin implements Listener {
    /** 裝好後自己會生出來的事件檔。使用者刪掉的不會再長回來。 */
    /** 內建的事件檔，照字母排。新的檔案要加在這裡。 */
    /** 跟 events 資料夾同名：那個檔案的事件用到的東西。 */
    static final List<String> MODELS = java.util.stream.Stream.of("sky", "weather", "wildlife", "small", "road", "traces", "days", "stage", "sounds", "moods", "nether", "end", "fantasy", "players", "other", "example").map(f -> "models/" + f + ".yml").toList();
    static final List<String> EVENTS = java.util.stream.Stream.of("days", "end", "fantasy", "moods", "nether", "road", "sky", "small", "sounds", "traces", "weather", "wildlife", "stage", "example").map(f -> "events/" + f + ".yml").toList();

    final Random rng = new Random();
    final List<Show> shows = new ArrayList<>();
    final Noise noise = new Noise(this);
    final Chat chat = new Chat(this);
    Stages stages;
    Spots spots;
    private final Jukebox jukebox = new Jukebox(this);
    Library library;
    Memory memory;
    Director director;
    Talk talk;
    private Self self;
    private YamlConfiguration advanced = new YamlConfiguration();
    private Updates updates;
    Packs packs;
    private AutoUpdate auto;
    private BukkitTask ticking, touring;
    private int beat;

    @Override
    public void onEnable() {
        updates = new Updates(this);
        packs = new Packs(this, updates);
        auto = new AutoUpdate(this, getFile(), this::getConfig, "event.admin", (to, k, a) -> Text.say(k, a));
        read();
        memory = new Memory(this);
        spots = new Spots(this);
        getServer().getPluginManager().registerEvents(spots, this);
        stages = new Stages(this);
        stages.load();
        director = new Director(this);
        talk = new Talk(this);
        self = new Self(this);
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) if (stray(e)) e.remove();
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new Chest.Guard(), this);
        getServer().getPluginManager().registerEvents(chat, this);
        Bukkit.getScheduler().runTaskTimer(this, this::often, 200, 200);
        Bukkit.getScheduler().runTaskTimer(this, () -> { if (!Bukkit.getOnlinePlayers().isEmpty()) self.tick(); }, 40, 40);
        Bukkit.getScheduler().runTaskTimer(this, auto::check, 1200, 20L * 60 * 60 * 12);
    }

    @Override
    public void onDisable() {
        Chest.closeAll();
        clear();
        if (memory != null) memory.save(true);
    }

    private void gather(String d) throws java.io.IOException {
        File mine = new File(getDataFolder(), "songs/" + d), was = new File(getDataFolder(), ".defaults/songs/" + d);
        // 沒有 .defaults 的不是我們放的，是使用者自己開的資料夾
        if (!was.isDirectory()) return;
        File sample = new File(mine, "example.yml"), kept = new File(was, "example.yml");
        if (sample.exists() && kept.exists() && java.nio.file.Files.mismatch(sample.toPath(), kept.toPath()) < 0) java.nio.file.Files.delete(sample.toPath());
        else if (sample.exists()) java.nio.file.Files.move(sample.toPath(), new File(mine, d + "_example.yml").toPath());
        java.nio.file.Files.deleteIfExists(kept.toPath());
        for (File from : new File[]{was, mine}) {
            File[] l = from.listFiles();
            if (l == null) continue;
            for (File f : l) {
                File to = new File(from.getParentFile(), f.getName());
                if (!to.exists()) java.nio.file.Files.move(f.toPath(), to.toPath());
            }
            String[] left = from.list();
            if (left != null && left.length == 0) java.nio.file.Files.delete(from.toPath());
        }
    }

    /** 1.15.0 起內建的曲子都收在 songs/example，外面只留使用者自己的。改過的一起搬，刪掉的還是刪掉。 */
    private void tuck(List<String> all) throws java.io.IOException {
        java.nio.file.Path mine = getDataFolder().toPath().resolve("songs"), kept = getDataFolder().toPath().resolve(".defaults/songs");
        for (String f : all) {
            String old = f.substring("example/".length());
            if (java.nio.file.Files.exists(kept.resolve(f)) || !java.nio.file.Files.isRegularFile(kept.resolve(old))) continue;
            for (java.nio.file.Path p : List.of(kept, mine)) {
                java.nio.file.Files.createDirectories(p.resolve(f).getParent());
                if (java.nio.file.Files.isRegularFile(p.resolve(old)) && !java.nio.file.Files.exists(p.resolve(f))) java.nio.file.Files.move(p.resolve(old), p.resolve(f));
            }
        }
        for (java.nio.file.Path p : List.of(kept, mine)) for (String d : List.of("wedding", "nether", "end")) {
            String[] left = p.resolve(d).toFile().list();
            if (left != null && left.length == 0) java.nio.file.Files.delete(p.resolve(d));
        }
    }

    /** 內建的曲子一首一個檔。刪掉的不會再長回來。 */
    private void songs() {
        File old = new File(getDataFolder(), "songs.yml"), kept = new File(getDataFolder(), ".defaults/songs.yml"), note = new File(getDataFolder(), "songs/README.txt");
        try (java.io.InputStream in = getResource("songs/files.txt")) {
            // 1.9.0 全部寫在 songs.yml，沒改過的就換成分開的檔案
            if (old.exists() && kept.exists() && java.nio.file.Files.mismatch(old.toPath(), kept.toPath()) < 0) java.nio.file.Files.delete(old.toPath());
            if (!old.exists()) java.nio.file.Files.deleteIfExists(kept.toPath());
            java.nio.file.Files.deleteIfExists(note.toPath());
            // 1.9.1 分成四種人的資料夾，現在都放在一起。使用者改過的、自己放的也搬過來
            for (String d : List.of("piano", "flute", "music_box", "band")) gather(d);
            List<String> all = List.of(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim().split("\\s+"));
            tuck(all);
            for (String f : all) {
                String name = "songs/" + f;
                if (new File(getDataFolder(), name).exists() || !new File(getDataFolder(), ".defaults/" + name).exists()) updates.sync(name);
            }
            again();
        } catch (java.io.IOException e) {
            getLogger().warning("songs：" + e.getMessage());
        }
    }

    /** 1.17 以前加歌會留原檔。趁機用現在的轉法重轉一次，然後整個資料夾清掉，以後都不留。 */
    private void again() throws java.io.IOException {
        File dir = new File(getDataFolder(), "songs"), kept = new File(dir, ".original");
        File[] l = kept.listFiles(File::isFile);
        if (l == null) return;
        int done = 0;
        for (File f : l) {
            String bare = f.getName().replaceFirst("\\.[^.]*$", "");
            File box = new File(dir, bare + ".nbs"), set = new File(dir, bare + ".yml");
            // 後來自己換過音符盒檔的不要蓋掉
            if (f.getName().matches("(?i).*\\.(midi?|kar)") && f.length() < 4_000_000 && box.exists() && Math.abs(box.lastModified() - f.lastModified()) < 10_000) try {
                Midi.Made m = Midi.convert(java.nio.file.Files.readAllBytes(f.toPath()));
                File fresh = new File(dir, bare + ".nbs.new");
                java.nio.file.Files.write(fresh.toPath(), m.nbs());
                java.nio.file.Files.move(fresh.toPath(), box.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                if (set.exists()) java.nio.file.Files.writeString(set.toPath(), java.nio.file.Files.readString(set.toPath()).replaceFirst("(?m)^lead:.*$", "lead: " + (m.lead().isEmpty() ? "\"\"" : m.lead())));
                done++;
            } catch (RuntimeException e) {
                getLogger().warning("songs/" + box.getName() + " 照舊｜left as it was: " + e.getMessage());
            }
            java.nio.file.Files.deleteIfExists(f.toPath());
        }
        String[] left = kept.list();
        if (left != null && left.length == 0) java.nio.file.Files.delete(kept.toPath());
        if (done > 0) getLogger().info("用新的轉法重轉了 " + done + " 首加過的歌｜converted " + done + " added songs again");
    }

    private void read() {
        for (String f : List.of("config.yml", "advanced.yml", "talk.yml")) updates.sync(f);
        // 1.19 以前全部寫在 models.yml
        packs.move("models.yml", y -> y, t -> "", MODELS, "models/custom.yml", (k, a, b) -> false);
        packs.ship(MODELS);
        packs.ship(EVENTS);
        songs();
        updates.report();
        reloadConfig();
        advanced = new YamlConfiguration();
        try {
            advanced.load(new File(getDataFolder(), "advanced.yml"));
        } catch (Exception e) {
            getLogger().warning("advanced.yml 看不懂，這次先用預設值｜not valid, using defaults: " + e.getMessage());
            advanced = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("advanced.yml"), StandardCharsets.UTF_8));
        }
        Text.load(getConfig().getString("language"), advanced.getConfigurationSection("messages"));
        fantasy = getConfig().getBoolean("fantasy", false);
        never = new java.util.HashSet<>(getConfig().getStringList("never"));
        library = new Library(this);
        library.load();
        getLogger().info("事件 " + library.kinds.size() + " 種、變化 " + total() + " 種｜" + library.kinds.size() + " events, " + total() + " variants");
    }

    int total() {
        int n = 0;
        for (Kind k : library.kinds.values()) n += Math.max(1, k.variants().size());
        return n;
    }

    YamlConfiguration advanced() { return advanced; }

    org.bukkit.configuration.file.FileConfiguration settings() { return getConfig(); }

    boolean muted(Player p) { return memory.muted.contains(p.getUniqueId()); }

    void later(int ticks, Runnable r) { if (isEnabled()) Bukkit.getScheduler().runTaskLater(this, r, ticks); }

    /** 看得到的玩家。旁觀和隱形的人不該被小鳥出賣。 */
    static boolean shown(Player p) { return p.getGameMode() != GameMode.SPECTATOR && !p.isDead() && !p.hasPotionEffect(PotionEffectType.INVISIBILITY) && !p.isInvisible() && p.getMetadata("vanished").stream().noneMatch(m -> m.asBoolean()); }

    boolean allowed(World w) {
        List<String> l = getConfig().getStringList("worlds");
        if (!l.isEmpty()) return l.contains(w.getName());
        return w.getEnvironment() == World.Environment.NORMAL || w.getEnvironment() != World.Environment.CUSTOM && getConfig().getBoolean("nether-and-end", true);
    }

    /** config.yml 的 never 清單可以關掉單一事件。 */
    double weight(Kind k) { return off(k) || !fantasy && k.fantasy ? 0 : k.weight; }

    /** 被關掉的。只是不會自己出現，指令和箱子還是叫得出來。 */
    boolean off(Kind k) { return never.contains(k.id); }

    /** 整個奇幻沒打開，所以不會出現。 */
    boolean asleep(Kind k) { return k.fantasy && !fantasy; }

    /** config.yml 裡 never 那一段，寫成一行或一項一行都認得。 */
    private static final java.util.regex.Pattern NEVER = java.util.regex.Pattern.compile("(?m)^never:[ \\t]*(?:\\[[^\\]]*\\][^\\r\\n]*|[^\\r\\n]*)(?:\\r?\\n[ \\t]*-[ \\t][^\\r\\n]*)*");

    /** 開或關一種事件，寫回 config.yml，只動 never。寫不進去就什麼都不變。 */
    boolean turn(Kind k, boolean on) {
        File f = new File(getDataFolder(), "config.yml");
        List<String> l;
        try {
            String t = java.nio.file.Files.readString(f.toPath());
            YamlConfiguration y = new YamlConfiguration();
            y.loadFromString(t);
            l = new ArrayList<>(new java.util.LinkedHashSet<>(y.getStringList("never")));
            boolean there = l.contains(k.id);
            if (on) l.remove(k.id);
            else if (!there) l.add(k.id);
            String line = "never: [" + String.join(", ", l) + "]";
            java.util.regex.Matcher m = NEVER.matcher(t);
            if (there == on) t = m.find() ? m.replaceFirst(java.util.regex.Matcher.quoteReplacement(line)) : t + (t.endsWith("\n") ? "" : "\n") + line + "\n";
            // 寫之前先讀讀看，免得把別人的寫法弄壞
            y.loadFromString(t);
            if (!y.getStringList("never").equals(l)) throw new java.io.IOException("never");
            if (there == on) java.nio.file.Files.writeString(f.toPath(), t);
        } catch (java.io.IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            getLogger().warning("config.yml：" + e.getMessage());
            return false;
        }
        getConfig().set("never", l);
        never = new java.util.HashSet<>(l);
        if (!on) {
            director.drop(k);
            for (Show s : shows) if (s.pick.kind().id.equals(k.id)) s.leave();
        }
        return true;
    }

    /** /event off、/event on。代號或中文名字都可以，只寫一部分也行。 */
    private void turn(CommandSender s, String[] a, boolean on) {
        if (a.length < 2) {
            List<Kind> l = library.kinds.values().stream().filter(this::off).toList();
            Text.send(s, l.isEmpty() ? "off-none" : "off-list", l.size());
            for (Kind k : l) pick(s, k, true);
            return;
        }
        String w = String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length)).toLowerCase(Locale.ROOT);
        Kind k = library.kinds.get(w);
        if (k == null) {
            List<Kind> l = library.kinds.values().stream().filter(x -> x.id.contains(w) || Text.pick(x.name).toLowerCase(Locale.ROOT).contains(w)).toList();
            List<Kind> same = l.stream().filter(x -> Text.pick(x.name).equalsIgnoreCase(w)).toList();
            if (same.size() == 1) l = same;
            if (l.isEmpty()) {
                Text.send(s, "menu-none", w);
                return;
            }
            if (l.size() > 1) {
                Text.send(s, "off-many", l.size());
                for (Kind x : l.subList(0, Math.min(8, l.size()))) pick(s, x, on);
                return;
            }
            k = l.get(0);
        }
        String name = Text.pick(k.name);
        boolean same = off(k) != on;
        // 本來就是也寫一次，檔案可能被手動改過還沒重讀
        if (!turn(k, on)) Text.send(s, "fantasy-failed");
        else if (same) Text.send(s, on ? "on-already" : "off-already", name);
        else Text.send(s, on ? "on-done" : "off-done", name, k.id);
        if (on && asleep(k)) Text.send(s, "on-fantasy");
    }

    /** 一行一種，點了就把指令填好。 */
    private static void pick(CommandSender s, Kind k, boolean on) {
        String c = "/event " + (on ? "on " : "off ") + k.id;
        TextComponent t = new TextComponent(TextComponent.fromLegacyText("§b" + c + "§7　" + Text.pick(k.name)));
        t.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, c));
        if (s instanceof Player p) p.spigot().sendMessage(t);
        else s.sendMessage(t.toLegacyText());
    }

    /** 奇幻世界的事件會不會自己出現。關著也能用 come 叫。 */
    private boolean fantasy;

    /** 開關奇幻世界的事件，寫回 config.yml，只動那一行。 */
    private void fantasy(CommandSender s) {
        File f = new File(getDataFolder(), "config.yml");
        boolean on = !fantasy;
        try {
            String t = java.nio.file.Files.readString(f.toPath());
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^fantasy:[^\\r\\n]*").matcher(t);
            java.nio.file.Files.writeString(f.toPath(), m.find() ? m.replaceFirst("fantasy: " + on) : t + (t.endsWith("\n") ? "" : "\n") + "fantasy: " + on + "\n");
        } catch (java.io.IOException e) {
            getLogger().warning("config.yml：" + e.getMessage());
            Text.send(s, "fantasy-failed");
            return;
        }
        reload();
        Text.send(s, fantasy ? "fantasy-on" : "fantasy-off");
    }

    private java.util.Set<String> never = java.util.Set.of();

    // ==================== API ====================

    public List<Happening> recent() {
        memory.forget();
        return List.copyOf(memory.past);
    }

    public String gossip(Location from) { return talk.line(from, null); }

    // ==================== 開始和結束 ====================

    private void often() {
        if (Bukkit.getOnlinePlayers().isEmpty()) return;
        try {
            director.check();
            stages.check();
            if (++beat % 9 == 0) for (Player p : Bukkit.getOnlinePlayers()) if (rng.nextInt(3) == 0) talk.chat(p);
        } catch (RuntimeException | LinkageError e) {
            getLogger().log(Level.WARNING, "出錯了，請把這段貼給作者｜Please report this", e);
        }
        if (beat % 30 == 0) memory.save(false);
    }

    private int parts() {
        int n = 0;
        for (Show s : shows) n += s.parts();
        return n;
    }

    /** 讓一件事在這個玩家附近發生。forced 是管理員叫的，不管上限。沒地方就是 null。 */
    Show begin(Kind.Pick p, Player who, boolean forced) {
        Kind k = p.kind();
        if (!k.belongs(who.getWorld())) return null;
        // 駐唱的是說好每晚來的，不跟別的事搶名額
        if (!forced && !k.type.equals("stage")) {
            if (k.musical() && stages.tonight(who.getLocation(), 110)) return null;
            if (shows.stream().filter(s -> !(s instanceof Stage)).count() >= advanced.getInt("most-at-once", 6) || shows.stream().filter(s -> !(s instanceof Stage)).mapToInt(Show::parts).sum() > advanced.getInt("most-pieces", 160)) return null;
            for (Show s : shows) {
                if (k.size.equals("weather") && s.pick.kind().size.equals("weather") && s.world == who.getWorld() && Show.flat(s.center, who.getLocation()) < 200) return null;
                // 附近已經有人在奏了
                if (k.musical() && (s.song() != null || s instanceof Stage) && s.world == who.getWorld() && Show.flat(s.center, who.getLocation()) < 110) return null;
                if (k.size.equals("big") && s.pick.kind().size.equals("big")) return null;
                if (s.world == who.getWorld() && Show.flat(s.center, who.getLocation()) < 110 && (s.pick.kind().id.equals(k.id) || s.pick.kind().size.equals("sound") && k.size.equals("sound"))) return null;
            }
        }
        List<String> seen = new ArrayList<>();
        for (Player o : who.getWorld().getPlayers()) if (shown(o) && Show.flat(o.getLocation(), who.getLocation()) < 70) seen.add(o.getName());
        Happening h = new Happening(k.id, p.variant, Text.pick(k.name), who.getLocation(), Kind.clock(who.getWorld()), List.copyOf(seen));
        HappeningEvent e = new HappeningEvent(h);
        Bukkit.getPluginManager().callEvent(e);
        if (e.isCancelled()) return null;
        Show s;
        try {
            Stand from = director.stand(who, k.type, forced);
            Ground.level(from.at().getY());
            Ground.isle(from.moving() ? null : from.at());
            s = Show.open(this, p, from);
        } catch (RuntimeException | LinkageError x) {
            getLogger().log(Level.WARNING, k.id + " " + p.variant + " 開不了場｜could not start", x);
            // 生到一半才壞的，馬上清掉
            for (Entity q : who.getWorld().getNearbyEntities(who.getLocation(), 140, 200, 140)) if (stray(q)) q.remove();
            return null;
        } finally {
            Ground.isle(null);
        }
        // 駐唱的來了，附近路過的樂手就收工
        if (s instanceof Stage) for (Show o : shows) if (o != s && o.song() != null && !(o instanceof Stage) && o.world == s.world && Show.flat(o.center, s.center) < 110) o.leave();
        if (s == null) return null;
        shows.add(s);
        director.did(k);
        if (!k.lines(p.variant, "tell").isEmpty()) {
            memory.add(new Happening(h.id(), h.variant(), h.name(), s.trace(), h.time(), h.seenBy()));
            follow(p, who.getWorld());
        }
        if (ticking == null) ticking = Bukkit.getScheduler().runTaskTimer(this, this::tick, 2, 2);
        later((int) Math.max(40, p.num("notice", 160, rng)), () -> { if (shows.contains(s)) talk.live(s); });
        return s;
    }

    /** 排好後續：「事件 幾天後 機率」。 */
    void follow(Kind.Pick p, World w) {
        for (String s : p.kind().then(p.variant)) try {
            String[] a = s.trim().split("\\s+");
            if (rng.nextInt(100) < Integer.parseInt(a[2])) memory.add(new Memory.Later(a[0], w.getName(), Kind.clock(w) / 24000 + Integer.parseInt(a[1])));
        } catch (RuntimeException e) {
            getLogger().warning(p.kind().id + " then 看不懂｜not valid: " + s);
        }
    }

    private void tick() {
        chat.tick();
        for (Show s : new ArrayList<>(shows)) {
            boolean stay = false;
            try {
                stay = s.tick();
            } catch (RuntimeException | LinkageError e) {
                getLogger().log(Level.WARNING, s.pick.kind().id + " " + s.pick.variant + " 出錯，先收掉｜removed after an error", e);
            }
            if (!stay) {
                s.end();
                shows.remove(s);
            }
        }
        if (shows.isEmpty() && ticking != null) {
            ticking.cancel();
            ticking = null;
            chat.clear();
        }
    }

    /** 全部慢慢淡掉。clear 是馬上收，關機和重新讀取用。 */
    void fade() { for (Show s : shows) s.leave(); }

    void clear() {
        for (Show s : shows) s.end();
        shows.clear();
        chat.clear();
        if (ticking != null) ticking.cancel();
        ticking = null;
    }

    private void stop() {
        if (touring != null) touring.cancel();
        touring = null;
    }

    /** 有我們的標記，卻不屬於任何一件正在發生的事。 */
    boolean stray(Entity e) {
        if (!e.getScoreboardTags().contains(Show.TAG)) return false;
        for (Show s : shows) if (s.owns(e)) return false;
        return !chat.owns(e);
    }

    // ==================== 事件 ====================

    @EventHandler
    public void load(EntitiesLoadEvent e) { for (Entity x : e.getEntities()) if (stray(x)) x.remove(); }

    /** 撿起別人留下的東西，右鍵或打都可以。 */
    @EventHandler(ignoreCancelled = true)
    public void take(PlayerInteractEntityEvent e) { if (take(e.getPlayer(), e.getRightClicked(), e.getHand() == EquipmentSlot.HAND)) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true)
    public void take(org.bukkit.event.entity.EntityDamageByEntityEvent e) { if (e.getDamager() instanceof Player p && take(p, e.getEntity(), true)) e.setCancelled(true); }

    private boolean take(Player p, Entity e, boolean main) {
        if (!(e instanceof org.bukkit.entity.Interaction)) return false;
        for (Show s : shows) if (s instanceof Still t && t.owns(e)) {
            if (main && p.getGameMode() != GameMode.SPECTATOR) t.take(p);
            return true;
        }
        return false;
    }

    /** 揮拳打到路上的人：不演了，走掉。只看揮手的方向，不用放看不見的實體去擋人。 */
    @EventHandler
    public void swing(org.bukkit.event.player.PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        if (shows.isEmpty() || p.getGameMode() == GameMode.SPECTATOR || spots.busy(p)) return;
        org.bukkit.Location eye = p.getEyeLocation();
        for (Show s : new ArrayList<>(shows)) {
            if (s.world != p.getWorld()) continue;
            double d = s.aimed(eye.toVector(), eye.getDirection(), 4);
            if (d < 0 || d > 0.01 && p.getWorld().rayTraceBlocks(eye, eye.getDirection(), d, org.bukkit.FluidCollisionMode.NEVER, true) != null) continue;
            if (s.scold(p)) return;
        }
    }

    /** 不管對方有沒有取消這次點擊都聽，因為我們只是跟著講一句話。 */
    @EventHandler(priority = EventPriority.MONITOR)
    public void click(PlayerInteractEntityEvent e) { if (e.getHand() == EquipmentSlot.HAND) talk.clicked(e.getPlayer(), e.getRightClicked()); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (p.hasPermission("event.admin")) later(60, () -> { if (p.isOnline()) auto.greet(p); });
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        director.forget(e.getPlayer().getUniqueId());
        talk.forget(e.getPlayer().getUniqueId());
        self.forget(e.getPlayer().getUniqueId());
    }

    // ==================== 指令 ====================

    static final List<String> SIZES = List.of("big", "road", "small", "sound", "weather", "later");
    private static final List<String> EVERYONE = List.of("help", "sound"), ADMIN = List.of("menu", "list", "come", "song", "stage", "tour", "today", "recent", "clear", "status", "off", "on", "fantasy", "reload", "update");

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String what = a.length == 0 ? "help" : a[0].toLowerCase(Locale.ROOT);
        boolean admin = s.hasPermission("event.admin");
        if (ADMIN.contains(what) && !admin) {
            Text.send(s, "no-permission");
            return true;
        }
        Player p = s instanceof Player x ? x : null;
        if (p == null && List.of("sound", "come", "stage", "tour", "today", "menu", "items").contains(what)) {
            Text.send(s, "players-only");
            return true;
        }
        switch (what) {
            case "sound" -> Text.send(s, memory.mute(p.getUniqueId()) ? "sound-off" : "sound-on");
            case "list" -> {
                Text.send(s, "list", library.kinds.size(), total());
                for (String size : SIZES) {
                    List<String> l = new ArrayList<>();
                    for (Kind k : library.kinds.values()) if (k.size.equals(size)) l.add((off(k) ? "§8§m" : k.absurd ? "§d" : "§f") + Text.pick(k.name) + "§r§8 " + k.id);
                    if (!l.isEmpty()) s.sendMessage("§e" + Text.say("size-" + size) + "§7" + Text.colon() + String.join("§7" + Text.comma(), l));
                }
            }
            case "menu", "items" -> {
                if (!admin) Text.send(s, "no-permission");
                else if (a.length > 1) new Menu(this).search(p, String.join(" ", java.util.Arrays.copyOfRange(a, 1, a.length)));
                else new Menu(this).open(p);
            }
            case "come" -> come(p, a);
            case "song" -> jukebox.run(s, p, a);
            case "stage" -> stages.run(p, a);
            case "tour" -> tour(p, a);
            case "today" -> {
                List<Director.Due> l = director.today(p.getWorld());
                Text.send(s, "today", l.size());
                for (Director.Due d : l) s.sendMessage("§7- " + clock(d.at() % 24000) + " " + Text.pick(d.kind().name));
            }
            case "recent" -> {
                memory.forget();
                Text.send(s, "recent", memory.past.size());
                for (Happening h : memory.past) s.sendMessage("§7- " + clock(h.time() % 24000) + " " + h.name() + " §8" + h.where().getBlockX() + " " + h.where().getBlockZ() + " " + String.join(" ", h.seenBy()));
            }
            case "clear" -> {
                int n = shows.size();
                stop();
                fade();
                Text.send(s, "cleared", n);
            }
            case "status" -> {
                Text.send(s, "status", shows.size(), parts());
                for (Show x : shows) s.sendMessage("§7- " + Text.pick(x.pick.kind().name) + " §8" + x.pick.variant + " " + x.center.getBlockX() + " " + x.center.getBlockY() + " " + x.center.getBlockZ() + " (" + x.parts() + ")");
            }
            case "reload" -> {
                reload();
                Text.send(s, "reloaded", library.kinds.size(), total());
            }
            case "off" -> turn(s, a, false);
            case "on" -> turn(s, a, true);
            case "fantasy" -> fantasy(s);
            case "update" -> auto.all(s, a);
            default -> {
                for (String k : EVERYONE) help(s, k);
                if (admin) for (String k : ADMIN) help(s, k);
                page(s);
            }
        }
        return true;
    }

    void reload() {
        Chest.closeAll();
        stop();
        clear();
        read();
        director.replan();
        stages.load();
    }

    private static String clock(long t) { return String.format(Locale.ROOT, "%02d:%02d", (t / 1000 + 6) % 24, t % 1000 * 60 / 1000); }

    private static final String PAGE = "https://github.com/laqian2/RandomEvents";

    /** 最後一行：點了打開 GitHub 頁面。後台不能點，直接印網址。 */
    private static void page(CommandSender s) {
        if (!(s instanceof Player p)) {
            s.sendMessage(PAGE);
            return;
        }
        TextComponent t = new TextComponent(TextComponent.fromLegacyText("§b§nGitHub§r §7" + Text.say("help-github")));
        t.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, PAGE));
        p.spigot().sendMessage(t);
    }

    private void help(CommandSender s, String k) {
        TextComponent t = new TextComponent(TextComponent.fromLegacyText("§e/event " + k + " §7" + Text.say("help-" + k)));
        t.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/event " + k));
        if (s instanceof Player p) p.spigot().sendMessage(t);
        else s.sendMessage(t.toLegacyText());
    }

    void come(Player p, String[] a) {
        List<Kind> all = new ArrayList<>(library.kinds.values());
        all.removeIf(x -> !x.belongs(p.getWorld()));
        Kind k = a.length > 1 ? library.kinds.get(a[1].toLowerCase(Locale.ROOT)) : all.isEmpty() ? null : all.get(rng.nextInt(all.size()));
        if (k == null || a.length > 2 && !k.variants().contains(a[2])) {
            Text.send(p, "no-such");
            return;
        }
        Show s = begin(k.pick(a.length > 2 ? a[2] : null, rng), p, true);
        if (!k.belongs(p.getWorld())) Text.send(p, k.needs("nether") ? "only-nether" : k.needs("end") ? "only-end" : "only-overworld", Text.pick(k.name));
        else if (s == null) Text.send(p, "no-place", Text.pick(k.name));
        else Text.send(p, "come", Text.pick(k.name), s.pick.variant);
    }

    /** 一個接一個全部演一遍，給管理員驗收用。 */
    private void tour(Player p, String[] a) {
        stop();
        List<Kind> l = new ArrayList<>(library.kinds.values());
        l.removeIf(k -> !k.belongs(p.getWorld()));
        if (a.length > 1) l.removeIf(k -> !k.size.equals(a[1]));
        int gap = Math.max(100, advanced.getInt("tour-seconds", 18) * 20);
        Text.send(p, "tour", l.size());
        touring = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (l.isEmpty() || !p.isOnline()) {
                stop();
                if (p.isOnline()) Text.send(p, "tour-done");
                return;
            }
            fade();
            come(p, new String[]{"come", l.remove(0).id});
        }, 1, gap);
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        Set<String> out = new HashSet<>();
        boolean admin = s.hasPermission("event.admin");
        if (a.length == 1) {
            out.addAll(EVERYONE);
            if (admin) out.addAll(ADMIN);
        } else if (admin && a[0].equalsIgnoreCase("come")) {
            if (a.length == 2) out.addAll(library.kinds.keySet());
            else if (a.length == 3 && library.kinds.containsKey(a[1].toLowerCase(Locale.ROOT))) out.addAll(library.kinds.get(a[1].toLowerCase(Locale.ROOT)).variants());
        } else if (admin && a.length == 2 && (a[0].equalsIgnoreCase("off") || a[0].equalsIgnoreCase("on"))) {
            for (Kind k : library.kinds.values()) if (off(k) == a[0].equalsIgnoreCase("on")) out.add(k.id);
        } else if (admin && a[0].equalsIgnoreCase("song")) out.addAll(jukebox.complete(a));
        else if (admin && a[0].equalsIgnoreCase("stage") && a.length == 2) out.addAll(List.of("pick", "come", "skip", "remove"));
        else if (admin && a[0].equalsIgnoreCase("tour") && a.length == 2) out.addAll(List.of("big", "road", "small", "sound", "weather", "later"));
        String typed = a[a.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter(x -> x.startsWith(typed)).sorted().toList();
    }
}
