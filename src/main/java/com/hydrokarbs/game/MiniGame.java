package com.hydrokarbs.game;

import com.hydrokarbs.game.stage.GameStageManager;
import com.hydrokarbs.game.module.GameModuleHolder;

/**
 * 小游戏抽象壳。
 * <p>对外只暴露模块管理器、阶段管理器与 launch / terminate 等公共入口；核心生命周期
 * （init/start/tick/end）由实现类私有持有，阶段与模块等下属构件无法触达。
 */
@SuppressWarnings("unused")
public interface MiniGame {

    /**
     * 模块管理器。仅 {@link State#RUNNING} 时非 null，PENDING / TERMINATED 时为 null。
     * <p>返回的是游戏持有的管理器实例本身。
     */
    GameModuleHolder getModuleManager();

    /**
     * 阶段管理器。仅 {@link State#RUNNING} 时非 null，PENDING / TERMINATED 时为 null。
     * <p>返回的是游戏持有的管理器实例本身。
     */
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
