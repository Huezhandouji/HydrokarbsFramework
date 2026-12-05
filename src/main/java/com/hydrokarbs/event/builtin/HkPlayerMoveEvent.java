package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellableEvent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * 玩家移动，对应 Bukkit 的 PlayerMoveEvent。
 * <p>可取消：取消后本次移动不生效。
 */
public class HkPlayerMoveEvent extends HkBukkitForwardedCancellableEvent<PlayerMoveEvent> implements HkPlayerEvent {

    public HkPlayerMoveEvent(PlayerMoveEvent rawEvent) {
        super(rawEvent);
    }

    @Override
    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Location getFrom() {
        return getRawEvent().getFrom();
    }

    public Location getTo() {
        return getRawEvent().getTo();
    }

}
