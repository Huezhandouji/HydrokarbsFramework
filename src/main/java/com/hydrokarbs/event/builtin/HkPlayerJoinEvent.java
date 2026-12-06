package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedPlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * 玩家加入服务器，对应 Bukkit 的 PlayerJoinEvent。
 */
public class HkPlayerJoinEvent extends HkBukkitForwardedPlayerEvent<PlayerJoinEvent> {

    public HkPlayerJoinEvent(PlayerJoinEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
