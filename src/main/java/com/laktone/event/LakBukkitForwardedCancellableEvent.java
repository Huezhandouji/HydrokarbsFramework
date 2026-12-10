package com.laktone.event;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 由可取消的 Bukkit 事件转发而来的 Lak 事件基类。
 * <p>取消状态记在 Lak 事件上，由 BukkitEventForwarderModule 在发布后写回 {@link #getRawEvent()}。
 * <p>与 {@link CancellableLakEvent} 平行的分支
 * 取消字段在此重复声明。
 */
public abstract class LakBukkitForwardedCancellableEvent<T extends Event> extends LakBukkitForwardedEvent<T> implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    public LakBukkitForwardedCancellableEvent(@NotNull T rawEvent) {
        super(rawEvent);
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
