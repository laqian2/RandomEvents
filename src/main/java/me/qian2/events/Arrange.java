package me.qian2.events;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 把一首歌改給整團演奏：在場卻沒事做的人，從原本的音裡分一份給他。
 * 主旋律給笛子、小號、木琴輪流，和弦給吉他和電子琴輪流，最低的音給貝斯和大號，音樂盒點綴，鼓照著抓到的拍子打。只多加，不改原本的音，所以不會走調。
 */
final class Arrange {
    private record Note(int at, String instrument, int key, double loud) {}

    private static final int MOST = 10;

    private Arrange() {}

    /** have 是在場的人會的樂器，meter 是幾拍子，0 是自己判斷。 */
    static List<Show.Beat> fill(List<Show.Beat> in, Set<String> have, int meter) {
        TreeMap<Integer, List<Note>> ticks = new TreeMap<>();
        Map<String, Integer> count = new java.util.HashMap<>();
        for (Show.Beat b : in) {
            String i = Song.instrument(b.sound());
            String[] w = b.sound().split(" ");
            count.merge(i, 1, Integer::sum);
            int key = Song.DRUMS.contains(i) ? 0 : (int) Math.round(Song.LOW.get(i) + 12 + 12 * Math.log(Double.parseDouble(w[2])) / Math.log(2));
            ticks.computeIfAbsent(b.at(), x -> new ArrayList<>()).add(new Note(b.at(), i, key, Double.parseDouble(w[1])));
        }
        int few = Math.max(1, in.size() / 40);
        List<String> tops = new ArrayList<>(), chords = new ArrayList<>();
        for (String i : List.of("flute", "trumpet", "xylophone")) if (have.contains(i) && count.getOrDefault(i, 0) + (i.equals("xylophone") ? count.getOrDefault("iron_xylophone", 0) : 0) < few) tops.add(i);
        if (have.contains("guitar") && count.getOrDefault("guitar", 0) + count.getOrDefault("banjo", 0) < few) chords.add("guitar");
        if (have.contains("pling") && count.getOrDefault("pling", 0) + count.getOrDefault("bit", 0) < few) chords.add("pling");
        boolean tuba = have.contains("didgeridoo") && count.getOrDefault("didgeridoo", 0) < few, chime = have.contains("chime") && count.getOrDefault("chime", 0) < few,
                bass = have.contains("bass") && count.getOrDefault("bass", 0) < few, piano = have.contains("harp") && count.getOrDefault("harp", 0) < few,
                drums = have.contains("basedrum") && count.getOrDefault("basedrum", 0) + count.getOrDefault("snare", 0) + count.getOrDefault("hat", 0) < few;
        if (tops.isEmpty() && chords.isEmpty() && !tuba && !chime && !bass && !piano && !drums) return in;
        Map<Integer, Note> tune = melody(ticks);
        List<Note> more = new ArrayList<>();
        if (!tops.isEmpty() && !tune.isEmpty()) {
            Map<String, Integer> up = new java.util.HashMap<>();
            for (String i : tops) up.put(i, shift(tune.values().stream().map(Note::key).toList(), Song.LOW.get(i)));
            // 停頓的地方換人，一段大約八秒
            int turn = 0, since = 0, before = 0;
            for (Note n : new TreeMap<>(tune).values()) {
                if (n.at - since > 160 && n.at - before >= 8 || n.at - since > 260) {
                    turn++;
                    since = n.at;
                }
                before = n.at;
                String i = tops.get(turn % tops.size());
                more.add(new Note(n.at, i, fold(n.key + up.get(i), Song.LOW.get(i)), i.equals("flute") ? Math.max(1.9, n.loud) : 1.7));
            }
        }
        int last = -99, low = -99, full = -99, deepest = -99, shiny = -99;
        for (Map.Entry<Integer, List<Note>> e : ticks.entrySet()) {
            int t = e.getKey();
            Note top = tune.get(t);
            List<Note> tones = new ArrayList<>(e.getValue().stream().filter(n -> n.key > 0).sorted(Comparator.comparingInt(Note::key)).toList());
            if (tones.isEmpty()) continue;
            Note deep = tones.get(0);
            if (bass && deep.key < 60 && t - low >= 6) {
                more.add(new Note(t, "bass", fold(deep.key, 30), 1.9));
                low = t;
            }
            List<Note> mid = tones.stream().filter(n -> n != top && n.key >= 45 && n.key <= 74).toList();
            if (tuba && deep.key < 60 && t - deepest >= 16) {
                more.add(new Note(t, "didgeridoo", fold(deep.key, 30), 1.3));
                deepest = t;
            }
            if (chime && t - shiny >= 36 && tones.size() > 1) {
                more.add(new Note(t, "chime", fold(tones.get(tones.size() - 1).key + 12, 78), 1.1));
                shiny = t;
            }
            if (!chords.isEmpty() && t - last >= 4) {
                String i = chords.get(t / 200 % chords.size());
                // 沒有和弦的地方，跟著低音高八度
                List<Note> from = mid.isEmpty() ? deep != top && deep.key < 54 ? List.of(new Note(t, "", deep.key + 12, 0)) : List.of() : mid.subList(Math.max(0, mid.size() - 2), mid.size());
                for (Note n : from) more.add(new Note(t, i, fold(n.key, Song.LOW.get(i)), i.equals("guitar") ? 1.5 : 1.2));
                if (!from.isEmpty()) last = t;
            }
            if (piano && t - full >= 2) {
                for (Note n : mid.isEmpty() ? tones.subList(0, 1) : mid) more.add(new Note(t, "harp", fold(n.key, 54), 1.5));
                full = t;
            }
        }
        if (drums) beat(ticks, more, meter);
        List<Show.Beat> out = new ArrayList<>(in);
        Map<Integer, Integer> busy = new java.util.HashMap<>();
        for (Show.Beat b : in) busy.merge(b.at(), 1, Integer::sum);
        for (Note n : more) {
            if (n.at < 0 || busy.merge(n.at, 1, Integer::sum) > MOST) continue;
            double pitch = n.key == 0 ? n.instrument.equals("hat") ? 1.3 : 1 : Math.pow(2, (n.key - Song.LOW.get(n.instrument) - 12) / 12.0);
            out.add(new Show.Beat(n.at, String.format(Locale.ROOT, "minecraft:block.note_block.%s %.2f %.4f", n.instrument, n.loud, pitch)));
        }
        out.sort(Comparator.comparingInt(Show.Beat::at));
        return out;
    }

