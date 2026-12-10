package com.laktone.event;

import com.laktone.player.ManagedPlayer;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 由可取消的 Bukkit PlayerEvent 转发而来的 LakEvent 基类。
 * <p>取消状态记在 Lak 事件上，由 BukkitEventForwarderModule 在发布后写回 {@link #getRawEvent()}。
 */
public abstract class LakBukkitForwardedCancellablePlayerEvent<T extends Event> extends LakBukkitForwardedPlayerEvent<T> implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    public LakBukkitForwardedCancellablePlayerEvent(@NotNull T rawEvent, @NotNull Player rawPlayer, @NotNull ManagedPlayer managedPlayer) {
        super(rawEvent, rawPlayer, managedPlayer);
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
