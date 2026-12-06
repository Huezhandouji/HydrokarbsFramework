package com.hydrokarbs.event;

import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 由可取消的 Bukkit PlayerEvent 转发而来的 HkEvent 基类。
 * <p>取消状态记在 Hk 事件上，由 BukkitEventForwarderModule 在发布后写回 {@link #getRawEvent()}。
 */
public abstract class HkBukkitForwardedCancellablePlayerEvent<T extends Event> extends HkBukkitForwardedPlayerEvent<T> implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    public HkBukkitForwardedCancellablePlayerEvent(@NotNull T rawEvent, @NotNull Player rawPlayer, @NotNull HkManagedPlayer managedPlayer) {
        super(rawEvent, rawPlayer, managedPlayer);
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
