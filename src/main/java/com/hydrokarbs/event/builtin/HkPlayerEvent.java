package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkEvent;
import lombok.Getter;
import org.bukkit.entity.Player;

public abstract class HkPlayerEvent extends HkEvent {

    @Getter
    private final Player rawPlayer;


    public HkPlayerEvent(Player rawPlayer) {
        this.rawPlayer = rawPlayer;
    }
}
