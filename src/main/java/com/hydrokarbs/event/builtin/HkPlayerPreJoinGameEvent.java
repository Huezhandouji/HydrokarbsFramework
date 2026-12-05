package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkEvent;
import com.hydrokarbs.module.standard.HkPlayerManagerModule;
import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家加入游戏前事件（不可取消）。
 * <p>发布意味着玩家已通过 Attempt 检测：托管实例已创建但尚未入册，
 * 监听器可经 {@link #getHkPlayer()} 取到实例做加入前准备。
 */
public class HkPlayerPreJoinGameEvent extends HkEvent implements HkPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final HkPlayerManagerModule source;

    // 已创建、尚未入册的托管实例
    @Getter
    private final HkManagedPlayer hkPlayer;

    @Getter
    private final Player rawPlayer;

    public HkPlayerPreJoinGameEvent(@NotNull HkPlayerManagerModule source, @NotNull Player rawPlayer, @NotNull HkManagedPlayer hkPlayer) {
        this.rawPlayer = rawPlayer;
        this.source = source;
        this.hkPlayer = hkPlayer;
    }
}
