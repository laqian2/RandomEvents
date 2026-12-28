package me.qian2.events;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 把 MIDI 變成音符盒檔。每個音照原本的樂器換成最像的音符盒，太高太低的移八度，
 * 同時太多音的地方先留主旋律、低音和大聲的。自己讀檔，不靠 Java 的音效模組，精簡版的 Java 沒有那個。
 */
final class Midi {
    /** 做好的檔案，和主旋律用的樂器。cut 是超過 6 分鐘，後面沒收。title 是檔案裡寫的歌名，沒有是空的。 */
    record Made(byte[] nbs, String lead, int notes, boolean cut, String title) {}

    /** 音符盒檔裡的樂器號碼。trumpet 不在內建的 16 種裡，寫成自訂樂器。 */
    private static final List<String> NBS = List.of("harp", "bass", "basedrum", "snare", "hat", "guitar", "flute", "bell", "chime", "xylophone", "iron_xylophone", "cow_bell", "didgeridoo", "bit", "banjo", "pling", "trumpet");
    /** 同一刻最多幾個音、每秒最多幾個音。再多只會糊成一團，也多傳封包。 */
    private static final int CHORD = 10, SECOND = 80, LONGEST = 20 * 60 * 6, MOST = 400_000;

    /** 照時間排好的事件。kind：0 音符、1 換樂器、2 音量、3 表情、4 快慢、5 放開、6 推弦滑音、7 其他控制。 */
    private record Event(long tick, int order, int kind, int channel, int a, int b) {}

    private static final class Note {
        final double at, loud;
        final int channel, program;
        /** 推弦、滑音、整軌移調都算進去以後的音高。 */
        int key;
        /** 按到什麼時候。0 是不知道。 */
        double end;

        Note(double at, int channel, int program, int key, double loud) {
            this.at = at;
            this.channel = channel;
            this.program = program;
            this.key = key;
            this.loud = loud;
        }

        /** 會一直響的樂器：風琴、弦樂、合唱、吹的、電子音。鋼琴和吉他彈一下本來就會停。 */
        boolean holds() { return channel != 9 && (program >= 16 && program <= 23 || program >= 40 && program <= 44 || program >= 48 && program <= 54 || program >= 56 && program <= 103); }
    }

    private static final class Out {
        int at, key, real, channel = -1;
        double from, to;
        String instrument;
        double loud, worth;
    }

    private final List<Event> events = new ArrayList<>();
    private final Map<Integer, String> names = new HashMap<>();
    private String title = "";

    private Midi() {}

    static boolean is(byte[] b) { return b.length > 14 && (starts(b, 0, "MThd") || starts(b, 0, "RIFF") && starts(b, 8, "RMID")); }

    private static boolean starts(byte[] b, int at, String s) {
        for (int i = 0; i < s.length(); i++) if (at + i >= b.length || b[at + i] != s.charAt(i)) return false;
        return true;
    }

    static Made convert(byte[] file) {
        ByteBuffer b = ByteBuffer.wrap(file);
        if (starts(file, 0, "RIFF")) {
            int i = 12;
            while (i + 4 < file.length && !starts(file, i, "MThd")) i++;
            b.position(i);
        }
        if (b.remaining() < 14 || b.getInt() != 0x4D546864) throw new IllegalArgumentException("不是 MIDI not a MIDI file");
        int head = b.getInt(), start = b.position();
        b.getShort();
        b.getShort();
        int division = b.getShort();
        if (head < 6 || head > b.limit() - start) throw new IllegalArgumentException("MIDI 壞了 broken MIDI file");
        b.position(start + head);
        Midi m = new Midi();
        int tracks = 0;
        while (b.remaining() >= 8) {
            int id = b.getInt(), n = b.getInt();
            // 有些檔案的長度寫錯，讀到底為止
            if (n < 0 || n > b.remaining()) n = b.remaining();
            ByteBuffer t = b.slice(b.position(), n);
            b.position(b.position() + n);
            if (id == 0x4D54726B) try {
                m.track(t, tracks++ == 0);
            } catch (BufferUnderflowException | IllegalArgumentException e) {
                // 這一軌後半壞了，前面讀到的照用
                if (m.events.size() >= MOST) throw new IllegalArgumentException("音太多 too many notes");
            }
        }
        return m.make(division);
    }

