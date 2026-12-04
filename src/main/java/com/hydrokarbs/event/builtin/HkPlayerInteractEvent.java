package com.hydrokarbs.event.builtin;

import lombok.Getter;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;

/**
 * 玩家交互，对应 Bukkit 的 PlayerInteractEvent。
 * <p>可取消。item / clickedBlock 可能为 null：空手交互时 item 为 null，对空气交互时 clickedBlock 为 null。
 */
public class HkPlayerInteractEvent extends CancellableHkPlayerEvent {

    @Getter
    private final Action action;

    @Getter
    private final ItemStack item;

    @Getter
    private final Block clickedBlock;

    public HkPlayerInteractEvent(Player rawPlayer, Action action, ItemStack item, Block clickedBlock) {
        super(rawPlayer);
        this.action = action;
        this.item = item;
        this.clickedBlock = clickedBlock;
    }

}
