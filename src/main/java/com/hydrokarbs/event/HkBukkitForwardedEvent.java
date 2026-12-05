package com.hydrokarbs.event;

import lombok.Getter;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * 由 Bukkit 事件转发而来的 Hk 事件基类：持有触发它的原始 Bukkit 事件，经 {@link #getRawEvent()} 获取。
 * <p>子类声明原始事件的类型，如 {@code extends HkBukkitForwardedEvent<PlayerJoinEvent>}；
 * 原始事件上的数据不逐个拷贝，需要时从原始事件读取。
 */
public abstract class HkBukkitForwardedEvent<T extends Event> extends HkEvent {

    // 触发本事件的原始 Bukkit 事件
    @Getter
    private final T rawEvent;

    public HkBukkitForwardedEvent(@NotNull T rawEvent) {
        this.rawEvent = Objects.requireNonNull(rawEvent, "rawEvent");
    }

}
