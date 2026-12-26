package me.qian2.events;

import me.qian2.shared.Text;
import me.qian2.events.api.Happening;
import me.qian2.shared.Hush;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 讓其他插件的人物聊到最近發生的事。只認對方掛在人物身上的標記，然後幫他多講一句，
 * 不改對方的任何東西，所以商團、奇遇、釣魚不用更新，沒裝也沒差。
 */
final class Talk {
    private final EventsPlugin plugin;
    private final Map<UUID, Long> quiet = new HashMap<>();
    private final Map<UUID, Set<String>> told = new HashMap<>();

    /** 還沒用過的接話，用完才重來。 */
    private final List<String> unused = new ArrayList<>();

    Talk(EventsPlugin plugin) { this.plugin = plugin; }

    void forget(UUID id) { quiet.remove(id); }

    private boolean on() { return plugin.getConfig().getBoolean("npc-talk", true); }

    /** 這個是會聊天的人物嗎。原版村民一律不碰，除了裝了釣魚插件時的漁夫。 */
    private boolean speaks(Entity e) {
        if (!(e instanceof LivingEntity) || e instanceof Player) return false;
        Set<String> tags = e.getScoreboardTags();
        for (String t : plugin.advanced().getStringList("talk.tags")) if (tags.contains(t)) return e instanceof AbstractVillager || e.getCustomName() != null;
        return e instanceof Villager v && v.getProfession() == Villager.Profession.FISHERMAN && plugin.getServer().getPluginManager().isPluginEnabled("RandomFishing");
    }

    private String name(Entity e) {
        String n = e.getCustomName();
        if (n != null && !ChatColor.stripColor(n).isBlank()) return ChatColor.stripColor(n).trim();
        return Text.say(e.getScoreboardTags().contains("random_caravan") ? "npc-merchant" : e instanceof Villager v && v.getProfession() == Villager.Profession.FISHERMAN ? "npc-fisher" : "npc-stranger");
    }

    /** 右鍵人物之後，等他把自己的話講完，再聊一句。 */
    void clicked(Player p, Entity e) {
        long now = System.currentTimeMillis();
        if (!on() || plugin.memory.past.isEmpty() || now < quiet.getOrDefault(p.getUniqueId(), 0L) || !speaks(e)) return;
        if (plugin.rng.nextInt(100) >= plugin.advanced().getInt("talk.chance", 30)) return;
        hush(e.getLocation());
        plugin.later(36, () -> { if (p.isOnline() && e.isValid() && p.getWorld() == e.getWorld() && p.getLocation().distanceSquared(e.getLocation()) < 256) tell(e, p); });
    }

    private long gap() { return plugin.advanced().getLong("talk.gap-seconds", 15); }

    /** 別的插件的人物剛聊過。 */
    private boolean taken(Location at) { return Hush.busy(plugin, at, gap()); }

    private void tell(Entity e, Player p) {
        // 他或旁邊的人剛自己聊過，就等下一次
        if (taken(e.getLocation())) {
            quiet.put(p.getUniqueId(), System.currentTimeMillis() + gap() * 1000);
            return;
        }
        String s = line(e.getLocation(), p);
        if (s != null) say(e, s);
    }

    private void say(Entity e, String s) {
        Hush.spoke(plugin, e.getLocation());
        String who = name(e), out = e.getScoreboardTags().contains("random_caravan") ? "§f<" + who + ">§7 " + s : "§f" + who + "§7" + Text.colon() + s;
        for (Player o : hearers(e.getLocation())) o.sendMessage(out);
    }

    /** 16 格內的人都聽得到。 */
    private static List<Player> hearers(Location at) { return at.getWorld().getPlayers().stream().filter(o -> o.getLocation().distanceSquared(at) < 256).toList(); }

    /** 旁邊的人也聽到了，所以大家一起安靜一陣子。 */
    private void hush(Location at) {
        long until = System.currentTimeMillis() + plugin.advanced().getLong("talk.quiet-seconds", 120) * 1000;
        for (Player o : hearers(at)) quiet.merge(o.getUniqueId(), until, Math::max);
    }

    private List<Entity> speakers(Location at, double r) {
        List<Entity> l = new ArrayList<>();
        for (Entity e : at.getWorld().getNearbyEntities(at, r, 8, r)) if (speaks(e)) l.add(e);
        Collections.shuffle(l, plugin.rng);
        return l;
    }

