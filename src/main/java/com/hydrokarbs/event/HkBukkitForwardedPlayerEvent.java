package com.hydrokarbs.event;

import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * 由 Bukkit PlayerEvent 转发而来的 HkEvent 基类
 * managedPlayer 为转发时该玩家在名册中的托管实例
 */
public abstract class HkBukkitForwardedPlayerEvent<T extends Event> extends HkPlayerEvent {

    @Getter
    private final T rawEvent;

    public HkBukkitForwardedPlayerEvent(@NotNull T rawEvent, @NotNull Player rawPlayer, @NotNull HkManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.rawEvent = Objects.requireNonNull(rawEvent, "rawEvent");
    }

}
