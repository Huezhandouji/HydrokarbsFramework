package com.laktone.event;

import lombok.Getter;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * 由 Bukkit 事件转发而来的 Lak 事件基类。持有触发它的原始 Bukkit 事件，经 {@link #getRawEvent()} 获取。
 * <p>子类需要声明原始事件的类型
 */
public abstract class LakBukkitForwardedEvent<T extends Event> extends LakEvent {

    // 触发本事件的原始 Bukkit 事件
    @Getter
    private final T rawEvent;

    public LakBukkitForwardedEvent(@NotNull T rawEvent) {
        this.rawEvent = Objects.requireNonNull(rawEvent, "rawEvent");
    }

}
