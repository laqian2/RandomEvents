package me.qian2.events;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** 一個用展示實體拼成的東西：幾片方塊，加上會擺動的關節。面向 +z。 */
final class Model {
    /** 一片。kite 是把方塊壓成菱形薄片。 */
    record Piece(String block, Vector3f at, Vector3f size, Quaternionf turn, boolean kite, boolean glow, int joint) {}

    /** 會來回擺的關節，swing 是幅度（度），every 是幾 tick 擺一次。 */
    record Joint(int parent, Vector3f pivot, Vector3f axis, float swing, float rest, int every, float phase) {}

    final String id;
    final List<Piece> pieces = new ArrayList<>();
    final List<Joint> joints = new ArrayList<>();
    final Map<String, List<String>> colors = new HashMap<>();
    final int beat;
    /** 大概多大、中心多高，退場時的煙要照這個大小。 */
    private float span, middle;
    float tall;

    Model(String id, ConfigurationSection c) {
        this.id = id;
        beat = Math.max(2, Math.min(40, c == null ? 10 : c.getInt("beat", 10)));
        if (c == null) return;
        ConfigurationSection cs = c.getConfigurationSection("colors");
        if (cs != null) for (String k : cs.getKeys(false)) {
            List<String> l = cs.getStringList(k);
            l.forEach(Model::check);
            if (!l.isEmpty()) colors.put(k, l);
        }
        List<String> names = new ArrayList<>();
        ConfigurationSection js = c.getConfigurationSection("joints");
        if (js != null) for (String k : js.getKeys(false)) {
            ConfigurationSection j = js.getConfigurationSection(k);
            String up = j.getString("in");
            int parent = up == null ? -1 : names.indexOf(up);
            if (up != null && parent < 0) throw new IllegalArgumentException("joint " + up);
            String a = j.getString("axis", "x");
            joints.add(new Joint(parent, vec(j.getString("pivot", "0 0 0")), a.equals("x") ? new Vector3f(1, 0, 0) : a.equals("y") ? new Vector3f(0, 1, 0) : new Vector3f(0, 0, 1),
                    (float) j.getDouble("swing"), (float) j.getDouble("rest"), Math.max(4, j.getInt("every", 40)), (float) j.getDouble("phase")));
            names.add(k);
        }
        for (String s : c.getStringList("parts")) {
            String[] p = s.split(";");
            String block = p[0].trim();
            if (block.startsWith("$")) {
                if (!colors.containsKey(block.substring(1))) throw new IllegalArgumentException(block);
            } else check(block);
            Vector3f at = new Vector3f(), size = new Vector3f(1, 1, 1);
            Quaternionf turn = new Quaternionf();
            boolean kite = false, glow = false;
            int joint = -1;
            for (int i = 1; i < p.length; i++) {
                String[] w = p[i].trim().split("\\s+", 2);
                switch (w[0]) {
                    case "at" -> at = vec(w[1]);
                    case "size" -> size = vec(w[1]);
                    case "turn" -> {
                        Vector3f t = vec(w[1]);
                        turn.rotateY(rad(t.y)).rotateX(rad(t.x)).rotateZ(rad(t.z));
                    }
                    case "kite" -> kite = true;
                    case "glow" -> glow = true;
                    case "on" -> {
                        joint = names.indexOf(w[1].trim());
                        if (joint < 0) throw new IllegalArgumentException("joint " + w[1]);
                    }
                    default -> throw new IllegalArgumentException(w[0]);
                }
            }
            pieces.add(new Piece(block, at, size, turn, kite, glow, joint));
        }
        if (pieces.isEmpty()) throw new IllegalArgumentException("parts");
        float low = 1e9f, high = -1e9f;
        for (Piece p : pieces) {
            float r = Math.max(p.size.x, Math.max(p.size.y, p.size.z)) / 2;
            low = Math.min(low, p.at.y - p.size.y / 2);
            high = Math.max(high, p.at.y + p.size.y / 2);
            span = Math.max(span, (float) Math.hypot(p.at.x, p.at.z) + r);
        }
        middle = (low + high) / 2;
        tall = high;
    }

    private static void check(String b) {
        if (b.startsWith("item:") ? Material.matchMaterial(b.substring(5)) == null : data(b) == null) throw new IllegalArgumentException(b);
    }

