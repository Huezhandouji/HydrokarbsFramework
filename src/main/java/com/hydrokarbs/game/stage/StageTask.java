package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.artifact.Reusable;

public interface StageTask extends Reusable {

    default void start(MiniGame game) {}

    default boolean tick(MiniGame game) {
        return true;
    }

    default void end(MiniGame game) {}

    @Override
    default void reset() {}
}
