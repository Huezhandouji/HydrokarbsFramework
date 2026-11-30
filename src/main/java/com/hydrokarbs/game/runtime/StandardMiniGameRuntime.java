package com.hydrokarbs.game.runtime;

import com.hydrokarbs.game.IMiniGame;

public class StandardMiniGameRuntime implements IMiniGameRuntime{
    @Override
    public void loadGame(IMiniGame game) {

    }

    @Override
    public void launchGame() {

    }

    @Override
    public void stopGame() {

    }

    @Override
    public boolean containsGame() {
        return false;
    }

    @Override
    public IMiniGame getGame() {
        return null;
    }

    @Override
    public IMiniGame.State getState() {
        return null;
    }
}
