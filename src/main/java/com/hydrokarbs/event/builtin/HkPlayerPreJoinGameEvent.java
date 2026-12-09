package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkPlayerEvent;
import com.hydrokarbs.game.module.standard.HkPlayerManagerModule;
import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家加入游戏前事件（不可取消）。
 * <p>发布意味着玩家已通过 Attempt 检测：托管实例已创建但尚未入册，
 * 监听器可经 {@link #getManagedPlayer()} 取到实例做加入前准备。
 */
public class HkPlayerPreJoinGameEvent extends HkPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final HkPlayerManagerModule source;

    public HkPlayerPreJoinGameEvent(@NotNull HkPlayerManagerModule source, @NotNull Player rawPlayer, @NotNull HkManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.source = source;
    }
}