    private static int fold(int k, int low) {
        while (k < low) k += 12;
        while (k > low + 24) k -= 12;
        return k;
    }

    /** 整條旋律一起搬幾個八度，才不會一下高一下低。 */
    private static int shift(List<Integer> keys, int low) {
        int best = 0, most = -1;
        for (int s : new int[]{0, 12, 24, -12, -24}) {
            int n = (int) keys.stream().filter(k -> k + s >= low && k + s <= low + 24).count();
            if (n > most) {
                most = n;
                best = s;
            }
        }
        return best;
    }

    /** 最高的那條線。伴奏的分散和弦比附近的旋律低很多，不算。 */
    private static Map<Integer, Note> melody(TreeMap<Integer, List<Note>> ticks) {
        TreeMap<Integer, Note> top = new TreeMap<>(), out = new TreeMap<>();
        ticks.forEach((t, l) -> l.stream().filter(n -> n.key > 0 && !n.instrument.equals("bass")).max(Comparator.comparingInt(Note::key)).ifPresent(n -> top.put(t, n)));
        int last = -99;
        for (Map.Entry<Integer, Note> e : top.entrySet()) {
            int t = e.getKey(), high = top.subMap(t - 16, true, t + 16, true).values().stream().mapToInt(Note::key).max().orElse(0);
            if (e.getValue().key < high - 7 || e.getValue().key < 57 || t - last < 2) continue;
            out.put(t, e.getValue());
            last = t;
        }
        return out;
    }

