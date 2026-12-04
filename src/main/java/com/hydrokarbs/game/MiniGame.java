package com.hydrokarbs.game;

import com.hydrokarbs.game.stage.GameStageManager;
import com.hydrokarbs.module.GameModule;
import com.hydrokarbs.module.GameModuleHolder;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 小游戏抽象壳。
 * <p>对外只暴露模块操作壳与 launch / terminate 等公共入口；核心生命周期
 * （init/start/tick/end）由实现类私有持有，阶段与模块等下属构件无法触达。
 */
public interface MiniGame {

    GameModuleHolder getModuleManager();

    GameStageManager getStageManager();

    void launch();

    void terminate();

    State getState();

    public enum State {
        PENDING,
        RUNNING,
        TERMINATED
    }

}
