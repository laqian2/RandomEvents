package me.qian2.events.api;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** 有事要發生之前。取消就不會發生。Called before something happens. Cancel it to stop it. */
public final class HappeningEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Happening happening;
    private boolean cancelled;

    public HappeningEvent(Happening happening) { this.happening = happening; }

    public Happening getHappening() { return happening; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
