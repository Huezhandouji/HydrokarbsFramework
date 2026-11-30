package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.IMiniGame;
import com.hydrokarbs.lifecycle.IReusable;

public interface IGameStageManager extends IReusable {

    boolean tick(IMiniGame game);

    void abort(IMiniGame game);

    void setStageIndex(int stageIndex);

    void jumpTo(int stageIndex, IMiniGame game);

}
