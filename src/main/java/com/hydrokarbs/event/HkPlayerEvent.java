package com.hydrokarbs.event;

import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;


public abstract class HkPlayerEvent extends HkEvent {

    @Nullable @Getter
    private final Player rawPlayer;

    @Getter
    private final HkManagedPlayer managedPlayer;

    public HkPlayerEvent(@Nullable Player rawPlayer, HkManagedPlayer managedPlayer) {
        this.rawPlayer = rawPlayer;
        this.managedPlayer = managedPlayer;
    }

}
