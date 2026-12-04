package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.Cancellable;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

/**
 * 可取消的玩家事件。与 {@link com.hydrokarbs.event.CancellableHkEvent} 平行的分支：
 * 单继承下无法同时继承 HkPlayerEvent 与它，取消字段在此重复声明。
 */
public abstract class CancellableHkPlayerEvent extends HkPlayerEvent implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    public CancellableHkPlayerEvent(Player rawPlayer) {
        super(rawPlayer);
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
