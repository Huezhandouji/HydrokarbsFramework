package com.hydrokarbs.event;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 由可取消的 Bukkit 事件转发而来的 Hk 事件基类。
 * <p>取消状态记在 Hk 事件上，由 BukkitEventTransferModule 在发布后写回 {@link #getRawEvent()}。
 * <p>与 {@link CancellableHkEvent} 平行的分支：单继承下无法同时继承它与 {@link HkBukkitForwardedEvent}，
 * 取消字段在此重复声明。
 */
public abstract class HkBukkitForwardedCancellableEvent<T extends Event> extends HkBukkitForwardedEvent<T> implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    public HkBukkitForwardedCancellableEvent(@NotNull T rawEvent) {
        super(rawEvent);
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
