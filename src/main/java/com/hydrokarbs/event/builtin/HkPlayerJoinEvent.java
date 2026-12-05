package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * 玩家加入服务器，对应 Bukkit 的 PlayerJoinEvent。
 */
public class HkPlayerJoinEvent extends HkBukkitForwardedEvent<PlayerJoinEvent> implements HkPlayerEvent {

    public HkPlayerJoinEvent(PlayerJoinEvent rawEvent) {
        super(rawEvent);
    }

    @Override
    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

}
