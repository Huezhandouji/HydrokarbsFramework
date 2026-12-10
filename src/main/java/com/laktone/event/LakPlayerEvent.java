package com.laktone.event;

import com.laktone.player.ManagedPlayer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;


public abstract class LakPlayerEvent extends LakEvent {

    @Nullable @Getter
    private final Player rawPlayer;

    @Getter
    private final ManagedPlayer managedPlayer;

    public LakPlayerEvent(@Nullable Player rawPlayer, ManagedPlayer managedPlayer) {
        this.rawPlayer = rawPlayer;
        this.managedPlayer = managedPlayer;
    }

}
