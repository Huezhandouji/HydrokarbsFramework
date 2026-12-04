package com.hydrokarbs.event.builtin;

import org.bukkit.entity.Player;

/**
 * 玩家死亡，对应 Bukkit 的 PlayerDeathEvent。
 * <p>可取消：取消后本次死亡被阻止（Paper 的 EntityDeathEvent 支持取消）。
 */
public class HkPlayerDeathEvent extends CancellableHkPlayerEvent {

    public HkPlayerDeathEvent(Player rawPlayer) {
        super(rawPlayer);
    }

}
