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
    private static final Map<String, Integer> LOW = Map.ofEntries(Map.entry("harp", 54), Map.entry("bass", 30), Map.entry("guitar", 42), Map.entry("flute", 66), Map.entry("bell", 78), Map.entry("chime", 78),
            Map.entry("xylophone", 78), Map.entry("iron_xylophone", 54), Map.entry("cow_bell", 66), Map.entry("didgeridoo", 30), Map.entry("bit", 54), Map.entry("banjo", 54), Map.entry("pling", 54), Map.entry("trumpet", 54));
    static final List<String> DRUMS = List.of("basedrum", "snare", "hat");
    private static final String[] NBS = {"harp", "bass", "basedrum", "snare", "hat", "guitar", "flute", "bell", "chime", "xylophone", "iron_xylophone", "cow_bell", "didgeridoo", "bit", "banjo", "pling"};
    /** 最長 6 分鐘，同一刻最多 8 個音。 */
    private static final int LONGEST = 20 * 60 * 6, CHORD = 8;

    final List<Show.Beat> beats = new ArrayList<>();
    private final List<Integer> months;

    private Song(List<Integer> months) { this.months = months; }

    /** 用到哪些樂器。 */
    final java.util.Set<String> needs = new java.util.LinkedHashSet<>();

    static String instrument(String sound) { return sound.substring(sound.lastIndexOf('.', sound.indexOf(' ')) + 1, sound.indexOf(' ')); }

    /** 有些只在某幾個月彈。 */
    boolean now() { return months.isEmpty() || months.contains(LocalDate.now().getMonthValue()); }

    /** 「樂器 音量 : 音:幾拍 音+音:幾拍 .:幾拍」，@數字 是從這裡開始改快慢。 */
    static Song of(ConfigurationSection c) {
        Song s = new Song(c.getIntegerList("months"));
        double beat = c.getDouble("beat", 10);
        int up = c.getInt("transpose");
        if (c.getStringList("parts").isEmpty()) throw new IllegalArgumentException("parts");
        for (String p : c.getStringList("parts")) {
            int i = p.indexOf(" : ");
            if (i < 0) throw new IllegalArgumentException("parts: " + p.substring(0, Math.min(30, p.length())));
            String[] h = p.substring(0, i).trim().split("\\s+");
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
        return s.done();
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

    private static Show.Beat beat(int at, String i, double volume, double pitch) { return new Show.Beat(at, String.format(java.util.Locale.ROOT, "minecraft:block.note_block.%s %.2f %.4f", i, volume, pitch)); }

    private Song done() {
        beats.removeIf(b -> b.at() > LONGEST);
        beats.sort(Comparator.comparingInt(Show.Beat::at));
        // 同一刻太多音只會糊成一團
        int at = -1, n = 0;
        for (int i = 0; i < beats.size(); i++) {
            n = beats.get(i).at() == at ? n + 1 : 1;
            at = beats.get(i).at();
            if (n > CHORD) beats.remove(i--);
        }
        if (beats.isEmpty()) throw new IllegalArgumentException("沒有音符 no notes");
        for (Show.Beat b : beats) needs.add(instrument(b.sound()));
        return this;
    }

    /** 「c4」「f#5」「bb3」。 */
    private static int key(String s) {
        int i = "c d ef g a b".indexOf(s.charAt(0)), k = s.charAt(1) == '#' ? 1 : s.charAt(1) == 'b' ? -1 : 0;
        if (i < 0 || s.charAt(0) == ' ') throw new IllegalArgumentException("note: " + s);
        return 12 * (Integer.parseInt(s.substring(k == 0 ? 1 : 2)) + 1) + i + k;
    }

    // ==================== 音符盒檔 ====================

    static Song nbs(File f) throws IOException {
        if (f.length() > 4_000_000) throw new IllegalArgumentException("太大 too large");
        ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(f.toPath())).order(ByteOrder.LITTLE_ENDIAN);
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
                if (tick * step <= LONGEST) raw.add(new Raw((int) Math.round(tick * step), layer, i < own && i < NBS.length ? i : 0, k + fine / 100.0, loud));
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
        Song s = new Song(List.of());
        for (Raw r : raw) {
            double loud = r.loud / 100.0 * (r.layer < layers ? volume[r.layer] : 100) / 100, k = r.key - 45;
            if (loud < 0.05) continue;
            while (k < -12) k += 12;
            while (k > 12) k -= 12;
            s.beats.add(beat(r.at, NBS[r.instrument], 1.2 + 1.8 * Math.min(1, loud), Math.pow(2, k / 12)));
        }
        return s.done();
    }

    private static void text(ByteBuffer b) {
        int n = b.getInt();
        if (n < 0 || n > b.remaining()) throw new IllegalArgumentException("不是音符盒檔 not a Note Block Studio file");
        b.position(b.position() + n);
    }
}
