package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * 玩家重生，对应 Bukkit 的 PlayerRespawnEvent。
 */
public class HkPlayerRespawnEvent extends HkBukkitForwardedEvent<PlayerRespawnEvent> implements HkPlayerEvent {

    public HkPlayerRespawnEvent(PlayerRespawnEvent rawEvent) {
        super(rawEvent);
    }

    @Override
    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

}
