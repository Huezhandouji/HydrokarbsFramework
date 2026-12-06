package com.hydrokarbs.event;

import com.hydrokarbs.player.HkManagedPlayer;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

public abstract class HkCancellablePlayerEvent extends HkPlayerEvent implements Cancellable {

    @Getter @Setter
    private boolean cancelled;

    public HkCancellablePlayerEvent(@NonNull Player rawPlayer, HkManagedPlayer managedPlayer) {
        super(rawPlayer, managedPlayer);
        this.cancelled = false;
    }

    @Override
    public boolean isCancellable() {
        return true;
    }

}
