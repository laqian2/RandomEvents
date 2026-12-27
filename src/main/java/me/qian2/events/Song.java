package me.qian2.events;

import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 一首曲子：第幾刻放什麼聲音。來自 songs 資料夾裡的 .yml 或音符盒檔。 */
final class Song {
    /** 每種樂器最低的音，往上兩個八度。 */
    static final Map<String, Integer> LOW = Map.ofEntries(Map.entry("harp", 54), Map.entry("bass", 30), Map.entry("guitar", 42), Map.entry("flute", 66), Map.entry("bell", 78), Map.entry("chime", 78),
            Map.entry("xylophone", 78), Map.entry("iron_xylophone", 54), Map.entry("cow_bell", 66), Map.entry("didgeridoo", 30), Map.entry("bit", 54), Map.entry("banjo", 54), Map.entry("pling", 54), Map.entry("trumpet", 54));
    static final List<String> DRUMS = List.of("basedrum", "snare", "hat");
    private static final String[] NBS = {"harp", "bass", "basedrum", "snare", "hat", "guitar", "flute", "bell", "chime", "xylophone", "iron_xylophone", "cow_bell", "didgeridoo", "bit", "banjo", "pling"};
    /** 最長 6 分鐘，同一刻最多 8 個音。 */
    private static final int LONGEST = 20 * 60 * 6, CHORD = 8;

    final List<Show.Beat> beats = new ArrayList<>();
    /** 什麼時候演奏、多常抽到、走音多少（負的是看事件）、來多少人。 */
    private final List<Integer> months;
    private final List<String> when;
    final double weight, off;
    final String players;
    String name;
    /** 主旋律是哪個樂器，拿它的人一定會來。只有鼓的是空的。 */
    String lead;
    /** 幾拍子，0 是自己判斷，1 是不分。改給整團演奏時鼓要用。 */
    final int meter;
    private final double speed, loud;
    private final int up;

    private Song(ConfigurationSection c) {
        name = c.getString("name", "");
        months = c.getIntegerList("months");
        when = c.getStringList("when");
        for (String w : when) if (!List.of("day", "night", "dusk", "dawn").contains(w)) throw new IllegalArgumentException("when: " + w);
        weight = Math.max(0, c.getDouble("weight", 10));
        off = c.getDouble("off-key", -1);
        players = c.getString("players", "mixed");
        if (!List.of("all", "mixed", "alone").contains(players)) throw new IllegalArgumentException("players: " + players);
        lead = c.getString("lead", "");
        speed = c.getDouble("speed", 1);
        if (speed <= 0) throw new IllegalArgumentException("speed: " + speed);
        loud = Math.max(0, c.getDouble("volume", 1));
        up = c.getInt("transpose");
        meter = c.getInt("meter");
    }

    /** 整首幾刻。 */
    int ticks() { return beats.get(beats.size() - 1).at(); }

    /** 每種樂器佔幾成的音。 */
    final Map<String, Double> part = new java.util.HashMap<>();
    /** 是不是音符盒檔。那種是照原曲寫的，少了哪一部都聽得出來。 */
    boolean box;
    /** 用到哪些樂器。 */
    final java.util.Set<String> needs = new java.util.LinkedHashSet<>();

    static String instrument(String sound) { return sound.substring(sound.lastIndexOf('.', sound.indexOf(' ')) + 1, sound.indexOf(' ')); }

    /** 有些只在某幾個月、某個時段演奏。 */
    boolean now(String time) { return (months.isEmpty() || months.contains(LocalDate.now().getMonthValue())) && (when.isEmpty() || when.contains(time)); }

    /** 「樂器 音量 : 音:幾拍 音+音:幾拍 .:幾拍」，@數字 是從這裡開始改快慢。 */
    static Song of(ConfigurationSection c) {
        Song s = new Song(c);
        double beat = c.getDouble("beat", 10);
        int up = s.up;
        String first = null;
        if (c.getStringList("parts").isEmpty()) throw new IllegalArgumentException("parts");
        for (String p : c.getStringList("parts")) {
            int i = p.indexOf(" : ");
            if (i < 0) throw new IllegalArgumentException("parts: " + p.substring(0, Math.min(30, p.length())));
            String[] h = p.substring(0, i).trim().split("\\s+");
            // 沒寫的話，第一行就是主旋律
            if (first == null && !DRUMS.contains(h[0])) first = h[0].equals("piano") ? "harp" : h[0];
            double at = 0, unit = beat, volume = h.length > 1 ? Double.parseDouble(h[1]) : 3;
            for (String w : p.substring(i + 3).trim().split("\\s+")) {
                if (w.equals("|")) continue;
                if (w.startsWith("@")) {
                    unit = Double.parseDouble(w.substring(1));
                    continue;
                }
                String[] n = w.split(":");
                if (!n[0].equals(".")) for (String q : n[0].split("\\+")) s.add((int) Math.round(at), h[0], volume, q.equals("x") ? null : key(q) + up);
                at += (n.length > 1 ? Double.parseDouble(n[1]) : 1) * unit;
            }
        }
        return s.done(first);
    }

