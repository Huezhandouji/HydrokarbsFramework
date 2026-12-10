package com.laktone.event.builtin;

import com.laktone.event.LakPlayerEvent;
import com.laktone.game.module.standard.PlayerManagerModule;
import com.laktone.player.ManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家加入游戏前事件（不可取消）。
 * <p>发布意味着玩家已通过 Attempt 检测：托管实例已创建但尚未入册，
 * 监听器可经 {@link #getManagedPlayer()} 取到实例做加入前准备。
 */
public class LakPlayerPreJoinGameEvent extends LakPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final PlayerManagerModule source;

    public LakPlayerPreJoinGameEvent(@NotNull PlayerManagerModule source, @NotNull Player rawPlayer, @NotNull ManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.source = source;
    }
}
