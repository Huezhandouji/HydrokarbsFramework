package com.hydrokarbs.event.builtin;

import org.bukkit.entity.Player;

/**
 * 玩家重生，对应 Bukkit 的 PlayerRespawnEvent。
 */
public class HkPlayerRespawnEvent extends HkPlayerEvent {

    public HkPlayerRespawnEvent(Player rawPlayer) {
        super(rawPlayer);
    }

}