    private static BlockData data(String b) {
        try {
            return Bukkit.createBlockData(b.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static Vector3f vec(String s) {
        String[] p = s.trim().split("\\s+");
        if (p.length != 3) throw new IllegalArgumentException(s);
        return new Vector3f(Float.parseFloat(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2]));
    }

    private static float rad(float d) { return (float) Math.toRadians(d); }

    private static final Quaternionf NONE = new Quaternionf(), DIAMOND = new Quaternionf().rotateY((float) Math.PI / 4);

    /** 擺在世界裡的一個。所有片都在同一個位置，靠各自的變形撐開，所以搬動只要一起傳送。 */
    final class Puppet {
        final List<Display> parts = new ArrayList<>();
        final Map<String, String> picked = new HashMap<>();
        private final float scale, offset, view, lean;
        /**
         * 實體放在腳底往上一格，造型再往下畫回來。遊戲拿實體那一格的亮度來照整個人，
         * 放在腳底的話，上坡時滑過方塊裡面就整個變黑。頭上是方塊的（倒掛、縫隙裡的）照舊。
         */
        private final float up;
        private final int light;
        private final Quaternionf tilt;
        private int posed, glide;
        /** 這一刻才生出來的，下一拍再開始長，不然會一出現就是全尺寸。 */
        private boolean fresh;
        private final boolean grown;
        /** 現在借用的光；沒有在方塊裡就是 null。 */
        private Display.Brightness beside;
        Location at;
        /** 正在縮小或已經縮到看不見。 */
        boolean faded;

        /** grow 是要不要從小慢慢長出來，遠處出現時比較不突兀。 */
        Puppet(Location at, float scale, float view, boolean grow, float lean, int light, Random rng) { this(at, scale, view, grow, lean, light, rng, Map.of()); }

        /** like 是同一個人換姿勢時，原本那身衣服的顏色。 */
        Puppet(Location at, float scale, float view, boolean grow, float lean, int light, Random rng, Map<String, String> like) {
            tilt = lean == 0 ? null : new Quaternionf().rotateZ(rad(lean));
            this.at = at.clone();
            this.scale = scale;
            this.view = view;
            this.lean = lean;
            this.light = light;
            grown = !grow;
            up = at.clone().add(0, 1, 0).getBlock().getType().isOccluding() ? 0 : 1;
            Location base = lifted(at);
            beside = beside(base.getBlock());
            offset = rng.nextFloat();
            colors.forEach((k, l) -> picked.put(k, like.getOrDefault(k, l.get(rng.nextInt(l.size())))));
            for (Piece p : pieces) {
                String b = p.block.startsWith("$") ? picked.get(p.block.substring(1)) : p.block;
                java.util.function.Consumer<Display> set = d -> {
                    d.setPersistent(false);
                    d.addScoreboardTag(Show.TAG);
                    d.setViewRange(view);
                    d.setTeleportDuration(0);
                    if (p.glow) d.setBrightness(new Display.Brightness(15, 15));
                    else if (light > 0) d.setBrightness(new Display.Brightness(light, 15));
                    else if (beside != null) d.setBrightness(beside);
                    d.setTransformation(form(p, 0, grown ? 1 : 0.02f));
                };
                parts.add(b.startsWith("item:")
                        ? at.getWorld().spawn(base, ItemDisplay.class, d -> { d.setItemStack(new ItemStack(Material.matchMaterial(b.substring(5)))); set.accept(d); })
                        : at.getWorld().spawn(base, BlockDisplay.class, d -> { d.setBlock(data(b)); set.accept(d); }));
            }
        }

        private Transformation form(Piece p, int t, float k) {
            Vector3f c = new Vector3f(p.at);
            Quaternionf q = new Quaternionf(p.turn);
            for (int j = p.joint; j >= 0; j = joints.get(j).parent) {
                Joint o = joints.get(j);
                float a = rad(o.rest + o.swing * (float) Math.sin(2 * Math.PI * (t / (double) o.every + o.phase + offset)));
                Quaternionf r = new Quaternionf().rotateAxis(a, o.axis);
                c.sub(o.pivot).rotate(r).add(o.pivot);
                q.premul(r);
            }
            if (tilt != null) {
                c.rotate(tilt);
                q.premul(tilt);
            }
            Vector3f size = new Vector3f(p.size);
            if (p.kite) size.mul(0.70711f, 1, 0.70711f);
            size.mul(scale * k);
            c.mul(scale * k);
            Quaternionf right = p.kite ? DIAMOND : NONE;
            if (!p.block.startsWith("item:")) c.sub(new Vector3f(0.5f, 0.5f, 0.5f).rotate(right).mul(size).rotate(q));
            c.y -= up;
            return new Transformation(c, q, size, new Quaternionf(right));
        }

        /** 擺動關節。age 是出現後過了幾 tick；太早叫也沒關係，會等到下一拍。 */
        void pose(int age) {
            if (fresh) {
                fresh = false;
                return;
            }
            boolean first = !grown && posed == 0;
            if (age < posed) return;
            int take = first ? 40 : beat;
            if (first || !joints.isEmpty()) for (int i = 0; i < parts.size(); i++) {
                Piece p = pieces.get(i);
                if (!first && p.joint < 0) continue;
                shape(parts.get(i), form(p, age + take, 1), take);
            }
            posed = joints.isEmpty() ? Integer.MAX_VALUE : age + take;
        }

        /** 縮到不見。之後要自己 remove。 */
        void shrink(int ticks) {
            posed = Integer.MAX_VALUE;
            faded = true;
            for (int i = 0; i < parts.size(); i++) shape(parts.get(i), form(pieces.get(i), 0, 0.01f), ticks);
        }

        /** 一模一樣的再來一個，從小長出來。 */
        Puppet again(Location at, Random rng) {
            Puppet p = new Puppet(at, scale, view, true, lean, light, rng);
            p.fresh = true;
            return p;
        }

        Model model() { return Model.this; }

        double span() { return span * scale; }

        double tall() { return tall * scale; }

        Location middle() { return at.clone().add(0, middle * scale, 0); }

        private void shape(Display d, Transformation t, int ticks) {
            d.setInterpolationDuration(ticks);
            d.setInterpolationDelay(0);
            d.setTransformation(t);
        }

        /** 貼在樹幹上的，實體在木頭裡，那格沒有光：改用旁邊最亮那格的。平常不用管，就是 null。 */
        private static Display.Brightness beside(org.bukkit.block.Block b) {
            if (!b.getType().isOccluding()) return null;
            int block = 0, sky = 0;
            for (org.bukkit.block.BlockFace f : List.of(org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.WEST)) {
                org.bukkit.block.Block n = b.getRelative(f);
                block = Math.max(block, n.getLightFromBlocks());
                sky = Math.max(sky, n.getLightFromSky());
            }
            return new Display.Brightness(block, sky);
        }

        private Location lifted(Location l) { return up == 0 ? l : l.clone().add(0, up, 0); }

        /** 走一步。遇到高低差就分三小步：上去先抬腳再往前，下來先往前再落地，才不會從方塊裡面穿過去。 */
        void stride(Location to, int ticks) {
            Location from = at;
            double high = to.getY() - from.getY();
            if (Math.abs(high) < 0.3 || Math.abs(high) > 1.6 || ticks < 9 || from.getWorld() != to.getWorld()) {
                move(to, ticks);
                return;
            }
            List<Location> l = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                Location a = from.clone().add((to.getX() - from.getX()) * i / 3, high > 0 || i == 3 ? high : 0, (to.getZ() - from.getZ()) * i / 3);
                a.setYaw(to.getYaw());
                l.add(a);
            }
            steps(l, ticks);
        }

        /** 照順序走這幾小步，一共走這麼久。 */
        void steps(List<Location> l, int ticks) {
            int each = ticks / l.size();
            at = l.get(l.size() - 1).clone();
            glide = each;
            for (Display d : parts) d.setTeleportDuration(each);
            // 滑行時間要先送到，所以第一小步也晚一刻
            for (int i = 0; i < l.size(); i++) later(1 + each * i, at, l.get(i));
        }

        /** 過幾刻搬過去，中間又有別的動作就算了。 */
        private void later(int ticks, Location then, Location a) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(Model.class), () -> {
                if (at == then) for (Display d : parts) if (d.isValid()) d.teleport(lifted(a));
            }, ticks);
        }

        /** 飛過來停在樹幹上的，到了才會進到木頭裡。 */
        private void shade() {
            Display.Brightness now = light > 0 ? null : beside(lifted(at).getBlock());
            if (java.util.Objects.equals(now, beside)) return;
            beside = now;
            for (int i = 0; i < parts.size(); i++) if (!pieces.get(i).glow) parts.get(i).setBrightness(now);
        }

        void move(Location to, int ticks) {
            at = to.clone();
            shade();
            int t = Math.max(0, Math.min(59, ticks));
            if (t == glide) {
                for (Display d : parts) d.teleport(lifted(to));
                return;
            }
            // 遊戲先送位置、後送滑行時間，同一刻一起改的話這一步會照舊的時間走：該滑的用跳的，該跳的用滑的
            glide = t;
            Location then = at;
            for (Display d : parts) d.setTeleportDuration(t);
            org.bukkit.Bukkit.getScheduler().runTaskLater(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(Model.class), () -> {
                if (at == then) for (Display d : parts) if (d.isValid()) d.teleport(lifted(then));
            }, 1);
        }

        boolean alive() { return !parts.isEmpty() && parts.get(0).isValid(); }

        void remove() {
            for (Display d : parts) d.remove();
            parts.clear();
        }
    }
}
