package com.laktone.game.module;

import com.laktone.game.MiniGame;

public interface GameModule {

    void install();

    void enable(MiniGame game);

    void disable(MiniGame game);

    void uninstall();

    boolean isEnabled();

}
