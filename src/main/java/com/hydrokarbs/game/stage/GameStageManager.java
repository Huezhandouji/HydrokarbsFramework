package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.artifact.Reusable;

public interface GameStageManager extends Reusable {

    void setStageIndex(int stageIndex);

    void jumpTo(int stageIndex, MiniGame game);

}
