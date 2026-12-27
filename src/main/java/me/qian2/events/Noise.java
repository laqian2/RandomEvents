package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** 聲音和粒子。只送給附近的玩家，關掉聲音的人聽不到。直接送封包，不會觸發伏聆感測器。 */
final class Noise {
    private final EventsPlugin plugin;

    Noise(EventsPlugin plugin) { this.plugin = plugin; }

    /** 「聲音 音量 音高」，音量超過 1 會傳得更遠，一格音量 16 格。 */
    void play(Location at, String s) {
        String[] p = s.trim().split("\\s+");
        play(at, p[0], p.length > 1 ? Kind.range(p[1], plugin.rng) : 1, p.length > 2 ? Kind.range(p[2], plugin.rng) : 1);
    }

    void play(Location at, String sound, double volume, double pitch) {
        double r = Math.max(16, 16 * volume);
        float loud = (float) (volume * plugin.advanced().getDouble("sound.volume", 1));
        if (loud <= 0) return;
        for (Player p : at.getWorld().getPlayers()) if (p.getLocation().distanceSquared(at) < r * r && !plugin.muted(p))
            p.playSound(at, sound, SoundCategory.AMBIENT, muffled(p, at, loud), (float) Math.max(0.5, Math.min(2, pitch)));
    }

    /** 曲子裡的一個音。每個音都傳一樣遠，只有大小聲不同；直接照音量放的話，輕的音遠一點就全部不見，歌會缺一塊一塊的。 */
    void note(Location at, String s, double carry) {
        String[] p = s.trim().split("\\s+");
        double volume = Double.parseDouble(p[1]), all = plugin.advanced().getDouble("sound.volume", 1), far = Math.max(carry, volume * carry / 3), share = Math.min(1, volume / 3);
        float pitch = (float) Math.max(0.5, Math.min(2, Double.parseDouble(p[2])));
        if (all <= 0 || share <= 0) return;
        for (Player o : at.getWorld().getPlayers()) {
            double d = o.getEyeLocation().distance(at);
            if (d >= 16 * far * all || plugin.muted(o)) continue;
            float loud = hushed(far * all, d, share * inside(o, at));
            if (loud > 0) o.playSound(at, p[0], SoundCategory.AMBIENT, loud, pitch);
        }
    }

    /** 人在屋裡、聲音在外面，就隔著牆變小。越靠近窗邊、門口越清楚。 */
    private float muffled(Player p, Location at, float loud) {
        double share = inside(p, at);
        return share >= 1 ? loud : hushed(loud, p.getEyeLocation().distance(at), share);
    }

    /** 隔著牆剩下幾成，沒隔著就是 1。 */
    private double inside(Player p, Location at) {
        int sky = p.getEyeLocation().getBlock().getLightFromSky();
        if (sky >= 9 || !Ground.loaded(at.getWorld(), at.getX(), at.getZ()) || at.getBlock().getLightFromSky() < 9) return 1;
        double least = Math.max(0, Math.min(1, plugin.advanced().getDouble("sound.indoors", 0.5)));
        return least + (1 - least) * sky / 9;
    }

    /** 音量超過 1 是傳得更遠，不是更大聲，直接乘會變成完全聽不到。所以先算聽起來多大，再換回音量。 */
    static float hushed(double loud, double far, double share) {
        double heard = Math.min(loud, 1) * (1 - far / (16 * Math.max(loud, 1))) * share;
        if (heard <= 0) return 0;
        double v = far / (16 * (1 - heard));
        return (float) (v >= 1 ? v : heard / (1 - far / 16));
    }

    /** 只給一個人聽。 */
    void only(Player p, Location at, String sound, double volume, double pitch) {
        float loud = (float) (volume * plugin.advanced().getDouble("sound.volume", 1));
        if (loud > 0 && !plugin.muted(p)) p.playSound(at, sound, SoundCategory.AMBIENT, loud, (float) Math.max(0.5, Math.min(2, pitch)));
    }

    static void check(String s) {
        String[] p = s.trim().split("\\s+");
        NamespacedKey k = NamespacedKey.fromString(p[0].toLowerCase(Locale.ROOT));
        if (k == null || Registry.SOUNDS.get(k) == null) throw new IllegalArgumentException("sound " + p[0]);
        for (int i = 1; i < p.length; i++) Kind.range(p[i], new Random());
    }

    /** 「粒子 數量 散開x y z 速度」，dust 寫成 dust:#rrggbb:大小，方塊粒子寫成 block:stone。 */
    record Puff(Particle what, Object data, int count, double x, double y, double z, double speed) {
        static Puff of(String s) {
            String[] p = s.trim().split("\\s+"), n = p[0].split(":");
            Particle what = Particle.valueOf(n[0].toUpperCase(Locale.ROOT));
            Object data = null;
            Class<?> t = what.getDataType();
            if (t == Particle.DustOptions.class) data = new Particle.DustOptions(color(n[1]), n.length > 2 ? Float.parseFloat(n[2]) : 1);
            else if (t == org.bukkit.Color.class) data = color(n[1]);
            else if (t == org.bukkit.block.data.BlockData.class) data = org.bukkit.Bukkit.createBlockData(n[1]);
            else if (t != Void.class) throw new IllegalArgumentException("particle " + p[0]);
            double[] v = {1, 0, 0, 0, 0};
            for (int i = 1; i < p.length && i <= 5; i++) v[i - 1] = Double.parseDouble(p[i]);
            return new Puff(what, data, (int) v[0], v[1], v[2], v[3], v[4]);
        }

        private static org.bukkit.Color color(String hex) { return org.bukkit.Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16)); }

        /** far 是要讓遠處的人也看得到。 */
        void show(Location at, List<Player> to, boolean far) {
            for (Player p : to) p.spawnParticle(what, at, count, x, y, z, speed, data, far);
        }

        /** 往一個方向飄。 */
        void blow(Location at, List<Player> to, double dx, double dy, double dz) {
            for (Player p : to) p.spawnParticle(what, at, 0, dx, dy, dz, 1, data, false);
        }
    }
}