    // ==================== 讀 ====================

    private static int number(ByteBuffer b) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            int x = b.get();
            n = n << 7 | x & 127;
            if (x >= 0) return n;
        }
        throw new IllegalArgumentException("number");
    }

    private void add(long tick, int kind, int channel, int a, int b) {
        if (events.size() >= MOST) throw new IllegalArgumentException("音太多 too many notes");
        events.add(new Event(tick, events.size(), kind, channel, a, b));
    }

    private void track(ByteBuffer b, boolean first) {
        long tick = 0;
        int status = 0;
        String name = "";
        while (b.hasRemaining()) {
            tick += number(b);
            int x = b.get() & 255;
            if (x < 128) {
                if (status == 0) throw new IllegalArgumentException("status");
                b.position(b.position() - 1);
                x = status;
            }
            if (x == 255) {
                int what = b.get(), n = number(b);
                byte[] d = new byte[Math.min(n, b.remaining())];
                b.get(d);
                if (what == 0x2F) return;
                if (what == 0x51 && d.length >= 3) add(tick, 4, 0, (d[0] & 255) << 16 | (d[1] & 255) << 8 | d[2] & 255, 0);
                if (what == 3 && first && title.isEmpty()) title = title(d);
                if (what == 3 || what == 4) name += " " + new String(d, StandardCharsets.ISO_8859_1).toLowerCase(java.util.Locale.ROOT);
                continue;
            }
            if (x >= 240) {
                if (x != 240 && x != 247) throw new IllegalArgumentException("status");
                int n = number(b);
                b.position(Math.min(b.limit(), b.position() + n));
                continue;
            }
            status = x;
            int c = x & 15, a = b.get() & 127, v = (x >> 4) == 12 || (x >> 4) == 13 ? 0 : b.get() & 127;
            switch (x >> 4) {
                case 8 -> add(tick, 5, c, a, 0);
                case 9 -> {
                    if (v == 0) {
                        add(tick, 5, c, a, 0);
                        break;
                    }
                    add(tick, 0, c, a, v);
                    names.putIfAbsent(c, name);
                }
                case 11 -> {
                    if (a == 7 || a == 11) add(tick, a == 7 ? 2 : 3, c, v, 0);
                    else if (a == 0 || a == 6 || a >= 98 && a <= 101 || a == 121) add(tick, 7, c, a, v);
                }
                case 14 -> add(tick, 6, c, (v << 7 | a) - 8192, 0);
                case 12 -> add(tick, 1, c, a, 0);
                default -> { }
            }
        }
    }

    // ==================== 換 ====================

    private Made make(int division) {
        events.sort(Comparator.comparingLong(Event::tick).thenComparing(e -> e.kind == 0).thenComparingInt(Event::order));
        int[] program = new int[16], volume = new int[16], feeling = new int[16];
        java.util.Arrays.fill(volume, 100);
        java.util.Arrays.fill(feeling, 127);
        // 負的是用影格算時間，跟快慢無關
        boolean film = division < 0;
        double per = film ? 1.0 / Math.max(1, -(division >> 8) * (division & 255)) : 0.5 / Math.max(1, division), time = 0;
        long was = 0;
        List<Note> notes = new ArrayList<>();
        Note[] held = new Note[16 * 128];
        // 推弦：每個聲道在什麼時候偏多少半音
        List<List<double[]>> bends = new ArrayList<>();
        for (int i = 0; i < 16; i++) bends.add(new ArrayList<>());
        int[] pick = new int[16], shift = new int[16], bent = new int[16];
        java.util.Arrays.fill(pick, -1);
        double[] range = new double[16];
        java.util.Arrays.fill(range, 2);
        // 有些檔案把鼓放在別的聲道
        boolean[] kit = new boolean[16];
        for (int i = 0; i < 16; i++) kit[i] = i == 9 || names.getOrDefault(i, "").matches(".*\\b(drums?|drum ?(kit|set)|percussion)\\b.*") && !names.get(i).contains("steel");
        Map<Double, Double> pace = new HashMap<>();
        // 每一段的快慢：從什麼時候開始、一拍多久
        List<double[]> parts = new ArrayList<>();
        for (Event e : events) {
            double gone = (e.tick - was) * per;
            time += gone;
            was = e.tick;
            if (!film) pace.merge(per * division, gone, Double::sum);
            if (!film && (parts.isEmpty() || parts.get(parts.size() - 1)[1] != per * division)) parts.add(new double[]{time - gone, per * division});
            switch (e.kind) {
                case 6 -> {
                    bent[e.channel] = e.a;
                    bends.get(e.channel).add(new double[]{time, e.a / 8192.0 * range[e.channel]});
                }
                case 7 -> {
                    int c = e.channel;
                    switch (e.a) {
                        case 0 -> { if (c != 9) kit[c] = e.b == 127 || e.b == 120; }
                        case 98, 99 -> pick[c] = -1;
                        case 101 -> pick[c] = e.b << 7 | Math.max(0, pick[c]) & 127;
                        case 100 -> pick[c] = Math.max(0, pick[c]) & ~127 | e.b;
                        case 6 -> {
                            if (pick[c] == 0 && e.b > 0 && e.b <= 24) {
                                range[c] = e.b;
                                if (bent[c] != 0) bends.get(c).add(new double[]{time, bent[c] / 8192.0 * e.b});
                            } else if (pick[c] == 2) shift[c] = Math.max(-24, Math.min(24, e.b - 64));
                        }
                        default -> {
                            bent[c] = 0;
                            bends.get(c).add(new double[]{time, 0});
                        }
                    }
                }
                case 1 -> program[e.channel] = e.a;
                case 2 -> volume[e.channel] = e.a;
                case 3 -> feeling[e.channel] = e.a;
                case 5 -> {
                    Note n = held[e.channel * 128 + e.a];
                    if (n != null) n.end = time;
                    held[e.channel * 128 + e.a] = null;
                }
                case 4 -> { if (!film && e.a > 0) per = e.a / 1e6 / Math.max(1, division); }
                default -> {
                    double loud = e.b / 127.0 * volume[e.channel] / 100 * feeling[e.channel] / 127;
                    if (loud <= 0.02) break;
                    Note n = new Note(time, kit[e.channel] ? 9 : e.channel, program[e.channel], kit[e.channel] ? e.a : Math.max(0, Math.min(127, e.a + shift[e.channel])), loud);
                    if (held[e.channel * 128 + e.a] != null) held[e.channel * 128 + e.a].end = time;
                    held[e.channel * 128 + e.a] = n;
                    notes.add(n);
                }
            }
        }
        if (notes.isEmpty()) throw new IllegalArgumentException("沒有音符 no notes");
        double beat = pace.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(0.0), first = notes.get(0).at;
        for (Note n : notes) if (n.channel != 9 && !bends.get(n.channel).isEmpty()) n.key = Math.max(0, Math.min(127, n.key + bend(bends.get(n.channel), n.at, n.end > n.at ? n.end : n.at + 0.3)));
        int melody = melody(notes);
        Map<Integer, Integer> moved = octaves(notes);
        List<Out> out = new ArrayList<>();
        grid(parts, time);
        double zero = Math.rint(tick(parts, first));
        boolean cut = false;
        for (Note n : notes) {
            double at = Math.max(0, tick(parts, n.at) - zero);
            if (at > LONGEST) {
                cut = true;
                break;
            }
            Out o = n.channel == 9 ? drum(n) : tone(n, moved);
            if (o == null) continue;
            o.at = (int) Math.round(at);
            o.loud = n.loud * (n.channel == melody ? 1 : n.channel == 9 ? 0.6 : 0.75);
            o.worth = n.channel == melody ? 3 + n.key / 200.0 : n.loud + (n.channel == 9 ? 0 : 0.3);
            o.real = n.key;
            o.channel = n.channel == 9 ? -1 : n.channel;
            o.from = n.at;
            o.to = n.end > n.at ? n.end : n.at + 0.2;
            out.add(o);
            // 音符盒響一下就沒了，拉長的音中間輕輕補幾下，聽起來才連著
            double step = Math.max(0.35, Math.min(0.8, beat));
            if (n.holds() && n.end - n.at > step * 1.6) for (int i = 1; i <= 16 && n.at + step * i < n.end - step * 0.4; i++) {
                double t = tick(parts, n.at + step * i) - zero;
                if (t <= LONGEST) out.add(like(o, (int) Math.round(t), o.instrument, o.key, 0.42, 0.05 + n.loud * 0.2));
            }
            // 鋼琴的低音和高音要借別的音色，疊一點鋼琴自己的聲音上去，才像同一台
            if (piano(n) && !o.instrument.equals("harp")) {
                Out p = out("harp", n.key);
                out.add(like(o, o.at, "harp", p.key, 0.5, 0.1 + n.loud * 0.2));
                if (o.instrument.equals("bell")) o.loud *= 0.7;
            }
        }
        out = thin(alone(out));
        if (out.isEmpty()) throw new IllegalArgumentException("沒有音符 no notes");
        Map<String, Integer> count = new HashMap<>();
        for (Out o : out) if (o.worth >= 3) count.merge(o.instrument, 1, Integer::sum);
        String lead = count.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
        return new Made(write(out), lead, out.size(), cut, title);
    }

    private static Out like(Out o, int at, String instrument, int key, double loud, double worth) {
        Out x = new Out();
        x.at = at;
        x.instrument = instrument;
        x.key = key;
        x.real = o.real;
        x.loud = o.loud * loud;
        x.worth = worth;
        return x;
    }

    private static boolean piano(Note n) { return n.channel != 9 && (n.program < 8 || n.program == 46); }

    /** 吹的樂器一次只吹得出一個音，同時好幾個的只留主旋律或最高的，其他的交給鋼琴。 */
    private static List<Out> alone(List<Out> in) {
        Map<String, Out> best = new HashMap<>();
        for (Out o : in) if (List.of("flute", "trumpet", "didgeridoo").contains(o.instrument)) best.merge(o.at + o.instrument, o, (a, b) -> a.worth + a.real / 1000.0 >= b.worth + b.real / 1000.0 ? a : b);
        for (Out o : in) {
            Out b = best.get(o.at + o.instrument);
            if (b == null || b == o) continue;
            Out p = out(o.real < 54 ? "bass" : "harp", o.real);
            o.instrument = p.instrument;
            o.key = p.key;
        }
        return in;
    }

    /** 檔案裡寫的歌名。編碼看不懂的不要用。 */
    private static String title(byte[] d) {
        try {
            String s = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(d)).toString().trim();
            return s.length() < 3 || s.length() > 60 || s.matches("(?i)(track|untitled|staff|piano|channel|conductor|tempo|control|midi|new song|sequence).*") || !s.matches(".*\\p{L}{2,}.*") ? "" : s;
        } catch (java.nio.charset.CharacterCodingException e) {
            return "";
        }
    }

    /** 遊戲一秒只有 20 刻。十六分音符差一點點就剛好整數刻的，整首稍微調快或調慢，節奏才會平均。 */
    private static double even(double beat) {
        double u = beat * 20 / 4;
        // 太快的改看八分音符
        if (u < 2) u *= 2;
        long r = Math.round(u);
        return r > 0 && Math.abs(r / u - 1) <= 0.09 ? r / u : 1;
    }

    /** 每一段各自對齊遊戲的刻：起點放在整數刻上，再照這一段的快慢微調。後面補上兩格：從第幾刻開始、一秒幾刻。 */
    private static void grid(List<double[]> parts, double end) {
        if (parts.isEmpty()) parts.add(new double[]{0, 0});
        double at = 0;
        for (int i = 0; i < parts.size(); i++) {
            double[] p = parts.get(i);
            double till = i + 1 < parts.size() ? parts.get(i + 1)[0] : end;
            double k = p[1] > 0 ? even(p[1]) : 1;
            // 忽快忽慢的地方是彈的人的感情，差得多就照原本的
            if (till - p[0] < p[1] * 4 && Math.abs(k - 1) > 0.065) k = 1;
            if (k != 1 || p[1] > 0 && Math.abs(p[1] * 5 - Math.rint(p[1] * 5)) < 1e-6) at = Math.rint(at);
            parts.set(i, new double[]{p[0], p[1], at, 20 * k});
            at += (till - p[0]) * 20 * k;
        }
    }

    private static double tick(List<double[]> parts, double time) {
        int a = 0, b = parts.size() - 1;
        while (a < b) {
            int m = (a + b + 1) / 2;
            if (parts.get(m)[0] <= time + 1e-9) a = m;
            else b = m - 1;
        }
        double[] p = parts.get(a);
        return p[2] + (time - p[0]) * p[3];
    }

    /** 猜哪個聲道是主旋律：名字有寫的優先，再來是音高、大聲、不太彈和弦、音夠多的。 */
    private int melody(List<Note> notes) {
        double best = -1e9;
        int at = -1, all = 0;
        for (Note n : notes) if (n.channel != 9) all++;
        for (int c = 0; c < 16; c++) {
            if (c == 9) continue;
            double high = 0, loud = 0;
            int n = 0;
            Set<Long> times = new HashSet<>();
            for (Note x : notes) if (x.channel == c) {
                n++;
                high += x.key;
                loud += x.loud;
                times.add(Math.round(x.at * 20));
            }
            if (n == 0) continue;
            double score = Math.min(84, high / n) + 25 * loud / n - 12 * (n / (double) times.size() - 1);
            if (n < all * 0.08) score -= 40;
            if (names.getOrDefault(c, "").matches(".*(melod|vocal|voice|lead|sing).*")) score += 30;
            if (score > best) {
                best = score;
                at = c;
            }
        }
        return at;
    }

    private static Out out(String i, int key) {
        Out o = new Out();
        o.instrument = i;
        int low = Song.DRUMS.contains(i) ? key : Song.LOW.get(i), k = key;
        while (k < low) k += 12;
        while (k > low + 24) k -= 12;
        o.key = Song.DRUMS.contains(i) ? key : k - low - 12 + 45;
        return o;
    }

    /** 按著的這段時間裡，大部分是偏幾個半音。只取整數，抖音和差一點點的不算，才不會走音。 */
    private static int bend(List<double[]> l, double from, double to) {
        Map<Integer, Double> long_ = new HashMap<>();
        int a = 0, b = l.size();
        while (a < b) {
            int m = (a + b) / 2;
            if (l.get(m)[0] <= from + 1e-9) a = m + 1;
            else b = m;
        }
        double now = a == 0 ? 0 : l.get(a - 1)[1], at = from;
        for (int i = a; i < l.size() && l.get(i)[0] < to; i++) {
            long_.merge((int) Math.round(now), l.get(i)[0] - at, Double::sum);
            at = l.get(i)[0];
            now = l.get(i)[1];
        }
        long_.merge((int) Math.round(now), to - at, Double::sum);
        return long_.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(0);
    }

    /** 一個人的旋律要一起移八度，不能只有超出去的那幾個音跳上跳下。 */
    private static Map<Integer, Integer> octaves(List<Note> notes) {
        Map<Integer, List<Integer>> pipes = new HashMap<>(), parts = new HashMap<>();
        for (Note n : notes) if (n.channel != 9) pipes.computeIfAbsent(n.channel, x -> new ArrayList<>()).add(n.key);
        Map<Integer, Integer> out = new HashMap<>();
        // 吹的主要在高音的，低的那幾個也給他吹
        pipes.forEach((c, l) -> { if (l.stream().filter(k -> k >= 54).count() >= l.size() * 0.95 && l.stream().mapToInt(k -> k).average().orElse(0) >= 62) out.put(-1 - c, 1); });
        for (Note n : notes) if (n.channel != 9) {
            String i = named(n, out);
            if (i != null && !Song.DRUMS.contains(i)) parts.computeIfAbsent(n.channel * 32 + NBS.indexOf(i), x -> new ArrayList<>()).add(n.key);
        }
        parts.forEach((p, l) -> out.put(p, Song.shift(l, Song.LOW.get(NBS.get(p % 32)))));
        return out;
    }

    private static Out tone(Note n, Map<Integer, Integer> moved) {
        String i = named(n, moved);
        return i == null ? null : out(i, Song.DRUMS.contains(i) ? 45 : n.key + moved.getOrDefault(n.channel * 32 + NBS.indexOf(i), 0));
    }

    private static String named(Note n, Map<Integer, Integer> moved) {
        int p = n.program, k = n.key;
        String piano = k < 54 ? "bass" : k <= 78 ? "harp" : "bell", pipe = k >= (moved.containsKey(-1 - n.channel) ? 50 : 66) ? "flute" : piano;
        return switch (p / 8) {
            // 鐘琴、音樂盒、木琴：照真正的音高挑音域合的，不要整段移八度
            case 1 -> k < 54 ? "bass" : k < 78 ? (p == 10 || p == 15 ? "harp" : "iron_xylophone") : p == 12 || p == 13 ? "xylophone" : p == 10 || p == 14 ? "chime" : "bell";
            case 2, 6 -> pipe;
            case 3 -> k < 42 ? "bass" : k <= 66 ? "guitar" : k <= 78 ? "banjo" : "bell";
            case 4 -> "bass";
            case 5 -> p == 47 ? "bass" : p == 45 || p == 46 ? piano : pipe;
            case 7 -> k < 54 ? "didgeridoo" : k <= 78 ? "trumpet" : "flute";
            case 8, 9 -> k >= (moved.containsKey(-1 - n.channel) ? 50 : 66) ? "flute" : k >= 54 ? "harp" : "didgeridoo";
            case 10 -> k < 54 ? "bass" : k <= 78 ? "pling" : "bell";
            case 13 -> p == 108 ? (k < 78 ? "iron_xylophone" : "xylophone") : p >= 109 ? pipe : "banjo";
            case 14 -> switch (p) {
                case 112 -> "bell";
                case 113 -> "cow_bell";
                case 114 -> "iron_xylophone";
                case 115 -> "hat";
                case 119 -> null;
                default -> "basedrum";
            };
            // 槍聲、電話、直升機
            case 15 -> null;
            default -> piano;
        };
    }

    /** 鼓的聲道，每個音高是一種鼓。後面的數字是音符盒的音高，45 是原本的聲音。 */
    private static Out drum(Note n) {
        return switch (n.key) {
            case 35, 36 -> out("basedrum", 42);
            case 41, 43 -> out("basedrum", 45);
            case 45, 47, 64, 66, 61 -> out("basedrum", 49);
            case 48, 50, 60, 62, 63, 65 -> out("basedrum", 54);
            case 37 -> out("hat", 40);
            case 38, 40 -> out("snare", 45);
            case 39 -> out("snare", 51);
            case 42, 44, 70, 82 -> out("hat", 54);
            case 46, 54, 69 -> out("hat", 50);
            case 49, 52, 55, 57 -> out("snare", 38);
            case 51, 53, 59 -> out("hat", 57);
            case 56 -> out("cow_bell", 78);
            case 75, 76, 77 -> out("hat", 45);
            case 80, 81 -> out("chime", 96);
            default -> null;
        };
    }

    /** 重複的合成一個，太擠的地方只留重要的。 */
    private static List<Out> thin(List<Out> in) {
        Map<Integer, List<Out>> ticks = new java.util.TreeMap<>();
        for (Out o : in) {
            List<Out> l = ticks.computeIfAbsent(o.at, x -> new ArrayList<>());
            // 很快的兩個音擠到同一刻會變成刺耳的半音，留長的那個
            Out rub = o.channel < 0 ? null : l.stream().filter(x -> x.channel == o.channel && x.real != o.real && Math.abs(x.real - o.real) <= 2 && Math.abs(x.from - o.from) > 0.012).findFirst().orElse(null);
            if (rub != null) {
                if (o.to - o.from > rub.to - rub.from) l.set(l.indexOf(rub), o);
                continue;
            }
            Out same = l.stream().filter(x -> x.instrument.equals(o.instrument) && (x.key == o.key || Song.DRUMS.contains(o.instrument))).findFirst().orElse(null);
            if (same == null) l.add(o);
            else if (o.worth > same.worth) l.set(l.indexOf(same), o);
        }
        Comparator<Out> worth = Comparator.comparingDouble((Out o) -> -o.worth);
        List<Out> all = new ArrayList<>(), second = new ArrayList<>();
        int now = 0;
        for (List<Out> l : ticks.values()) {
            // 最低的音撐著和聲
            l.stream().filter(o -> o.instrument.equals("bass") || o.instrument.equals("didgeridoo")).min(Comparator.comparingInt(o -> o.key)).ifPresent(o -> o.worth += 1);
            l.sort(worth);
            if (l.get(0).at / 20 != now) {
                flush(second, all, worth);
                now = l.get(0).at / 20;
            }
            second.addAll(l.subList(0, Math.min(CHORD, l.size())));
        }
        flush(second, all, worth);
        all.sort(Comparator.comparingInt((Out o) -> o.at).thenComparing(worth));
        // 大聲小聲照這首自己的範圍，不然有些檔案整首都很小聲
        double[] loud = all.stream().mapToDouble(o -> o.loud).sorted().toArray();
        if (loud.length > 0) for (Out o : all) o.loud = Math.max(0.15, Math.min(1, o.loud / loud[(int) ((loud.length - 1) * 0.95)]));
        return all;
    }

    private static void flush(List<Out> second, List<Out> all, Comparator<Out> worth) {
        second.sort(worth);
        all.addAll(second.subList(0, Math.min(SECOND, second.size())));
        second.clear();
    }

    // ==================== 寫 ====================

    /** 音符盒檔第 4 版，一格就是一刻。 */
    private static byte[] write(List<Out> l) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        two(o, 0);
        o.write(4);
        o.write(16);
        two(o, l.get(l.size() - 1).at);
        two(o, CHORD);
        for (int i = 0; i < 4; i++) four(o, 0);
        two(o, 2000);
        for (int i = 0; i < 3 + 20; i++) o.write(i == 2 ? 4 : 0);
        four(o, 0);
        for (int i = 0; i < 4; i++) o.write(0);
        int at = -1;
        boolean open = false;
        for (Out x : l) {
            if (x.at != at) {
                if (open) two(o, 0);
                two(o, x.at - at);
                at = x.at;
                open = true;
            }
            two(o, 1);
            o.write(NBS.indexOf(x.instrument));
            o.write(x.key);
            o.write((int) Math.round(x.loud * 100));
            o.write(100);
            two(o, 0);
        }
        two(o, 0);
        two(o, 0);
        for (int i = 0; i < CHORD; i++) {
            four(o, 0);
            o.write(0);
            o.write(100);
            o.write(100);
        }
        // 自訂樂器：名字、聲音檔、音高、要不要按鍵
        o.write(1);
        for (String s : List.of("Trumpet", "minecraft/block/note_block/trumpet.ogg")) {
            four(o, s.length());
            o.writeBytes(s.getBytes(StandardCharsets.US_ASCII));
        }
        o.write(45);
        o.write(1);
        return o.toByteArray();
    }

    private static void two(ByteArrayOutputStream o, int n) {
        o.write(n);
        o.write(n >> 8);
    }

    private static void four(ByteArrayOutputStream o, int n) {
        two(o, n);
        two(o, n >> 16);
    }
}
