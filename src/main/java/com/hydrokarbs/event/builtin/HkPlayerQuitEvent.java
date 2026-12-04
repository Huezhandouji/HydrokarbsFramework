package com.hydrokarbs.event.builtin;

import org.bukkit.entity.Player;

/**
 * 玩家退出服务器，对应 Bukkit 的 PlayerQuitEvent。
 */
public class HkPlayerQuitEvent extends HkPlayerEvent {

    public HkPlayerQuitEvent(Player rawPlayer) {
        super(rawPlayer);
    }

}
