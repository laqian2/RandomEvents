package me.qian2.events;

import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 太陽雨：只讓附近的人看到遊戲原本的小雨，伺服器的天氣不動，所以不影響作物、怪物和生電。 */
final class Rain extends Show {
    private final Map<Player, Float> wet = new HashMap<>();
    private final float most;
    private final int until;

    static Rain find(EventsPlugin plugin, Kind.Pick p, Player who) { return Sky.works() && dry(who.getWorld()) && who.getPlayerWeather() == null ? new Rain(plugin, p, who) : null; }

    private static boolean dry(World w) { return w.getEnvironment() == World.Environment.NORMAL && !w.hasStorm(); }

    private Rain(EventsPlugin plugin, Kind.Pick p, Player who) {
        super(plugin, p, who.getLocation());
        // 遊戲裡超過兩成才會有雨聲和水花
        most = (float) Math.max(0.05, Math.min(1, num("rain", 0.3)));
        until = (int) (num("minutes", 1.5) * 1200);
    }

    @Override
    boolean step() {
        // 真的下雨了就交還給伺服器
        if (!dry(world)) {
            wet.clear();
            return false;
        }
        List<Player> l = age < until ? near(130) : List.of();
        for (Player p : l) if (p.getPlayerWeather() == null) wet.putIfAbsent(p, 0f);
        for (Player p : List.copyOf(wet.keySet())) {
            // 換世界的時候遊戲會自己重來
            if (!p.isOnline() || p.getWorld() != world || p.getPlayerWeather() != null) {
                wet.remove(p);
                continue;
            }
            float was = wet.get(p), now = l.contains(p) ? Math.min(most, was + most / 40) : Math.max(0, was - most / 60);
            if (now != was) Sky.rain(p, now);
            if (now <= 0 && !l.contains(p)) wet.remove(p);
            else wet.put(p, now);
        }
        return age < until ? !l.isEmpty() || !wet.isEmpty() : !wet.isEmpty();
    }

    @Override
    boolean patient() { return false; }

    @Override
    void end() {
        if (dry(world)) for (Player p : wet.keySet()) if (p.isOnline() && p.getWorld() == world && p.getPlayerWeather() == null) Sky.rain(p, 0);
        wet.clear();
        super.end();
    }

    /** Bukkit 只能整個下雨或放晴，下小雨要自己送。找不到就當作沒有這個功能。 */
    private static final class Sky {
        private static Constructor<?> make;
        private static Object level;
        private static Method handle, send;
        private static java.lang.reflect.Field line;
        private static boolean tried;

        static boolean works() {
            if (tried) return make != null;
            tried = true;
            try {
                Class<?> c = Class.forName("net.minecraft.network.protocol.game.ClientboundGameEventPacket"), packet = Class.forName("net.minecraft.network.protocol.Packet");
                java.lang.reflect.Field f = c.getField("RAIN_LEVEL_CHANGE");
                level = f.get(null);
                handle = Class.forName(org.bukkit.Bukkit.getServer().getClass().getPackageName() + ".entity.CraftPlayer").getMethod("getHandle");
                line = handle.getReturnType().getField("connection");
                send = line.getType().getMethod("send", packet);
                make = c.getConstructor(f.getType(), float.class);
            } catch (ReflectiveOperationException | RuntimeException e) {
                make = null;
            }
            return make != null;
        }

        static void rain(Player p, float much) {
            try {
                send.invoke(line.get(handle.invoke(p)), make.newInstance(level, much));
            } catch (ReflectiveOperationException | RuntimeException e) {
                make = null;
            }
        }
    }
}
