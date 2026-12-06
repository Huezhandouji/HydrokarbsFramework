package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellablePlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * 玩家移动，对应 Bukkit 的 PlayerMoveEvent。
 * <p>可取消：取消后本次移动不生效。
 */
public class HkPlayerMoveEvent extends HkBukkitForwardedCancellablePlayerEvent<PlayerMoveEvent> {

    public HkPlayerMoveEvent(PlayerMoveEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
    }

    public Location getFrom() {
        return getRawEvent().getFrom();
    }

    public Location getTo() {
        return getRawEvent().getTo();
    }

}
