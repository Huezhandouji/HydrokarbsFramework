package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkEvent;
import com.hydrokarbs.module.standard.HkPlayerManagerModule;
import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家退出游戏事件（不可取消）。
 * <p>由玩家管理器在 leavePlayer 流程中发布，触发时玩家仍在名册；
 * 事件返回后管理器将其移出并终结实例。
 * <p>玩家离线时 rawPlayer 为 null，以 {@link #getHkPlayer()} 为准。
 */
public class HkPlayerLeaveGameEvent extends HkEvent implements HkPlayerEvent {

    // 发布该事件的管理器
    @Getter
    private final HkPlayerManagerModule source;

    // 正在退出的托管实例（触发时仍在名册）
    @Getter
    private final HkManagedPlayer hkPlayer;

    // 玩家离线时为 null
    @Getter
    @Nullable
    private final Player rawPlayer;

    public HkPlayerLeaveGameEvent(@NotNull HkPlayerManagerModule source, @Nullable Player rawPlayer, @NotNull HkManagedPlayer hkPlayer) {
        this.rawPlayer = rawPlayer;
        this.source = source;
        this.hkPlayer = hkPlayer;
    }
}
