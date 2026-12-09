package com.hydrokarbs.game.module;

import com.hydrokarbs.game.MiniGame;

public interface GameModule {

    void install();

    void enable(MiniGame game);

    void disable(MiniGame game);

    void uninstall();

    boolean isEnabled();

}
