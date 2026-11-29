package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.AbstractGame;
import com.hydrokarbs.lifecycle.IReusable;

/**
 * 阶段驱动器
 * <p>一个 阶段 定义为一个包含start，tick，end生命周期的对象。
 *    在hydrokarbs中，它可以是一个StageTask，或者是一个LargeGameStage
 *    这样可以构建成一棵树，如果需要。
 */
public interface IStageRunner extends IReusable {

    /**
     * <p>驱动一次所包含的 阶段。如果 阶段 已经结束，不会驱动。
     * @return <p>false，如果这个 阶段 没有结束
     *         <p>true，如果这个 阶段 已经结束
     **/
    boolean tick(AbstractGame game);

    /**
     * <p>终止包含的 阶段，如果 阶段 已经开始。
     * <p>如果 阶段 已经开始但未结束将会调用它的onEnd，如果已经结束或没有开始则life不进行任何操作。
     **/
    void abort(AbstractGame game);

    /**
     * 将状态重置。下一次tick将视为包含的 阶段 刚开
     */
    @Override
    void reset();

    /**
     * @return 所包含的 阶段 是否已经结束
     */
    boolean isDone();

}
