package com.hydrokarbs.game;

import com.hydrokarbs.module.IGameModuleHolder;
import org.jetbrains.annotations.NotNull;

public interface IMiniGame {

    IGameModuleHolder getModuleManager();

    // stage 相关
    void jumpToStageIndex(int stageIndex);
    void setNextStageIndex(int stageIndex);


    void init();

    void start();

    void tick();

    void end();

    @NotNull
    State getState();

    boolean isInitialized();

    enum State {
        PENDING,
        RUNNING,
        TERMINATED
    }

}
