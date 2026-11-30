package com.hydrokarbs.game.runtime;

import com.hydrokarbs.game.IMiniGame;

public interface IMiniGameRuntime {

    /**
     * 初始化游戏(执行init)，然后将game实例自己保存。不执行游戏的start()
     * <p>如果传入的游戏实例已经初始化则不再执行其初始化
     * <p>不能在有游戏时调用。否则抛出IllegalStateException
     * @param game
     */
    void loadGame(IMiniGame game);

    /**
     * 启动游戏。执行游戏的start()
     */
    void launchGame();

    /**
     * 结束游戏，执行游戏的end()
     */
    void stopGame();

    boolean containsGame();

    IMiniGame getGame();

    /**
     * 获取当前包含的 IMiniGame 的运行状态
     * @return 当前包含的IMiniGame的IMiniGame.State
     *         <p>null 如果不包含IMiniGame
     */
    IMiniGame.State getState();

}
