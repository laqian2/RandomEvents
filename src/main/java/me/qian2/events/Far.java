package me.qian2.events;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** 遠處傳來的聲音。看不到是誰，走近就停。 */
final class Far extends Show {
    private record Beat(int at, String sound) {}

    private final java.util.ArrayList<Beat> score = new java.util.ArrayList<>();
    private final int rounds;
    private final double shy;
    private int round, start, next, pause;
    private boolean over;

    static Far find(EventsPlugin plugin, Kind.Pick p, Player who) {
        Location l = place(plugin, p, who.getLocation());
        return l == null ? null : new Far(plugin, p, l);
    }

    private static Location place(EventsPlugin plugin, Kind.Pick p, Location me) {
        boolean cave = p.kind().cave();
        for (int i = 0; i < 12; i++) {
            double a = plugin.rng.nextDouble(Math.PI * 2), r = p.num("distance", cave ? 14 : 34, plugin.rng);
            Location l = me.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (cave) return l.add(0, plugin.rng.nextDouble(-4, 5), 0);
            int y = Ground.top(l.getWorld(), l.getX(), l.getZ(), true);
            if (y == Ground.NONE || Math.abs(y - me.getY()) > 40) continue;
            boolean water = l.getWorld().getBlockAt(l.getBlockX(), y, l.getBlockZ()).isLiquid();
            if (p.yes("on-water") != water && (p.yes("on-water") || i < 8)) continue;
            l.setY(y + 1.5);
            return l;
        }
        return null;
    }

    private Far(EventsPlugin plugin, Kind.Pick p, Location at) {
        super(plugin, p, at);
        rounds = (int) Math.max(1, Math.round(num("repeat", 1)));
        shy = num("shy", 10);
        String tune = p.text("tune", null);
        if (tune == null) for (String s : p.list("steps")) {
            String[] w = s.trim().split("\\s+", 2);
            score.add(new Beat((int) Kind.range(w[0], rng), w[1]));
        }
        else {
            // 「樂器 音量 幾 tick 一個音 : 音 音 . 音」，數字是半音，. 是休息
            String[] h = tune.split(":(?=[^:]*$)"), w = h[0].trim().split("\\s+");
            int step = Integer.parseInt(w[2]), at0 = 0;
            for (String n : h[1].trim().split("\\s+")) {
                if (!n.equals(".")) for (String c : n.split("\\+")) score.add(new Beat(at0, String.format(Locale.ROOT, "%s %s %.4f", w[0], w[1], Math.pow(2, (Integer.parseInt(c) - 12) / 12.0))));
                at0 += step + (rng.nextInt(6) == 0 ? 1 : 0);
            }
        }
        start = 10;
    }

    @Override
    boolean step() {
        if (over) return false;
        if (pause > 0) {
            pause -= 2;
            return !near(120).isEmpty() || pause > 0;
        }
        if (age % 10 == 0 && closest(center, near(60)) < shy) {
            // 有人靠近：安靜，等人走遠再從別的地方開始，或就這樣結束
            if (rng.nextBoolean()) return false;
            pause = 400;
            next = 0;
            start = age + 10;
            Location l = place(plugin, pick, near(60).isEmpty() ? center : near(60).get(0).getLocation());
            if (l != null) center = l;
            return true;
        }
        while (next < score.size() && age - start >= score.get(next).at) {
            // 彈琴的人偶爾彈錯，會停一下從頭來
            if (pick.yes("mistakes") && next > 3 && rng.nextInt(40) == 0) {
                plugin.noise.play(center, score.get(next).sound.split(" ")[0], 2, 0.62);
                next = 0;
                start = age + 34;
                return true;
            }
            plugin.noise.play(center, score.get(next++).sound);
        }
        if (next >= score.size()) {
            if (++round >= rounds) {
                for (String s : pick.list("finish")) plugin.noise.play(center, s);
                over = true;
                return false;
            }
            next = 0;
            start = age + (int) num("pause", 40);
        }
        return !near(120).isEmpty();
    }
}
