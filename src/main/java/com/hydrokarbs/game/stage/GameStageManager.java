package com.hydrokarbs.game.stage;

import com.hydrokarbs.artifact.Reusable;

/**
 * 阶段管理器：驱动所属游戏的阶段表，受理流程控制请求。
 * <p>管理器在构造时绑定游戏，runner 回调收到的游戏实例由它内部传入，调用方不需要提供。
 */
public interface GameStageManager extends Reusable {

    /**
     * <p>设置下次stage流转开始的索引。下一次进入的stage根据 {@code stageIndex} 。
     * 有这个索引的stage就进入它，没有就进入其后最近的stage，之后也没有则游戏流程结束。
     * <p>该方法调用不会打断当前stage，等它自然结束才生效。还没有进入任何stage时，第一次 {@code tick} 生效。
     * <p>只生效一次，多次调用以最后一次为准，{@link #jumpTo} 通过这个方法设置跳转的目标。{@link #reset()} 会清除尚未生效的设置。
     **/
    void setStageIndex(int stageIndex);

    /**
     * <p>跳转。相当于先 {@link #setStageIndex}，再abort当前stage。
     * 目标stage在下一次 {@code tick} 才进入。如果之后没有任何stage，则下一次tick结束。
     * <p>如果在stage的tick回调里调用不会立刻执行跳转，而是排到本次tick结束后。
     * <p>manager已经结束（自然结束或被中止）时无效，需要先调用 {@link #reset()}。
     **/
    void jumpTo(int stageIndex);

    /**
     * <p>重置游戏阶段流程。abort当前stage，reset全部runner，清掉尚未生效的流转设置与已排队的请求，
     * 下一次 {@code tick} 从头开始（于从索引0起取最近的stage）。
     * <p>在stage的回调里调用不会立刻执行，而是排到本次tick结束，并丢弃此前排队的跳转/中止请求。
     * <p>打断或复位过程中某一步异常不影响其余步骤，全部执行完后再抛出，其余作为suppressed。
     **/
    @Override
    void reset();

}
