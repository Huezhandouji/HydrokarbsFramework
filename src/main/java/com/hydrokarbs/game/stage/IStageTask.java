package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.AbstractGame;
import com.hydrokarbs.lifecycle.IReusable;

public interface IStageTask extends IReusable {

    default void onStart(AbstractGame game) {}

    default boolean onTick(AbstractGame game) {
        return true;
    }

    default void onEnd(AbstractGame game) {}

    @Override
    default void reset() {}

}
