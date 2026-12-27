package me.qian2.events;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 照網址抓一個小檔案。只在背景用。不能拿來連伺服器自己或內部網路，每次轉址都重新檢查。 */
final class Fetch {
    /** 抓回來的東西和檔名。 */
    record File(byte[] data, String name) {}

    /** 給管理員看的原因，key 是 advanced.yml 的訊息。 */
    static final class Refused extends IOException {
        final String key;
        final Object[] args;

        Refused(String key, Object... args) {
            super(key);
            this.key = key;
            this.args = args;
        }
    }

    static final int BIGGEST = 2 * 1024 * 1024;
    private static final int SECONDS = 25;
    /** 只有測試才會打開，讓它連得到本機。 */
    static boolean inside = false;

    private Fetch() {}

    static File get(String url) throws IOException, InterruptedException {
        URI at;
        try {
            at = direct(new URI(url.trim().replace(" ", "%20")));
        } catch (java.net.URISyntaxException e) {
            throw new Refused("song-bad-url");
        }
        String host = String.valueOf(at.getHost()).toLowerCase(Locale.ROOT);
        if (host.equals("youtu.be") || host.endsWith("youtube.com") || host.endsWith("spotify.com") || host.endsWith("bilibili.com")) throw new Refused("song-video");
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS);
        for (int hop = 0; hop < 6; hop++) {
            check(at);
            HttpRequest q = HttpRequest.newBuilder(at).timeout(Duration.ofSeconds(12)).header("User-Agent", "Mozilla/5.0 RandomEvents").header("Accept", "*/*").build();
            HttpResponse<InputStream> r = wait(http.sendAsync(q, HttpResponse.BodyHandlers.ofInputStream()), end);
            try (InputStream in = r.body()) {
                int code = r.statusCode();
                String to = r.headers().firstValue("Location").orElse(null);
                if (code >= 300 && code < 400 && to != null) {
                    try {
                        at = at.resolve(to.replace(" ", "%20"));
                    } catch (IllegalArgumentException e) {
                        throw new Refused("song-bad-url");
                    }
                    continue;
                }
                if (code == 404 || code == 410) throw new Refused("song-gone");
                if (code != 200) throw new Refused("song-refused", code);
                byte[] all = read(in, end);
                String said = r.headers().firstValue("Content-Disposition").orElse("");
                return new File(all, name(said, at));
            }
        }
        throw new Refused("song-refused", "redirects");
    }

    private static <T> T wait(CompletableFuture<T> f, long end) throws IOException, InterruptedException {
        try {
            return f.get(Math.max(1, end - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            f.cancel(true);
            throw new Refused("song-slow");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Refused x) throw x;
            if (e.getCause() instanceof java.net.http.HttpTimeoutException) throw new Refused("song-slow");
            throw new IOException(e.getCause());
        }
    }

    /** 對方一直慢慢送也不會等下去，時間到就關掉。 */
    private static byte[] read(InputStream in, long end) throws IOException, InterruptedException {
        CompletableFuture<byte[]> f = new CompletableFuture<>();
        Thread t = new Thread(() -> {
            try {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[16384];
                for (int n; (n = in.read(b)) > 0; ) {
                    if (o.size() + n > BIGGEST) throw new Refused("song-too-big", BIGGEST / 1024 / 1024);
                    o.write(b, 0, n);
                }
                f.complete(o.toByteArray());
            } catch (IOException | RuntimeException e) {
                f.completeExceptionally(e);
            }
        }, "RandomEvents song");
        t.setDaemon(true);
        t.start();
        return wait(f, end);
    }

    /** 檢查完馬上連，Java 會記住剛查到的位址，中間換不掉。 */
    private static void check(URI u) throws IOException {
        String scheme = String.valueOf(u.getScheme()).toLowerCase(Locale.ROOT);
        if (!scheme.equals("https") && !scheme.equals("http") || u.getHost() == null || u.getUserInfo() != null) throw new Refused("song-bad-url");
        if (inside) return;
        if (u.getPort() != -1 && u.getPort() != 80 && u.getPort() != 443) throw new Refused("song-bad-url");
        InetAddress[] all;
        try {
            all = InetAddress.getAllByName(u.getHost());
        } catch (java.net.UnknownHostException e) {
            throw new Refused("song-no-site", u.getHost());
        }
        for (InetAddress a : all) if (home(a)) throw new Refused("song-bad-url");
    }

    /** 本機、內部網路、保留的位址。 */
    static boolean home(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress()) return true;
        byte[] b = a.getAddress();
        int x = b[0] & 255, y = b[1] & 255;
        if (b.length == 4) return x == 0 || x >= 224 || x == 100 && y >= 64 && y < 128 || x == 192 && y == 0 && (b[2] & 255) == 0 || x == 198 && (y == 18 || y == 19);
        // 只收一般的 IPv6，裡面包著 IPv4 的不收
        return (x & 0xE0) != 0x20 || x == 0x20 && (y == 2 || y == 1 && b[2] == 0 && b[3] == 0);
    }

    /** 網頁的分享網址換成檔案本身的。 */
    static URI direct(URI u) throws java.net.URISyntaxException {
        String h = String.valueOf(u.getHost()).toLowerCase(Locale.ROOT), s = u.toString();
        if (h.equals("github.com")) return new URI(s.replaceFirst("/blob/", "/raw/"));
        if (h.endsWith("dropbox.com")) return new URI(s.contains("dl=0") ? s.replace("dl=0", "dl=1") : s);
        Matcher m = Pattern.compile("/file/d/([\\w-]+)").matcher(s);
        if (h.equals("drive.google.com") && m.find()) return new URI("https://drive.google.com/uc?export=download&id=" + m.group(1));
        return u;
    }

    private static String name(String said, URI at) {
        Matcher star = Pattern.compile("filename\\*\\s*=\\s*[\\w-]*'[^']*'([^;]+)", Pattern.CASE_INSENSITIVE).matcher(said), plain = Pattern.compile("filename\\s*=\\s*\"?([^\";]+)", Pattern.CASE_INSENSITIVE).matcher(said);
        if (star.find()) return decode(star.group(1));
        if (plain.find()) return new String(plain.group(1).getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        String p = at.getRawPath() == null ? "" : at.getRawPath();
        return decode(p.substring(p.lastIndexOf('/') + 1));
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return s;
        }
    }
}
