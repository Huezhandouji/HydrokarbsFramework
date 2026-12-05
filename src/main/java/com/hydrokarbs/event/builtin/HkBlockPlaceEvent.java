package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellableEvent;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * 方块被玩家放置，对应 Bukkit 的 BlockPlaceEvent。可取消。
 */
public class HkBlockPlaceEvent extends HkBukkitForwardedCancellableEvent<BlockPlaceEvent> {

    public HkBlockPlaceEvent(BlockPlaceEvent rawEvent) {
        super(rawEvent);
    }

    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Block getRawBlock() {
        return getRawEvent().getBlockPlaced();
    }

}