    private void add(int at, String instrument, double volume, Integer key) {
        String i = instrument;
        double pitch = 1;
        if (!DRUMS.contains(i)) {
            if (key == null) throw new IllegalArgumentException("x: " + i);
            if (i.equals("piano")) i = key < 54 ? "bass" : key <= 78 ? "harp" : "bell";
            Integer low = LOW.get(i);
            if (low == null) throw new IllegalArgumentException("instrument: " + i);
            int k = key;
            while (k < low) k += 12;
            while (k > low + 24) k -= 12;
            pitch = Math.pow(2, (k - low - 12) / 12.0);
        }
        beats.add(beat(at, i, volume, pitch));
    }

    private Show.Beat beat(int at, String i, double volume, double pitch) { return new Show.Beat((int) Math.round(at / speed), String.format(java.util.Locale.ROOT, "minecraft:block.note_block.%s %.2f %.4f", i, volume * loud, pitch)); }

    private Song done(String first) {
        beats.removeIf(b -> b.at() > LONGEST);
        beats.sort(Comparator.comparingInt(Show.Beat::at));
        // 同一刻太多音只會糊成一團
        int[] now = {-1, 0};
        beats.removeIf(b -> {
            now[1] = b.at() == now[0] ? now[1] + 1 : 1;
            now[0] = b.at();
            return now[1] > CHORD;
        });
        if (beats.isEmpty()) throw new IllegalArgumentException("沒有音符 no notes");
        for (Show.Beat b : beats) {
            needs.add(instrument(b.sound()));
            part.merge(instrument(b.sound()), 1.0 / beats.size(), Double::sum);
        }
        if (!needs.contains(lead)) lead = first != null && needs.contains(first) ? first : highest();
        return this;
    }

    /** 猜主旋律：不是鼓、音夠多、平均音最高的那個樂器。 */
    private String highest() {
        Map<String, double[]> m = new java.util.LinkedHashMap<>();
        double all = 0;
        for (Show.Beat b : beats) {
            String i = instrument(b.sound());
            if (DRUMS.contains(i)) continue;
            double[] x = m.computeIfAbsent(i, k -> new double[2]);
            x[0]++;
            x[1] += LOW.get(i) + 12 + 12 * Math.log(Double.parseDouble(b.sound().substring(b.sound().lastIndexOf(' ') + 1))) / Math.log(2);
            all++;
        }
        String best = "";
        double high = -1;
        for (Map.Entry<String, double[]> e : m.entrySet()) if (e.getValue()[0] >= all * 0.15 && e.getValue()[1] / e.getValue()[0] > high) {
            high = e.getValue()[1] / e.getValue()[0];
            best = e.getKey();
        }
        return best;
    }

    /** 「c4」「f#5」「bb3」。 */
    private static int key(String s) {
        int i = "c d ef g a b".indexOf(s.charAt(0)), k = s.charAt(1) == '#' ? 1 : s.charAt(1) == 'b' ? -1 : 0;
        if (i < 0 || s.charAt(0) == ' ') throw new IllegalArgumentException("note: " + s);
        return 12 * (Integer.parseInt(s.substring(k == 0 ? 1 : 2)) + 1) + i + k;
    }

    /** 整份一起移幾個半音（八度的倍數）最合這個樂器的音域。原本就差不多合的不要動。 */
    static int shift(List<Integer> keys, int low) {
        int best = 0;
        double most = 0;
        for (int s : new int[]{0, 12, -12, 24, -24, 36, -36}) {
            double n = keys.stream().filter(k -> k + s >= low && k + s <= low + 24).count() / (double) Math.max(1, keys.size());
            if (n > most + 0.05) {
                most = n;
                best = s;
            }
        }
        return best;
    }

    /** 這個聲音真正的音高。 */
    static int heard(String sound) { return (int) Math.round(LOW.get(instrument(sound)) + 12 + 12 * Math.log(Double.parseDouble(sound.substring(sound.lastIndexOf(' ') + 1))) / Math.log(2)); }

    /** 沒有人拿的樂器換成別的。to 是每種樂器換成什麼，同一個人接手的音一起移八度，旋律才不會忽高忽低。 */
    static final class Swap {
        private final java.util.Map<String, Integer> move = new java.util.HashMap<>();
        private final java.util.function.UnaryOperator<String> to;

        Swap(List<Show.Beat> beats, java.util.function.UnaryOperator<String> to) {
            this.to = to;
            java.util.Map<String, List<Integer>> taken = new java.util.HashMap<>();
            java.util.Set<String> own = new java.util.HashSet<>();
            for (Show.Beat b : beats) {
                String i = instrument(b.sound());
                if (!LOW.containsKey(i)) continue;
                String as = to.apply(i);
                if (as.equals(i)) own.add(i);
                else taken.computeIfAbsent(as, x -> new ArrayList<>()).add(heard(b.sound()));
            }
            // 他自己本來就有份的，兩邊要接得起來，照原本的音高
            taken.forEach((as, l) -> move.put(as, own.contains(as) || !LOW.containsKey(as) ? 0 : shift(l, LOW.get(as))));
        }

