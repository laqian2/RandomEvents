package me.qian2.events;

import me.qian2.shared.Text;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 右鍵路上的人，他會回一句，讓人知道他只是路過。
 * 路上的人只是畫面，空手右鍵時伺服器收不到，所以準心對到人的那一刻，才在準心前面放一小塊只有他點得到的範圍，移開就收。
 */
final class Chat implements Listener {
    private static final double REACH = 3.2;
    private static final float SIZE = 0.6f;
    private final EventsPlugin plugin;
    private final Map<UUID, Interaction> pads = new HashMap<>();
    private final Map<UUID, Long> last = new HashMap<>();
    private int age;

    Chat(EventsPlugin plugin) { this.plugin = plugin; }

    /** 有事情在發生時才會叫到，兩刻一次。 */
    void tick() {
        if (++age % 5 == 0) point();
        if (age % 2 != 0) return;
        for (Iterator<Map.Entry<UUID, Interaction>> i = pads.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Interaction> e = i.next();
            Player p = plugin.getServer().getPlayer(e.getKey());
            Location at = p == null || !e.getValue().isValid() ? null : spot(p);
            if (at != null && at.getWorld() == e.getValue().getWorld()) e.getValue().teleport(at);
            else {
                e.getValue().remove();
                i.remove();
            }
        }
        for (Show s : plugin.shows) {
            if (!s.talks()) continue;
            for (Player p : s.world.getPlayers()) {
                if (pads.containsKey(p.getUniqueId()) || p.getLocation().distanceSquared(s.center) > 48 * 48) continue;
                Location at = spot(p);
                if (at == null) continue;
                pads.put(p.getUniqueId(), p.getWorld().spawn(at, Interaction.class, x -> {
                    x.setPersistent(false);
                    x.setVisibleByDefault(false);
                    x.addScoreboardTag(Show.TAG);
                    x.setInteractionWidth(SIZE);
                    x.setInteractionHeight(SIZE);
                }));
                p.showEntity(plugin, pads.get(p.getUniqueId()));
            }
        }
    }

    /** 準心對到可以撿的東西，快捷欄上面說右鍵會怎樣。沒有那種東西在場就不用看。 */
    private void point() {
        for (Show s : plugin.shows) {
            if (!(s instanceof Still t) || !t.takeable() || !plugin.getConfig().getBoolean("hints", true)) continue;
            for (Player p : s.world.getPlayers())
                if (p.getGameMode() != GameMode.SPECTATOR && p.getLocation().distanceSquared(s.center) < 64 && t.aimed(p))
                    p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, new net.md_5.bungee.api.chat.TextComponent(net.md_5.bungee.api.chat.TextComponent.fromLegacyText("§7" + Text.say("hint-take"))));
        }
    }

    /** 兩手都空著、準心對著路人、後面也不是箱子或門，才需要那塊範圍。 */
    private Location spot(Player p) {
        if (p.getGameMode() == GameMode.SPECTATOR || !p.getInventory().getItemInMainHand().getType().isAir() || !p.getInventory().getItemInOffHand().getType().isAir()) return null;
        double[] d = new double[1];
        if (facing(p, d) == null) return null;
        Location eye = p.getEyeLocation();
        Block b = p.getTargetBlockExact(5);
        if (b != null && b.getType().isInteractable()) return null;
        return eye.clone().add(eye.getDirection().multiply(Math.max(0.6, d[0]))).subtract(0, SIZE / 2, 0);
    }

    /** 準心先碰到的那個路人，中間隔著牆就不算。 */
    private Show facing(Player p, double[] away) {
        Location eye = p.getEyeLocation();
        Vector from = eye.toVector(), look = eye.getDirection();
        Show best = null;
        double least = REACH;
        for (Show s : plugin.shows) {
            if (s.world != p.getWorld() || !s.talks()) continue;
            double d = s.aimed(from, look, REACH);
            if (d < 0 || d >= least) continue;
            least = d;
            best = s;
        }
        if (best == null) return null;
        RayTraceResult wall = least > 0.01 ? p.getWorld().rayTraceBlocks(eye, look, least, FluidCollisionMode.NEVER, true) : null;
        away[0] = least;
        return wall == null ? best : null;
    }

    private void ask(Player p) {
        if (p.getGameMode() == GameMode.SPECTATOR) return;
        Show s = facing(p, new double[1]);
        if (s == null) return;
        long now = System.currentTimeMillis();
        if (now - last.getOrDefault(p.getUniqueId(), 0L) < 2500) return;
        last.put(p.getUniqueId(), now);
        s.answer(p);
    }

    @EventHandler
    public void touch(PlayerInteractEntityEvent e) {
        if (!pads.isEmpty() && e.getHand() == EquipmentSlot.HAND && e.getRightClicked().equals(pads.get(e.getPlayer().getUniqueId()))) ask(e.getPlayer());
    }

    /** 手上有東西時伺服器自己收得到。拿著方塊是要蓋東西，不理他。 */
    @EventHandler
    public void use(PlayerInteractEvent e) {
        if (plugin.shows.isEmpty() || e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getItem() != null && !e.getItem().getType().isBlock()) ask(e.getPlayer());
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        last.remove(e.getPlayer().getUniqueId());
        Interaction i = pads.remove(e.getPlayer().getUniqueId());
        if (i != null) i.remove();
    }

    boolean owns(org.bukkit.entity.Entity e) { return pads.containsValue(e); }

    void clear() {
        pads.values().forEach(Interaction::remove);
        pads.clear();
    }
}
