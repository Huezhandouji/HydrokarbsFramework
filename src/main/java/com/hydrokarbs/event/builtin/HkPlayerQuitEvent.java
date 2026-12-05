package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * 玩家退出服务器，对应 Bukkit 的 PlayerQuitEvent。
 */
public class HkPlayerQuitEvent extends HkBukkitForwardedEvent<PlayerQuitEvent> implements HkPlayerEvent {

    public HkPlayerQuitEvent(PlayerQuitEvent rawEvent) {
        super(rawEvent);
    }

    @Override
    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

}
