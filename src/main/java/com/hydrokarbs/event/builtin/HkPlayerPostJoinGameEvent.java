package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkEvent;
import com.hydrokarbs.module.standard.HkPlayerManagerModule;
import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家加入游戏事件（不可取消）。
 * <p>发布意味着玩家已正式加入管理器名册，托管实例可正常交互。
 */
public class HkPlayerPostJoinGameEvent extends HkEvent implements HkPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final HkPlayerManagerModule source;

    // 已入册的托管实例
    @Getter
    private final HkManagedPlayer hkPlayer;

    @Getter
    private final Player rawPlayer;

    public HkPlayerPostJoinGameEvent(@NotNull HkPlayerManagerModule source, @NotNull Player rawPlayer, @NotNull HkManagedPlayer hkPlayer) {
        this.rawPlayer = rawPlayer;
        this.source = source;
        this.hkPlayer = hkPlayer;
    }
}
