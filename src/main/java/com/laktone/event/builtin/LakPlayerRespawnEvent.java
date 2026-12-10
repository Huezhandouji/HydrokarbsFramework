package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedPlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * 玩家重生，对应 Bukkit 的 PlayerRespawnEvent。
 */
public class LakPlayerRespawnEvent extends LakBukkitForwardedPlayerEvent<PlayerRespawnEvent> {

    public LakPlayerRespawnEvent(PlayerRespawnEvent rawEvent, ManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
