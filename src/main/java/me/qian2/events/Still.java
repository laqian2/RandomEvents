package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 放在地上的東西：有人來過的痕跡、掉下來的椅子、海市蜃樓。 */
final class Still extends Show {
    private final int until;
    private final double vanish;
    private final List<Noise.Puff> puffs = new ArrayList<>();
    private final Hums hums;
    private int leaving = -1;
    /** 可以撿的才有：點得到的範圍。撿走就沒了，只給第一個人。 */
    private Interaction touch;

    static Still find(EventsPlugin plugin, Kind.Pick p, Stand who) {
        World w = who.getWorld();
        Location me = who.getLocation();
        List<String> on = p.list("spots");
        double look = Math.toRadians(me.getYaw() + 90);
        for (int i = 0; i < 50; i++) {
            double a = p.yes("ahead") ? look + plugin.rng.nextDouble(-0.5, 0.5) : plugin.rng.nextDouble(Math.PI * 2), r = p.num("distance", 36, plugin.rng);
            double x = Math.floor(me.getX() + Math.cos(a) * r) + 0.5, z = Math.floor(me.getZ() + Math.sin(a) * r) + 0.5;
            if (!Ground.open(w, x, z, 3)) continue;
            int y = Ground.top(w, x, z, true);
            if (Math.abs(y - me.getY()) > 24 || !on.isEmpty() && !Kind.any(on, w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).getType().name().toLowerCase(Locale.ROOT)) || on.isEmpty() && w.getBlockAt((int) Math.floor(x), y, (int) Math.floor(z)).isLiquid()) continue;
            // 海市蜃樓本來就是憑空出現的，要看得到；其他的只能放在現在沒人看到的地方
            boolean seen = Ground.sees(who.getEyeLocation(), x, y + 1.6, z);
            if (p.num("vanish", 0, plugin.rng) > 0 || who.asked()) {
                if (!seen && i < 44) continue;
            } else if (!who.hides(x, y + 1, z, 2, p.num("view", 1.2, plugin.rng)) || !seen && who.moving() && i < 30) continue;
            Location l = new Location(w, x, y + 1, z);
            l.setYaw(plugin.rng.nextFloat() * 360);
            return new Still(plugin, p, l);
        }
        return null;
    }

    private Still(EventsPlugin plugin, Kind.Pick p, Location at) {
        super(plugin, p, at);
        until = (int) (num("minutes", 12) * 1200);
        vanish = num("vanish", 0);
        for (String s : p.list("particles")) puffs.add(Noise.Puff.of(s));
        hums = new Hums(40);
        for (String s : p.list("units")) {
            String[] part = s.split(" at "), w = part[0].trim().split("\\s+");
            Location l = at.clone();
            if (part.length > 1) {
                org.joml.Vector3f v = Model.vec(part[1]);
                l.add(v.x, v.y, v.z);
            }
            put(w[0], l, num("scale", 1) * (w.length > 1 ? Kind.range(w[1], rng) : 1), vanish > 0);
        }
        if (p.list("loot").isEmpty()) return;
        double wide = 0, tall = 0;
        for (Model.Puppet q : puppets) {
            wide = Math.max(wide, q.span() * 1.6);
            tall = Math.max(tall, q.tall());
        }
        // 太大的只留中間一塊，不要擋到人挖東西和放方塊
        String[] t = p.text("touch", "").trim().split("\\s+");
        float w = t.length == 2 ? Float.parseFloat(t[0]) : (float) Math.max(0.5, Math.min(1.5, wide)), h = t.length == 2 ? Float.parseFloat(t[1]) : (float) Math.max(0.4, Math.min(1.6, tall));
        touch = world.spawn(at, Interaction.class, e -> {
            e.setPersistent(false);
            e.addScoreboardTag(TAG);
            e.setInteractionWidth(w);
            e.setInteractionHeight(h);
            e.setResponsive(true);
        });
    }

    /** 「物品 幾個」，幾個可以寫 3~6。物品後面可以加 [屬性]。 */
    static ItemStack item(String s, java.util.Random rng) {
        int i = s.lastIndexOf(' ');
        ItemStack k = org.bukkit.Bukkit.getItemFactory().createItemStack("minecraft:" + s.substring(0, i).trim());
        k.setAmount((int) Math.max(1, Math.min(k.getMaxStackSize(), Math.round(Kind.range(s.substring(i + 1), rng)))));
        return k;
    }

    /** 撿走。先把點得到的範圍拿掉，兩個人同一刻點也只有一份。 */
    void take(Player p) {
        if (touch == null) return;
        loose();
        List<String> l = pick.list("loot");
        ItemStack got = item(l.get(rng.nextInt(l.size())), rng);
        for (ItemStack rest : p.getInventory().addItem(got).values()) world.dropItem(p.getLocation(), rest);
        world.playSound(center, org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.6f, 1);
        leave();
    }

    /** 還沒被撿走。 */
    boolean takeable() { return touch != null; }

    /** 準心對著它，而且手搆得到、中間沒隔著方塊。 */
    boolean aimed(Player p) {
        Location eye = p.getEyeLocation();
        var hit = touch.getBoundingBox().rayTrace(eye.toVector(), eye.getDirection(), 3.5);
        double d = hit == null ? -1 : hit.getHitPosition().distance(eye.toVector());
        return d >= 0 && (d < 0.01 || world.rayTraceBlocks(eye, eye.getDirection(), d, org.bukkit.FluidCollisionMode.NEVER, true) == null);
    }

    private void loose() {
        if (touch != null) touch.remove();
        touch = null;
    }

    @Override
    boolean owns(Entity e) { return e.equals(touch) || super.owns(e); }

    @Override
    void leave() {
        loose();
        super.leave();
    }

    @Override
    void end() {
        loose();
        super.end();
    }

    @Override
    boolean step() {
        if (leaving >= 0) return (leaving -= 2) > 0;
        for (Model.Puppet p : puppets) if (!p.alive()) return false;
        else p.pose(age);
        if (age % 20 != 0) return true;
        List<Player> l = near(70);
        hums.tick(center);
        if (!puffs.isEmpty()) puffs.get(rng.nextInt(puffs.size())).show(center.clone().add(0, 0.6, 0), l, false);
        double d = closest(center, near(160));
        // 海市蜃樓：走近就散掉
        if (vanish > 0 && d < vanish) {
            for (Model.Puppet p : puppets) p.shrink(24);
            Noise.Puff.of("cloud 14 1.6 0.7 1.6 0.01").show(center.clone().add(0, 1, 0), l, false);
            leaving = 26;
            return true;
        }
        return d < 110 && (age < until || d < 40 && age < until * 2);
    }
}
