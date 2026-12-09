package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import lombok.val;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * 以索引为身份的有序阶段表，逐阶段驱动。
 * <p>构造时绑定游戏：runner 回调收到的游戏实例、打断当前stage时传给它的，都是这个游戏。
 * <p>请求排队：{@link #tick} 的 stage 回调里发起的 jumpTo / reset / 中止不会立刻执行，排到本次 tick 结束；
 * 回调里请求过之后，本次 tick 不再进入下一个stage。
 * <p>重入守卫：tick 之外直接调用 jumpTo / abort / reset 时，在它们触发的回调里重入抛 {@link IllegalStateException}。
 */
public final class StandardGameStageManager implements GameStageManager {

    // 所属游戏：runner 回调与打断当前stage都以它为参数
    private final MiniGame game;

    private final NavigableMap<Integer, StageRunner> stages;
    private StageFlowCallback onStageFlow;

    private Integer currentStageIndex;
    private StageRunner currentStage;
    private boolean finished;
    private boolean busy;
    private boolean acceptingRequests;

    private Integer pendingJumpId;
    private boolean pendingAbort;
    private boolean pendingReset;
    private Integer pendingStartIndex;

    public StandardGameStageManager(@NotNull MiniGame game, @NotNull Map<Integer, ? extends StageRunner> stages) {
        this.game = Objects.requireNonNull(game, "game");
        Objects.requireNonNull(stages, "stages");
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("no stages");
        }

        val copy = new TreeMap<Integer, StageRunner>();
        for (val entry : stages.entrySet()) {
            val index = Objects.requireNonNull(entry.getKey(), "stage index");
            if (index < 0) {
                throw new IllegalArgumentException("negative stage index: " + index);
            }
            copy.put(index, Objects.requireNonNull(entry.getValue(), "stage " + index));
        }
        this.stages = Collections.unmodifiableNavigableMap(copy);
    }

    /**
     * {@inheritDoc}
     * <p>执行顺序：丢弃已排队的请求与尚未生效的流转设置，打断当前stage，复位全部runner，回到起点。
     */
    @Override
    public void reset() {
        if (busy) {
            if (acceptingRequests) {
                // 回调里的重置请求：排到本次tick结束，此前排队的跳转/中止请求作废
                pendingReset = true;
                pendingAbort = false;
                pendingJumpId = null;
                return;
            }
            throw new IllegalStateException("reentrant reset");
        }

        busy = true;
        try {
            RuntimeException failure = null;
            pendingJumpId = null;
            pendingAbort = false;
            pendingReset = false;
            pendingStartIndex = null;

            // 打断当前stage
            val stage = currentStage;
            currentStage = null;
            currentStageIndex = null;
            if (stage != null) {
                try {
                    stage.abort(game);
                } catch (RuntimeException e) {
                    failure = e;
                }
            }

            // 复位全部runner
            for (val runner : stages.values()) {
                try {
                    runner.reset();
                } catch (RuntimeException e) {
                    failure = aggregateFailure(failure, e);
                }
            }

            // 回到起点
            finished = false;
            if (failure != null) throw failure;
        } finally {
            busy = false;
        }
    }

    @ApiStatus.Internal
    public boolean tick() {
        if (finished) return false;
        if (busy) throw new IllegalStateException("reentrant tick");

        busy = true;
        acceptingRequests = true;
        boolean running;
        try {
            running = doTick();
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        } finally {
            acceptingRequests = false;
            busy = false;
        }

        try {
            applyPending();
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        }
        return running && !finished;
    }

    /**
     * 中止流程：结束当前stage（调用它的abort），此后manager保持结束状态，直到 {@link #reset()}。
     * <p>在stage的回调里调用不会立刻执行，而是排到本次tick结束。
     */
    @ApiStatus.Internal
    public void abort() {
        if (finished) return;
        if (busy) {
            if (acceptingRequests) {
                pendingAbort = true;
                return;
            }
            throw new IllegalStateException("reentrant abort");
        }

        busy = true;
        try {
            finished = true;
            val stage = currentStage;
            try {
                if (stage != null) stage.abort(game);
            } finally {
                currentStage = null;
                currentStageIndex = null;
            }
        } finally {
            busy = false;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setStageIndex(int stageIndex) {
        pendingStartIndex = stageIndex;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void jumpTo(int stageIndex) {
        if (busy) {
            if (acceptingRequests) {
                pendingJumpId = stageIndex;
                return;
            }
            throw new IllegalStateException("reentrant jumpTo");
        }

        busy = true;
        try {
            pendingStartIndex = stageIndex;

            val oldStage = currentStage;
            try {
                if (oldStage != null) oldStage.abort(game);
            } catch (RuntimeException e) {
                finished = true;
                throw e;
            } finally {
                currentStage = null;
                currentStageIndex = null;
            }
        } finally {
            busy = false;
        }
    }

    /**
     * 设置阶段自然流转回调lambda，任何时间可调用，传 null 表示不触发
     */
    public void setOnStageFlow(@Nullable StageFlowCallback onStageFlow) {
        this.onStageFlow = onStageFlow;
    }

    private boolean doTick() {
        if (currentStage == null && !enterNextStage(null)) {
            return false;
        }

        boolean done;
        try {
            done = currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(e);
            throw e;
        }

        if (!done) {
            return true;
        }

        if (hasPendingRequest()) {
            return true;
        }

        val previous = currentStageIndex;
        currentStage = null;
        currentStageIndex = null;
        if (!flowToNextStage(previous)) {
            return false;
        }
        // 流转回调里排队了中止/跳转/重置：本次不进入下一个stage，留给tick末尾统一处理
        if (currentStage == null) {
            return true;
        }

        try {
            currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(e);
            throw e;
        }
        return true;
    }

    private void applyPending() {
        // 重置之后才排队的请求不归它丢弃：先取出，重置执行完再接上
        val jumpAfterReset = pendingJumpId;
        val abortAfterReset = pendingAbort;
        val startIndexAfterReset = pendingStartIndex;
        pendingJumpId = null;
        pendingAbort = false;
        pendingStartIndex = null;

        if (pendingReset) {
            pendingReset = false;
            reset();
        }
        pendingStartIndex = startIndexAfterReset;

        if (abortAfterReset) {
            abort();
            return;
        }
        if (jumpAfterReset != null) {
            jumpTo(jumpAfterReset);
        }
    }

    private boolean flowToNextStage(int previous) {
        if (onStageFlow != null) {
            val preset = pendingStartIndex;
            val natural = preset != null ? stages.ceilingEntry(preset) : stages.higherEntry(previous);
            if (natural != null) {
                onStageFlow.onStageFlow(game, previous, natural.getKey());
            }
        }
        // 流转回调里排队了中止/跳转/重置：本次不再进入下一个stage
        return hasPendingRequest() || enterNextStage(previous);
    }

    private boolean enterNextStage(Integer afterIndex) {
        val startIndex = pendingStartIndex;
        pendingStartIndex = null;
        Map.Entry<Integer, StageRunner> next;
        if (startIndex != null) {
            // setStageIndex指定的起点：有这个索引的stage就进它，没有就进其后最近的
            next = stages.ceilingEntry(startIndex);
        } else {
            next = afterIndex == null ? stages.firstEntry() : stages.higherEntry(afterIndex);
        }

        if (next == null) {
            currentStage = null;
            currentStageIndex = null;
            finished = true;
            return false;
        }

        val stage = next.getValue();
        stage.reset();
        currentStageIndex = next.getKey();
        currentStage = stage;
        return true;
    }

    private void abortCurrent(RuntimeException failure) {
        val stage = currentStage;
        try {
            if (stage != null) stage.abort(game);
        } catch (RuntimeException e) {
            failure.addSuppressed(e);
        } finally {
            currentStage = null;
            currentStageIndex = null;
        }
    }

    // 回调里排队的中止/跳转/重置请求，尚未处理
    private boolean hasPendingRequest() {
        return pendingAbort || pendingJumpId != null || pendingReset;
    }

    // 统一外抛异常（首个异常，其余 suppressed）
    private static RuntimeException aggregateFailure(RuntimeException failure, RuntimeException e) {
        if (failure == null) return e;
        failure.addSuppressed(e);
        return failure;
    }

    /**
     * 阶段自然流转回调函数式接口。当前stage自然结束、进入下一个stage之前调用
     */
    @FunctionalInterface
    public interface StageFlowCallback {

        void onStageFlow(@NotNull MiniGame game, int fromIndex, int toIndex);

    }
}
