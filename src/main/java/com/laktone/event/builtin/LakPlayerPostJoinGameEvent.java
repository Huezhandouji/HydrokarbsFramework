package com.laktone.event.builtin;

import com.laktone.event.LakPlayerEvent;
import com.laktone.game.module.standard.PlayerManagerModule;
import com.laktone.player.ManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家加入游戏事件（不可取消）。
 * <p>发布意味着玩家已正式加入管理器名册，托管实例可正常交互。
 */
public class LakPlayerPostJoinGameEvent extends LakPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final PlayerManagerModule source;

    public LakPlayerPostJoinGameEvent(@NotNull PlayerManagerModule source, @NotNull Player rawPlayer, @NotNull ManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.source = source;
    }
}
