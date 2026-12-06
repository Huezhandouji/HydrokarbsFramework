package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellablePlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.block.Block;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 玩家交互，对应 Bukkit 的 PlayerInteractEvent。
 * <p>可取消。item / clickedBlock 可能为 null：空手交互时 item 为 null，对空气交互时 clickedBlock 为 null。
 */
public class HkPlayerInteractEvent extends HkBukkitForwardedCancellablePlayerEvent<PlayerInteractEvent> {

    public HkPlayerInteractEvent(PlayerInteractEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getPlayer(), managedPlayer);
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
