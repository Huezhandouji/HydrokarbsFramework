package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedCancellableEvent;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

/**
 * 方块被玩家破坏，对应 Bukkit 的 BlockBreakEvent。可取消。
 */
public class LakBlockBreakEvent extends LakBukkitForwardedCancellableEvent<BlockBreakEvent> {

    public LakBlockBreakEvent(BlockBreakEvent rawEvent) {
        super(rawEvent);
    }

    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Block getRawBlock() {
        return getRawEvent().getBlock();
    }

}
