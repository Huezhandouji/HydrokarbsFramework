package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedCancellablePlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.block.Block;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 玩家交互，对应 Bukkit 的 PlayerInteractEvent。
 * <p>可取消。item / clickedBlock 可能为 null：空手交互时 item 为 null，对空气交互时 clickedBlock 为 null。
 */
public class LakPlayerInteractEvent extends LakBukkitForwardedCancellablePlayerEvent<PlayerInteractEvent> {

    public LakPlayerInteractEvent(PlayerInteractEvent rawEvent, ManagedPlayer managedPlayer) {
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
