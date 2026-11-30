package com.hydrokarbs.module;

import com.hydrokarbs.game.IMiniGame;
import com.hydrokarbs.lifecycle.IReusable;

public interface IGameModule {

    void install();

    void enable(IMiniGame game);

    void tick(IMiniGame game);

    void disable(IMiniGame game);

    void uninstall();

    boolean isEnabled();

}
