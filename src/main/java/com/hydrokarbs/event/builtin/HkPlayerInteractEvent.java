package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellableEvent;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 玩家交互，对应 Bukkit 的 PlayerInteractEvent。
 * <p>可取消。item / clickedBlock 可能为 null：空手交互时 item 为 null，对空气交互时 clickedBlock 为 null。
 */
public class HkPlayerInteractEvent extends HkBukkitForwardedCancellableEvent<PlayerInteractEvent> implements HkPlayerEvent {

    public HkPlayerInteractEvent(PlayerInteractEvent rawEvent) {
        super(rawEvent);
    }

    @Override
    public Player getRawPlayer() {
        return getRawEvent().getPlayer();
    }

    public Action getAction() {
        return getRawEvent().getAction();
    }

    public ItemStack getItem() {
        return getRawEvent().getItem();
    }

    public Block getClickedBlock() {
        return getRawEvent().getClickedBlock();
    }

}
