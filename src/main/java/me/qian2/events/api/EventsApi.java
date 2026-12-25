package me.qian2.events.api;

import me.qian2.events.EventsPlugin;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/** 給其他插件用的入口。 For other plugins. */
public final class EventsApi {
    private EventsApi() {}

    /** 最近幾天發生過的事，新的在前面。 What happened in the last few days, newest first. */
    public static List<Happening> recent() { return JavaPlugin.getPlugin(EventsPlugin.class).recent(); }

    /**
     * 讓站在 from 的人挑一句最近的事來講，已經換成伺服器的語言。沒事可講就是 null。
     * A line about something recent for somebody standing at from, in the server language, or null.
     */
    public static String gossip(Location from) { return JavaPlugin.getPlugin(EventsPlugin.class).gossip(from); }
}
