package com.hydrokarbs.event.builtin;

import org.bukkit.entity.Player;

/**
 * 玩家加入服务器，对应 Bukkit 的 PlayerJoinEvent。
 */
public class HkPlayerJoinEvent extends HkPlayerEvent {

    public HkPlayerJoinEvent(Player rawPlayer) {
        super(rawPlayer);
    }

}
