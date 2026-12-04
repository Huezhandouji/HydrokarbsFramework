package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.CancellableHkEvent;
import lombok.Getter;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * 方块被玩家放置，对应 Bukkit 的 BlockPlaceEvent。可取消。
 */
public class HkBlockPlaceEvent extends CancellableHkEvent {

    @Getter
    private final Player rawPlayer;

    @Getter
    private final Block rawBlock;

    public HkBlockPlaceEvent(Player rawPlayer, Block rawBlock) {
        this.rawPlayer = rawPlayer;
        this.rawBlock = rawBlock;
    }

}
