package com.laktone.event.builtin;

import com.laktone.event.LakBukkitForwardedCancellablePlayerEvent;
import com.laktone.player.ManagedPlayer;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * 玩家死亡，对应 Bukkit 的 PlayerDeathEvent。
 * <p>可取消：取消后本次死亡被阻止（Paper 的 EntityDeathEvent 支持取消）。
 */
public class LakPlayerDeathEvent extends LakBukkitForwardedCancellablePlayerEvent<PlayerDeathEvent> {

    public LakPlayerDeathEvent(PlayerDeathEvent rawEvent, ManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getEntity(), managedPlayer);
    }

}
