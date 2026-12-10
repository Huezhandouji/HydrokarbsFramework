package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedCancellableEvent;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * 方块被玩家放置，对应 Bukkit 的 BlockPlaceEvent。可取消。
 */
public class LakBlockPlaceEvent extends LakBukkitForwardedCancellableEvent<BlockPlaceEvent> {

    public LakBlockPlaceEvent(BlockPlaceEvent rawEvent) {
        super(rawEvent);
    }

    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Block getRawBlock() {
        return getRawEvent().getBlockPlaced();
    }

}
