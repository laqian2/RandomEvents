package me.qian2.events;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 舞台的氛圍：旋律在樂團頭上畫一條光帶，音越高飄得越高；低音和鼓在地上推開一圈光；
 * 四周飄著光點；奏完灑一陣花瓣。只有粒子，跟著真的奏出來的音走，停了就沒了。
 */
final class Shine {
    /** 每刻跑兩次裡最多畫幾個點，免得快歌把畫面塞滿。 */
    private static final int DOTS = 4;

    private final World w;
    private final Location middle;
    private final Random rng;
    private final double wide, floor;
    /** 朝觀眾和往旁邊的方向。 */
    private final double fx, fz, sx, sz;
    private final List<Noise.Puff> calm = new ArrayList<>(), lively = new ArrayList<>(), finale = new ArrayList<>();
    private final List<Color> colors = new ArrayList<>();
    private Color now = Color.WHITE, then = Color.WHITE;
    private boolean soft;
    private double turn, high = 0.5, was = 0.5, drift;
    private int lit = -100, ringed = -100, ring = -1, end = -1;
    private Location ringAt;

    Shine(Location middle, double wide, Kind.Pick p, Random rng) {
        this.middle = middle;
        this.rng = rng;
        this.wide = Math.max(1.6, wide);
        w = middle.getWorld();
        floor = middle.getY();
        double r = Math.toRadians(middle.getYaw());
        fx = -Math.sin(r);
        fz = Math.cos(r);
        sx = Math.cos(r);
        sz = Math.sin(r);
        for (String s : p.list("glow-calm")) calm.add(Noise.Puff.of(s));
        for (String s : p.list("glow-lively")) lively.add(Noise.Puff.of(s));
        for (String s : p.list("glow-end")) finale.add(Noise.Puff.of(s));
        for (String s : p.list("glow-colors")) colors.add(Color.fromRGB(Integer.parseInt(s.replace("#", ""), 16)));
        if (colors.isEmpty()) colors.add(Color.fromRGB(0xFFD27A));
    }

    /** 新的一首：換一組顏色。慢的歌柔一點。 */
    void song(String id, double pace) {
        int i = Math.floorMod(id.hashCode(), colors.size());
        now = colors.get(i);
        then = colors.get((i + 1) % colors.size());
        soft = pace < 4.5;
        end = -1;
    }

    /** 奏了一個音。at 是誰奏的，key 是音高，鼓是 0。 */
    void note(Location at, String instrument, int key, int age) {
        boolean deep = instrument.equals("basedrum") || key > 0 && key < 48;
        if (deep && age - ringed >= (soft ? 24 : 14)) {
            ringed = age;
            ring = 0;
            ringAt = at;
        }
        // 最高的那條線當旋律
        if (key >= 57 && (age - lit > 8 || key >= 57 + high * 30 - 6)) {
            high = Math.max(0, Math.min(1, (key - 57) / 33.0));
            lit = age;
        }
    }

    void end(int age) { end = age; }

    void tick(int age, List<Player> l, boolean playing) {
        if (l.isEmpty()) return;
        if (playing) {
            ribbon(age, l);
            if (age % 6 == 0) for (Noise.Puff f : soft ? calm : lively) {
                Location a = spot(rng.nextDouble(-1, 1) * (wide + 1.2), rng.nextDouble(-1.4, 2.2), rng.nextDouble(0.3, 2.8));
                if (open(a)) f.show(a, l, false);
            }
        }
        if (ring >= 0) {
            // 一次畫一圈，下一次畫大一點的
            double r = 0.7 + ring * 0.75;
            int n = 14 + ring * 8;
            Particle.DustTransition c = new Particle.DustTransition(now, then, Math.max(0.5f, 0.95f - ring * 0.15f));
            for (int i = 0; i < n; i++) dot(l, ringAt.getX() + Math.cos(i * 2 * Math.PI / n + ring) * r, ringAt.getY() + 0.08, ringAt.getZ() + Math.sin(i * 2 * Math.PI / n + ring) * r, c);
            if (++ring > 2) ring = -1;
        }
        if (end >= 0 && age - end < 50) {
            if (age % 4 == 0) for (Noise.Puff f : finale) {
                Location a = spot(rng.nextDouble(-1, 1) * (wide + 0.8), rng.nextDouble(-0.6, 2), 2.7);
                if (open(a)) f.show(a, l, false);
            }
        } else end = -1;
    }

    /** 兩條光帶在樂團頭上互相繞，高低跟著旋律。有音才亮，停下來就慢慢斷掉。 */
    private void ribbon(int age, List<Player> l) {
        drift += (high - drift) * 0.3;
        double from = turn, low = was;
        turn += soft ? 0.11 : 0.17;
        was = drift;
        int rest = age - lit, most = soft ? 34 : 20;
        if (rest > most) return;
        float size = (soft ? 1.2f : 1.4f) * (1 - rest / (most * 1.6f));
        for (int two = 0; two < 2; two++) {
            Particle.DustTransition c = new Particle.DustTransition(two == 0 ? now : then, two == 0 ? then : now, two == 0 ? size : size * 0.75f);
            for (int i = 0; i < DOTS; i++) {
                double k = i / (double) DOTS, t = from + (turn - from) * k, x = t + two * 0.5;
                Location a = path(t, x * 5 + two * Math.PI, low + (was - low) * k);
                if (open(a)) dot(l, a.getX(), a.getY(), a.getZ(), c);
            }
        }
        if (rng.nextInt(soft ? 5 : 3) == 0) {
            Location a = path(turn, turn * 5, was);
            if (open(a)) for (Player p : l) p.spawnParticle(Particle.END_ROD, a, 1, 0.05, 0.05, 0.05, 0.004, null, false);
        }
    }

    /** 光帶走到 t 時在哪裡：左右來回、前後繞 8 字，twist 是兩條互繞。 */
    private Location path(double t, double twist, double up) { return spot(Math.sin(t) * (wide + 0.6), 0.3 + Math.sin(t * 2) + Math.cos(twist) * 0.22, 2.3 + up * 1.4 + Math.sin(twist) * 0.22); }

    private static void dot(List<Player> l, double x, double y, double z, Particle.DustTransition c) { for (Player p : l) p.spawnParticle(Particle.DUST_COLOR_TRANSITION, x, y, z, 1, 0, 0, 0, 0, c); }

    private Location spot(double side, double ahead, double up) { return new Location(w, middle.getX() + sx * side + fx * ahead, floor + up, middle.getZ() + sz * side + fz * ahead); }

    /** 天花板和牆壁裡不要冒出來。 */
    private boolean open(Location a) { return Ground.loaded(w, a.getX(), a.getZ()) && a.getBlock().isPassable(); }
}
