package com.hydrokarbs.event.builtin;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * 玩家移动，对应 Bukkit 的 PlayerMoveEvent。
 * <p>可取消：取消后本次移动不生效。
 */
public class HkPlayerMoveEvent extends CancellableHkPlayerEvent {

    @Getter
    private final Location from;

    @Getter
    private final Location to;

    public HkPlayerMoveEvent(Player rawPlayer, Location from, Location to) {
        super(rawPlayer);
        this.from = from;
        this.to = to;
    }

}
