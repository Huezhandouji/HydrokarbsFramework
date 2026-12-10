package com.laktone.game.stage;

import com.laktone.game.MiniGame;
import com.laktone.artifact.Reusable;

public interface StageTask extends Reusable {

    default void start(MiniGame game) {}

    default boolean tick(MiniGame game) {
        return true;
    }

    default void end(MiniGame game) {}

    @Override
    default void reset() {}
}
