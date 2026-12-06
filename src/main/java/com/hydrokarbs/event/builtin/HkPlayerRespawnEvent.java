package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedPlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * 玩家重生，对应 Bukkit 的 PlayerRespawnEvent。
 */
public class HkPlayerRespawnEvent extends HkBukkitForwardedPlayerEvent<PlayerRespawnEvent> {

    public HkPlayerRespawnEvent(PlayerRespawnEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