        String apply(String sound) {
            String i = instrument(sound);
            if (!LOW.containsKey(i)) return sound;
            String as = to.apply(i);
            if (as.equals(i) || !LOW.containsKey(as)) return sound;
            int low = LOW.get(as), k = heard(sound) + move.getOrDefault(as, 0);
            while (k < low) k += 12;
            while (k > low + 24) k -= 12;
            // 走音的那一點點要留著
            double off = Double.parseDouble(sound.substring(sound.lastIndexOf(' ') + 1)) / Math.pow(2, (heard(sound) - LOW.get(i) - 12) / 12.0);
            return sound.substring(0, sound.lastIndexOf(' ')).replace("note_block." + i + " ", "note_block." + as + " ") + " " + String.format(java.util.Locale.ROOT, "%.4f", Math.pow(2, (k - low - 12) / 12.0) * off);
        }
    }

    // ==================== 音符盒檔 ====================

    static Song nbs(File f, ConfigurationSection c) throws IOException {
        if (f.length() > 4_000_000) throw new IllegalArgumentException("太大 too large");
        return nbs(Files.readAllBytes(f.toPath()), c);
    }

    static Song nbs(byte[] file, ConfigurationSection c) {
        ByteBuffer b = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        int version = 0, own = 10;
        if (b.getShort() == 0) {
            version = b.get();
            own = b.get();
            if (version >= 3) b.getShort();
        }
        int layers = b.getShort() & 0xffff;
        for (int i = 0; i < 4; i++) text(b);
        double step = 2000.0 / Math.max(1, b.getShort());
        b.position(b.position() + 3 + 20);
        text(b);
        if (version >= 4) b.position(b.position() + 4);
        record Raw(int at, int layer, int instrument, double key, int loud) {}
        List<Raw> raw = new ArrayList<>();
        for (int jump, tick = -1; (jump = b.getShort() & 0xffff) != 0; ) {
            tick += jump;
            for (int down, layer = -1; (down = b.getShort() & 0xffff) != 0; ) {
                layer += down;
                int i = b.get(), k = b.get(), loud = 100, fine = 0;
                if (version >= 4) {
                    loud = b.get();
                    b.get();
                    fine = b.getShort();
                }
                if (tick * step > LONGEST) continue;
                if (raw.size() >= 300_000) throw new IllegalArgumentException("音太多 too many notes");
                raw.add(new Raw((int) Math.round(tick * step), layer, i & 255, k + fine / 100.0, loud));
            }
        }
        // 每一軌自己的音量，檔案可以沒有這一段
        int[] volume = new int[layers];
        java.util.Arrays.fill(volume, 100);
        for (int i = 0; i < layers && b.hasRemaining(); i++) {
            text(b);
            if (version >= 4) b.get();
            volume[i] = b.get();
            if (version >= 2) b.get();
        }
        // 自訂樂器認得名字的就用，例如 Trumpet，其他變成豎琴
        List<String> extra = new ArrayList<>();
        try {
            for (int n = b.hasRemaining() ? b.get() & 255 : 0; n > 0 && b.hasRemaining(); n--) {
                String name = text(b).trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
                extra.add(LOW.containsKey(name) ? name : "harp");
                text(b);
                b.getShort();
            }
        } catch (RuntimeException e) {
            // 有些工具最後這段寫得不完整，音符都讀到了就好
        }
        // 太長被切掉的，最後八秒慢慢小聲，不要突然停住
        int last = raw.stream().mapToInt(Raw::at).max().orElse(0), quiet = last > LONGEST - 60 ? last - 160 : Integer.MAX_VALUE;
        Song s = new Song(c);
        s.box = true;
        for (Raw r : raw) {
            double loud = r.loud / 100.0 * (r.layer < layers ? volume[r.layer] : 100) / 100, k = r.key - 45 + s.up;
            if (loud < 0.05) continue;
            while (k < -12) k += 12;
            while (k > 12) k -= 12;
            String i = r.instrument < own ? r.instrument < NBS.length ? NBS[r.instrument] : "harp" : r.instrument - own < extra.size() ? extra.get(r.instrument - own) : "harp";
            s.beats.add(s.beat(r.at, i, (1.2 + 1.8 * Math.min(1, loud)) * (r.at <= quiet ? 1 : Math.max(0.05, 1 - (r.at - quiet) / 165.0)), Math.pow(2, k / 12)));
        }
        return s.done(null);
    }

    private static String text(ByteBuffer b) {
        int n = b.getInt();
        if (n < 0 || n > b.remaining()) throw new IllegalArgumentException("不是音符盒檔 not a Note Block Studio file");
        byte[] s = new byte[n];
        b.get(s);
        return new String(s, java.nio.charset.StandardCharsets.UTF_8);
    }
}
