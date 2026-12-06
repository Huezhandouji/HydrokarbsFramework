package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkBukkitForwardedCancellablePlayerEvent;
import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * 玩家死亡，对应 Bukkit 的 PlayerDeathEvent。
 * <p>可取消：取消后本次死亡被阻止（Paper 的 EntityDeathEvent 支持取消）。
 */
public class HkPlayerDeathEvent extends HkBukkitForwardedCancellablePlayerEvent<PlayerDeathEvent> {

    public HkPlayerDeathEvent(PlayerDeathEvent rawEvent, HkManagedPlayer managedPlayer) {
        super(rawEvent, rawEvent.getEntity(), managedPlayer);
    }

}
