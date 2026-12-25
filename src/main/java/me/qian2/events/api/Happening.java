package me.qian2.events.api;

import org.bukkit.Location;

import java.util.List;

/**
 * 世界上發生過的一件事。One thing that happened in the world.
 *
 * @param id      設定檔裡的名字，例如 whale。 The key in the events folder, such as whale.
 * @param variant 哪一種變化，沒有就是空字串。 Which variant, or an empty string.
 * @param name    給人看的名字，用伺服器的語言。 Display name in the server language.
 * @param where   大概的位置。 Roughly where.
 * @param time    世界的總時間，getFullTime。 World full time when it began.
 * @param seenBy  當時在旁邊的玩家名字，可能沒有人。 Players nearby at the time, may be empty.
 */
public record Happening(String id, String variant, String name, Location where, long time, List<String> seenBy) {}
