package me.qian2.events;

import me.qian2.shared.Text;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 管理員用點的指定每個樂手站哪裡。記號只有粒子，只給他自己看，離線或太久沒動就算了。 */
final class Spots implements Listener {
    /** 看得到就點得到，不用走過去。 */
    private static final double REACH = 40;

    private static final class Draft {
        final List<Location> at = new ArrayList<>();
        final List<Library.Player> band;
        /** 從主唱那裡走得到的地方，點第一個的時候算一次。 */
        Way way;
        int age, idle, tick = -100;
        String say;
        int until;

        Draft(List<Library.Player> band) { this.band = band; }
    }

    private final EventsPlugin plugin;
    private final Map<UUID, Draft> open = new HashMap<>();
    private org.bukkit.scheduler.BukkitTask clock;

    Spots(EventsPlugin plugin) { this.plugin = plugin; }

    /** 開始點，正在點的話就是不點了。 */
    void start(Player p) {
        if (open.remove(p.getUniqueId()) != null) {
            Text.send(p, "spots-off");
            return;
        }
        List<Library.Player> band = Stage.band(plugin, plugin.library.kinds.get(Stages.KIND), true);
        if (band.isEmpty()) {
            Text.send(p, "stage-no-way");
            return;
        }
        open.put(p.getUniqueId(), new Draft(band));
        if (clock == null) clock = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
        Text.send(p, "spots-how", band.size());
    }

    boolean busy(Player p) { return !open.isEmpty() && open.containsKey(p.getUniqueId()); }

    /** 有人在點的時候才跑。 */
    private void tick() {
        if (open.isEmpty()) {
            clock.cancel();
            clock = null;
            return;
        }
        for (UUID id : new ArrayList<>(open.keySet())) {
            Draft d = open.get(id);
            Player p = plugin.getServer().getPlayer(id);
            d.age++;
            if (p == null || ++d.idle > 20 * 180 || !d.at.isEmpty() && (d.at.get(0).getWorld() != p.getWorld() || d.at.get(0).distanceSquared(p.getLocation()) > 80 * 80)) {
                open.remove(id);
                if (p != null) Text.send(p, "spots-off");
                continue;
            }
            if (d.age % 10 != 1) continue;
            for (int i = 0; i < d.at.size(); i++) mark(p, d.at.get(i), i == 0);
            String t = d.say != null && d.age < d.until ? d.say : d.at.size() < d.band.size() ? Text.say("spots-next", d.at.size() + 1, role(d.band.get(d.at.size())), d.band.size()) : Text.say("spots-full");
            p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(TextComponent.fromLegacyText(t)));
        }
    }

    /** 主唱是金色加一道光，其他人是藍色的圈。 */
    private static void mark(Player p, Location l, boolean lead) {
        Particle.DustOptions c = new Particle.DustOptions(lead ? Color.fromRGB(0xFFC83D) : Color.fromRGB(0x5CD6E6), 1);
        for (int i = 0; i < 10; i++) p.spawnParticle(Particle.DUST, l.getX() + Math.cos(i * Math.PI / 5) * 0.42, l.getY() + 0.1, l.getZ() + Math.sin(i * Math.PI / 5) * 0.42, 1, 0, 0, 0, 0, c);
        if (lead) for (double y = 0.4; y < 2; y += 0.3) p.spawnParticle(Particle.DUST, l.getX(), l.getY() + y, l.getZ(), 1, 0, 0, 0, 0, c);
    }

    static String role(Library.Player who) {
        for (String s : who.plays()) for (String k : List.of("guitar", "harp", "bass", "flute", "basedrum", "trumpet", "xylophone", "pling", "didgeridoo", "chime")) if (s.equals(k)) return Text.say("role-" + k);
        return Text.say("role-other");
    }

    private void tell(Player p, Draft d, String key, Object... a) {
        d.say = Text.say(key, a);
        d.until = d.age + 50;
        d.age -= Math.floorMod(d.age, 10);
        d.tick = d.age;
    }

    /** 點到看著的那一格：沒點過就加，點過就拿掉。 */
    private void point(Player p, Draft d) {
        // 揮一次手可能會來兩次通知
        if (d.age - d.tick < 4 && d.age >= d.tick) return;
        d.tick = d.age;
        d.idle = 0;
        RayTraceResult hit = p.getWorld().rayTraceBlocks(p.getEyeLocation(), p.getEyeLocation().getDirection(), REACH, FluidCollisionMode.NEVER, true);
        if (hit == null || hit.getHitBlock() == null) return;
        Block b = hit.getHitBlock();
        double y = b.getBlockData() instanceof Stairs s && s.getHalf() == Bisected.Half.BOTTOM ? b.getY() + 0.5 : b.getBoundingBox().getMaxY();
        Location l = new Location(b.getWorld(), b.getX() + 0.5, y, b.getZ() + 0.5);
        for (int i = 0; i < d.at.size(); i++) if (Show.flat(d.at.get(i), l) < 0.5 && Math.abs(d.at.get(i).getY() - y) < 1.2) {
            d.at.remove(i);
            if (i == 0) d.way = d.at.isEmpty() ? null : new Way(d.at.get(0));
            tell(p, d, "spots-gone");
            return;
        }
        if (d.at.size() >= d.band.size()) return;
        Way way = d.at.isEmpty() ? new Way(l) : d.way;
        Way.Cell c = way.at(l.getX(), l.getY(), l.getZ());
        if (c == null) {
            tell(p, d, d.at.isEmpty() ? "spots-bad" : "spots-apart");
            return;
        }
        l.setY(c.feet());
        if (d.at.stream().anyMatch(o -> Show.flat(o, l) < 1.5)) {
            tell(p, d, "spots-close");
            return;
        }
        d.at.add(l);
        d.way = way;
        mark(p, l, d.at.size() == 1);
        d.until = 0;
        if (!d.band.get(d.at.size() - 1).plays().isEmpty()) p.playSound(p.getLocation(), "minecraft:block.note_block." + d.band.get(d.at.size() - 1).plays().get(0), 0.7f, 1);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void click(PlayerInteractEvent e) {
        if (!busy(e.getPlayer()) || e.getAction() == Action.PHYSICAL) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) point(e.getPlayer(), open.get(e.getPlayer().getUniqueId()));
    }

    /** 蹲下就是好了，全部的人都面向他現在站的地方。 */
    @EventHandler
    public void sneak(PlayerToggleSneakEvent e) {
        Player p = e.getPlayer();
        if (!e.isSneaking() || !busy(p)) return;
        Draft d = open.get(p.getUniqueId());
        if (d.at.isEmpty()) return;
        open.remove(p.getUniqueId());
        plugin.stages.put(p, d.at, d.way);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) { open.remove(e.getPlayer().getUniqueId()); }
}
