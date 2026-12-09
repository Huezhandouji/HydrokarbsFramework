package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkCancellablePlayerEvent;
import com.hydrokarbs.game.module.standard.HkPlayerManagerModule;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家尝试加入游戏事件（可取消）。
 * <p>由玩家管理器在 joinPlayer 流程开头发布：默认放行，取消即拒绝加入，此时不发布任何后续事件。
 * 通过后管理器创建托管实例并依次发布 Pre / Post 事件。
 * <p>发布本事件时托管实例尚未创建，managedPlayer 为 null。
 */
public class HkPlayerAttemptJoinGameEvent extends HkCancellablePlayerEvent {

    // 发布该事件的管理器，多管理器并存时供监听器区分来源
    @Getter
    private final HkPlayerManagerModule source;

    public HkPlayerAttemptJoinGameEvent(@NotNull HkPlayerManagerModule source, @NotNull Player rawPlayer) {
        super(rawPlayer, null);
        this.source = source;
    }
}
