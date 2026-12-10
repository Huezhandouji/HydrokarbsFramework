package com.laktone.event;

import com.laktone.player.ManagedPlayer;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public abstract class LakCancellablePlayerEvent extends LakPlayerEvent implements Cancellable {

    @Getter @Setter
    private boolean cancelled;

    public LakCancellablePlayerEvent(@NonNull Player rawPlayer, ManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.cancelled = false;
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
