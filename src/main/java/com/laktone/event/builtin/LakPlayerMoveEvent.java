package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedCancellablePlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * 玩家移动，对应 Bukkit 的 PlayerMoveEvent。
 * <p>可取消。取消后本次移动不生效。
 */
public class LakPlayerMoveEvent extends LakBukkitForwardedCancellablePlayerEvent<PlayerMoveEvent> {

    public LakPlayerMoveEvent(PlayerMoveEvent rawEvent, ManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

    public Location getFrom() {
        return getRawEvent().getFrom();
    }

    public Location getTo() {
        return getRawEvent().getTo();
    }

}