    /** 抓拍子。抓不準的，像速度自由的曲子，就只跟著低音輕輕打大鼓。 */
    private static void beat(TreeMap<Integer, List<Note>> ticks, List<Note> more, int meter) {
        int end = ticks.lastKey();
        double[] hit = new double[end + 60];
        ticks.forEach((t, l) -> hit[t] = l.stream().mapToDouble(n -> n.key > 0 && n.key < 54 ? n.loud * 1.6 : n.loud).sum());
        int best = 0;
        double most = 0;
        for (int step = 8; step <= 20; step++) {
            double sum = 0;
            for (int t = 0; t + step * 2 < hit.length; t++) sum += hit[t] * hit[t + step] + 0.5 * hit[t] * hit[t + step * 2];
            // 慢一點的拍子天生吃虧，稍微補一點
            sum *= 1 + step * 0.004;
            if (sum > most) {
                most = sum;
                best = step;
            }
        }
        double pace = ticks.size() * 20.0 / Math.max(20, end);
        List<Integer> beats = new ArrayList<>();
        int on = 0;
        for (int t = ticks.firstKey(); t < end && best > 0; ) {
            int at = t;
            for (int d : new int[]{0, 1, -1}) if (t + d >= 0 && hit[t + d] > 0) {
                at = t + d;
                on++;
                break;
            }
            beats.add(at);
            t = at + best;
        }
        if (best == 0 || on < beats.size() * 0.55) {
            int last = -99;
            for (Map.Entry<Integer, List<Note>> e : ticks.entrySet()) if (e.getKey() - last >= 12 && e.getValue().stream().anyMatch(n -> n.key > 0 && n.key < 54)) {
                more.add(new Note(e.getKey(), "basedrum", 0, 1.1));
                last = e.getKey();
            }
            return;
        }
        boolean calm = pace < 2.6;
        double[] low = new double[beats.size()];
        for (int i = 0; i < low.length; i++) low[i] = ticks.getOrDefault(beats.get(i), List.of()).stream().filter(n -> n.key > 0 && n.key < 57).mapToDouble(Note::loud).sum() + hit[beats.get(i)] * 0.3;
        // 三拍子還是四拍子，看低音每隔幾拍重一次
        double[] three = heavy(low, 3), two = heavy(low, 2), four = heavy(low, 4);
        boolean waltz = meter == 3 || meter == 0 && three[0] > Math.max(two[0], four[0]) * 1.08;
        // 哪一種都不明顯，就低音重的地方打大鼓，其他輕輕帶過，不要硬套
        boolean loose = meter == 1 || meter == 0 && Math.max(three[0], Math.max(two[0], four[0])) < 1.15;
        double mean = java.util.Arrays.stream(low).average().orElse(0);
        int bar = waltz ? 3 : 4, first = (int) (waltz ? three[1] : four[1]);
        // 前面一小節讓別人先開始
        for (int i = first + bar; i < beats.size(); i++) {
            int t = beats.get(i), n = (i - first) % bar;
            // 大家都停下來的地方，鼓也停
            Integer near = ticks.ceilingKey(t - best);
            if (near == null || near > t + best) continue;
            if (loose) more.add(low[i] > mean * 1.15 ? new Note(t, "basedrum", 0, 1.2) : new Note(t, "hat", 0, 0.7));
            else if (n == 0 || !waltz && n == 2 && !calm) more.add(new Note(t, "basedrum", 0, calm ? 1.1 : 1.6));
            else if (waltz || calm) more.add(new Note(t, "hat", 0, 0.8));
            else more.add(new Note(t, "snare", 0, 1));
            if (!loose && !waltz && !calm && i + 1 < beats.size()) more.add(new Note(t + best / 2, "hat", 0, 0.7));
        }
    }

    /** 每 n 拍重一次有多明顯，和重的是第幾拍。 */
    private static double[] heavy(double[] low, int n) {
        double all = java.util.Arrays.stream(low).average().orElse(1), best = 0;
        int at = 0;
        for (int p = 0; p < n; p++) {
            double sum = 0;
            int c = 0;
            for (int i = p; i < low.length; i += n, c++) sum += low[i];
            if (c > 0 && sum / c > best) {
                best = sum / c;
                at = p;
            }
        }
        return new double[]{best / Math.max(0.01, all), at};
    }
}