    /** 正在發生的時候，旁邊的人也會抬頭說一句。 */
    void live(Show s) {
        List<String> see = s.pick.kind().lines(s.pick.variant, "see");
        if (!on() || see.isEmpty()) return;
        for (Player p : s.near(60)) {
            List<Entity> l = speakers(p.getLocation(), 14);
            if (l.isEmpty()) continue;
            // 正在聽別人講話，晚幾秒再說
            if (Hush.busy(plugin, p.getLocation(), 4)) {
                plugin.later(90, () -> { if (plugin.shows.contains(s)) live(s); });
                return;
            }
            say(l.get(0), Text.pick(see.get(plugin.rng.nextInt(see.size()))));
            quiet.put(p.getUniqueId(), System.currentTimeMillis() + 20_000);
            return;
        }
    }

    /** 營地裡的人彼此聊。 */
    void chat(Player p) {
        if (!on() || plugin.memory.past.isEmpty() || System.currentTimeMillis() < quiet.getOrDefault(p.getUniqueId(), 0L)) return;
        List<Entity> l = speakers(p.getLocation(), 12);
        if (l.size() < 2 || taken(p.getLocation())) return;
        String s = line(l.get(0).getLocation(), p);
        if (s == null) return;
        hush(l.get(0).getLocation());
        say(l.get(0), s);
        List<String> r = plugin.library.talk.getStringList("replies");
        Entity other = l.get(1);
        if (r.isEmpty() || plugin.rng.nextInt(100) >= plugin.advanced().getInt("talk.reply-chance", 60)) return;
        unused.retainAll(r);
        if (unused.isEmpty()) unused.addAll(r);
        String back = unused.remove(plugin.rng.nextInt(unused.size()));
        plugin.later(50, () -> { if (other.isValid()) say(other, Text.pick(back)); });
    }

    /** 挑一件這個人還沒聽過的事。to 是 null 就不管聽過沒。 */
    String line(Location from, Player to) {
        plugin.memory.forget();
        Set<String> heard = to == null ? Set.of() : told.computeIfAbsent(to.getUniqueId(), k -> new HashSet<>());
        List<Happening> l = new ArrayList<>();
        for (Happening h : plugin.memory.past) if ((h.where().getWorld() == from.getWorld() || !h.seenBy().isEmpty()) && !heard.contains(h.id() + h.time())) l.add(h);
        while (!l.isEmpty()) {
            // 越新的越容易被提起
            Happening h = l.remove((int) (Math.pow(plugin.rng.nextDouble(), 2) * l.size()));
            Kind k = plugin.library.kinds.get(h.id());
            if (k == null) continue;
            List<String> can = new ArrayList<>();
            for (String s : k.lines(h.variant(), h.seenBy().isEmpty() && !k.lines(h.variant(), "missed").isEmpty() ? "missed" : "tell")) can.add(s);
            if (can.isEmpty()) continue;
            boolean here = h.where().getWorld() == from.getWorld();
            if (here && Show.flat(from, h.where()) < 40 && can.stream().anyMatch(s -> !s.contains("{dir}"))) can.removeIf(s -> s.contains("{dir}"));
            if (!k.type.equals("sound") && plugin.rng.nextInt(4) == 0) can.addAll(plugin.library.talk.getStringList(h.seenBy().isEmpty() ? "missed" : "seen"));
            String who = h.seenBy().stream().filter(n -> to == null || !n.equals(to.getName())).findAny().orElse(null);
            if (who == null) can.removeIf(s -> s.contains("{who}"));
            if (can.isEmpty()) continue;
            // 講出來大家都聽得到，旁邊的人也算聽過
            if (to != null) {
                heard.add(h.id() + h.time());
                for (Player o : hearers(from)) told.computeIfAbsent(o.getUniqueId(), x -> new HashSet<>()).add(h.id() + h.time());
            }
            return Text.pick(can.get(plugin.rng.nextInt(can.size()))).replace("{who}", String.valueOf(who)).replace("{name}", h.name()).replace("{when}", when(h)).replace("{dir}", direction(from, h.where()));
        }
        return null;
    }

    private String when(Happening h) {
        long now = Kind.clock(h.where().getWorld()), ago = now - h.time();
        if (ago < 1500) return Text.say("when-now");
        String part = Kind.time(h.time() % 24000);
        // 半夜之後還算是「昨晚」
        long days = (now + 1500) / 24000 - (h.time() + 1500) / 24000;
        return Text.say(days == 0 ? "when-today-" + part : days == 1 ? "when-yesterday-" + part : "when-before");
    }

    private static String direction(Location from, Location to) {
        if (from.getWorld() != to.getWorld()) return Text.say(switch (to.getWorld().getEnvironment()) { case NETHER -> "dir-nether"; case THE_END -> "dir-end"; default -> "dir-over"; });
        if (Show.flat(from, to) < 40) return Text.say("dir-here");
        return Text.say("dir-" + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(to.getX() - from.getX(), -(to.getZ() - from.getZ()))) / 45), 8));
    }
}
