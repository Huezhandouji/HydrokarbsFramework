package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.IMiniGame;
import com.hydrokarbs.lifecycle.IReusable;

public interface IStageTask extends IReusable {

    default void onStart(IMiniGame game) {}

    default boolean onTick(IMiniGame game) {
        return true;
    }

    default void onEnd(IMiniGame game) {}

    @Override
    default void reset() {}

}
