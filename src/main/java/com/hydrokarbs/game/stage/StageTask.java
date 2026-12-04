package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.artifact.Reusable;

public interface StageTask extends Reusable {

    default void onStart(MiniGame game) {}

    default boolean onTick(MiniGame game) {
        return true;
    }

    default void onEnd(MiniGame game) {}

    @Override
    default void reset() {}

}
