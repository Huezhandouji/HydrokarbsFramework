package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class StandardGameStageManager implements GameStageManager {

    private final NavigableMap<Integer, StageRunner> stages;
    private StageFlowCallback onStageFlow;

    private Integer currentStageIndex;
    private StageRunner currentStage;
    private boolean finished;
    private boolean busy;
    private boolean acceptingRequests;

    private Integer pendingJumpId;
    private boolean pendingAbort;
    private Integer pendingStartIndex;

    public StandardGameStageManager(@NotNull Map<Integer, ? extends StageRunner> stages) {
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

    @Override
    public void reset() {
        if (busy) throw new IllegalStateException("reentrant reset");
        if (currentStage != null) throw new IllegalStateException("call of abort(game) before reset() is required");

        busy = true;
        try {
            finished = true;
            pendingJumpId = null;
            pendingAbort = false;
            pendingStartIndex = null;
            for (val stage : stages.values()) {
                stage.reset();
            }
            currentStage = null;
            currentStageIndex = null;
            finished = false;
        } finally {
            busy = false;
        }
    }

    public boolean tick(MiniGame game) {
        if (finished) return false;
        if (busy) throw new IllegalStateException("reentrant tick");

        busy = true;
        acceptingRequests = true;
        boolean running;
        try {
            running = doTick(game);
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        } finally {
            acceptingRequests = false;
            busy = false;
        }

        try {
            applyPending(game);
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        }
        return running && !finished;
    }

    public void abort(MiniGame game) {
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
     * <p>设置下次stage流转开始的索引。下一次进入stage时从 {@code stageIndex} 开始：
     * 有这个索引的stage就进入它，没有就进入其后最近的stage，之后也没有则整局结束。
     * <p>不会打断当前stage，等它自然结束才生效；还没有进入任何stage时，第一次 {@link #tick} 生效。
     * <p>只生效一次，多次调用以最后一次为准，{@link #jumpTo} 改的也是它。{@link #reset()} 会清掉尚未生效的设置。
     **/
    @Override
    public void setStageIndex(int stageIndex) {
        pendingStartIndex = stageIndex;
    }

    /**
     * <p>跳转：相当于先 {@link #setStageIndex}，再打断当前stage（调用它的abort）。
     * 目标stage在下一次 {@link #tick} 才进入；之后没有任何stage，则下一次tick结束。
     * <p>在stage的tick回调里调用不会立刻执行，而是排到本次tick结束。
     * <p>manager已经结束（自然结束或被 {@link #abort}）时无效，需要先 {@link #reset()}。
     **/
    @Override
    public void jumpTo(int stageIndex, MiniGame game) {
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

    private boolean doTick(MiniGame game) {
        if (currentStage == null && !enterNextStage(null)) {
            return false;
        }

        boolean done;
        try {
            done = currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(game, e);
            throw e;
        }

        if (!done) {
            return true;
        }

        if (pendingAbort || pendingJumpId != null) {
            return true;
        }

        val previous = currentStageIndex;
        currentStage = null;
        currentStageIndex = null;
        if (!flowToNextStage(game, previous)) {
            return false;
        }

        try {
            currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(game, e);
            throw e;
        }
        return true;
    }

    private void applyPending(MiniGame game) {
        val target = pendingJumpId;
        pendingJumpId = null;

        if (pendingAbort) {
            pendingAbort = false;
            abort(game);
            return;
        }
        if (target != null) {
            jumpTo(target, game);
        }
    }

    private boolean flowToNextStage(MiniGame game, int previous) {
        if (onStageFlow != null) {
            val preset = pendingStartIndex;
            val natural = preset != null ? stages.ceilingEntry(preset) : stages.higherEntry(previous);
            if (natural != null) {
                onStageFlow.onStageFlow(game, previous, natural.getKey());
            }
        }
        return enterNextStage(previous);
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

    private void abortCurrent(MiniGame game, RuntimeException failure) {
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

    /**
     * 阶段自然流转回调函数式接口。当前stage自然结束、进入下一个stage之前调用
     */
    @FunctionalInterface
    public interface StageFlowCallback {

        void onStageFlow(@NotNull MiniGame game, int fromIndex, int toIndex);

    }
}
