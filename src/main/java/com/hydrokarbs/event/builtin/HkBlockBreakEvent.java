package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellableEvent;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;

/**
 * 方块被玩家破坏，对应 Bukkit 的 BlockBreakEvent。可取消。
 */
public class HkBlockBreakEvent extends HkBukkitForwardedCancellableEvent<BlockBreakEvent> {

    public HkBlockBreakEvent(BlockBreakEvent rawEvent) {
        super(rawEvent);
    }

    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Block getRawBlock() {
        return getRawEvent().getBlock();
    }

}
