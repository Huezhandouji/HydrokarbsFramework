package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.CancellableHkEvent;
import lombok.Getter;
import org.bukkit.entity.Player;

/**
 * 可取消的玩家事件。{@link HkPlayerEvent} 是接口，故直接继承
 * {@link CancellableHkEvent} 复用取消字段。
 */
public abstract class CancellableHkPlayerEvent extends CancellableHkEvent implements HkPlayerEvent {

    @Getter
    private final Player rawPlayer;

    public CancellableHkPlayerEvent(Player rawPlayer) {
        this.rawPlayer = rawPlayer;
    }

}
