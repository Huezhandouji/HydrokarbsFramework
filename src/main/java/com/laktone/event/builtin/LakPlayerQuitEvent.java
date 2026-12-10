package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedPlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * 玩家退出服务器，对应 Bukkit 的 PlayerQuitEvent。
 */
public class LakPlayerQuitEvent extends LakBukkitForwardedPlayerEvent<PlayerQuitEvent> {

    public LakPlayerQuitEvent(PlayerQuitEvent rawEvent, ManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
