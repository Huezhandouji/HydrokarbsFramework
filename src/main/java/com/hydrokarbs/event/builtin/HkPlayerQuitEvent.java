package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedPlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * 玩家退出服务器，对应 Bukkit 的 PlayerQuitEvent。
 */
public class HkPlayerQuitEvent extends HkBukkitForwardedPlayerEvent<PlayerQuitEvent> {

    public HkPlayerQuitEvent(PlayerQuitEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

}
