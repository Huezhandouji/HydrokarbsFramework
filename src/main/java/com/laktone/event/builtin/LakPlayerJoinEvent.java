package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedPlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * 玩家加入服务器，对应 Bukkit 的 PlayerJoinEvent。
 */
public class LakPlayerJoinEvent extends LakBukkitForwardedPlayerEvent<PlayerJoinEvent> {

    public LakPlayerJoinEvent(PlayerJoinEvent rawEvent, ManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
