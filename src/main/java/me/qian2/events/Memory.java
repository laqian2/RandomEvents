package me.qian2.events;

import me.qian2.events.api.Happening;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 記得最近發生過什麼、之後還要發生什麼、誰關掉了聲音。有變動才存檔。 */
final class Memory {
    /** 之後要接著發生的事。 */
    record Later(String what, String world, long day) {}

    final List<Happening> past = new ArrayList<>();
    final List<Later> later = new ArrayList<>();
    final Set<UUID> muted = new HashSet<>();
    private final EventsPlugin plugin;
    private final File file;
    private boolean changed;

    Memory(EventsPlugin plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "data.yml");
        if (!file.exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file);
        } catch (Exception e) {
            plugin.getLogger().warning("data.yml 壞了，重新開始記｜data.yml is broken, starting over");
            return;
        }
        for (String s : y.getStringList("muted")) try { muted.add(UUID.fromString(s)); } catch (IllegalArgumentException e) { /* 略過 */ }
        for (String s : y.getStringList("later")) {
            String[] p = s.split(" ");
            if (p.length == 3) try { later.add(new Later(p[0], p[1], Long.parseLong(p[2]))); } catch (NumberFormatException e) { /* 略過 */ }
        }
        ConfigurationSection c = y.getConfigurationSection("past");
        if (c != null) for (String k : c.getKeys(false)) {
            World w = Bukkit.getWorld(c.getString(k + ".world", ""));
            if (w != null) past.add(new Happening(c.getString(k + ".id", ""), c.getString(k + ".variant", ""), c.getString(k + ".name", ""), new Location(w, c.getDouble(k + ".x"), 64, c.getDouble(k + ".z")), c.getLong(k + ".time"), List.copyOf(c.getStringList(k + ".seen"))));
        }
    }

    void add(Happening h) {
        past.add(0, h);
        while (past.size() > 24) past.remove(past.size() - 1);
        changed = true;
    }

    void add(Later l) {
        if (later.size() < 20) later.add(l);
        changed = true;
    }

    void remove(Later l) {
        later.remove(l);
        changed = true;
    }

    /** 回傳現在是不是關著。 */
    boolean mute(UUID id) {
        changed = true;
        if (muted.remove(id)) return false;
        muted.add(id);
        return true;
    }

    void forget() {
        int days = Math.max(1, plugin.advanced().getInt("talk.remember-days", 3));
        if (past.removeIf(h -> h.where().getWorld() == null || h.where().getWorld().getFullTime() - h.time() > days * 24000L || h.time() > h.where().getWorld().getFullTime() + 100)) changed = true;
    }

    void save(boolean now) {
        if (!changed) return;
        changed = false;
        YamlConfiguration y = new YamlConfiguration();
        y.set("muted", muted.stream().map(UUID::toString).toList());
        y.set("later", later.stream().map(l -> l.what + " " + l.world + " " + l.day).toList());
        for (int i = 0; i < past.size(); i++) {
            Happening h = past.get(i);
            if (h.where().getWorld() == null) continue;
            String k = "past." + i + ".";
            y.set(k + "id", h.id());
            y.set(k + "variant", h.variant());
            y.set(k + "name", h.name());
            y.set(k + "world", h.where().getWorld().getName());
            y.set(k + "x", h.where().getBlockX());
            y.set(k + "z", h.where().getBlockZ());
            y.set(k + "time", h.time());
            y.set(k + "seen", h.seenBy());
        }
        String text = y.saveToString();
        Runnable write = () -> {
            synchronized (this) {
                try {
                    File t = new File(file.getPath() + ".tmp");
                    Files.writeString(t.toPath(), text);
                    Files.move(t.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    plugin.getLogger().warning("data.yml 存不了｜cannot save: " + e.getMessage());
                }
            }
        };
        if (now) write.run();
        else Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
    }
}
