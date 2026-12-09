package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.MiniGame;
import lombok.Getter;
import lombok.val;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Consumer;

/**
 * 由多个子阶段组成的大阶段。每次 tick 依次驱动全部子阶段，全部结束即本阶段结束。
 * <p>钩子依靠继承覆写，不想继承时用 {@link #builder(String)} 传 lambda。
 */
public class ComplexGameStage implements StageRunner {

    @Getter
    private final String name;
    private final List<StageRunner> runners;

    private State state = State.PENDING;
    private boolean busy;

    public ComplexGameStage(@NotNull String name, @NotNull List<StageRunner> runners){
        this.name = Objects.requireNonNull(name);
        this.runners = List.copyOf(runners);
    }

    public static ComplexGameStage ofTasks(@NotNull String name, @NotNull StageTask... tasks) {
        List<StageRunner> runners = new ArrayList<>(tasks.length);
        for (val task : tasks) {
            runners.add(new StageTaskRunner(task));
        }
        return new ComplexGameStage(name, runners);
    }

    public static ComplexGameStage ofTasks(@NotNull StageTask... tasks) {
        return ofTasks(
                UUID.randomUUID().toString(),
                tasks
        );
    }

    public static ComplexGameStage ofRunners(@NotNull String name, @NotNull StageRunner... runners){
        return new ComplexGameStage(name, Arrays.stream(runners).toList());
    }

    public static ComplexGameStage ofRunners(@NotNull StageRunner... runners) {
        return ofRunners(
                UUID.randomUUID().toString(),
                runners
        );
    }

    public static Builder builder() {
        return builder(UUID.randomUUID().toString());
    }

    public static Builder builder(@NotNull String name) {
        return new Builder(name);
    }

    // ===== 钩子 =====

    /**
     * 本阶段开始时调用一次。第一次 tick 的开头，此时尚未驱动任何子阶段
     */
    protected void onStart(MiniGame game) {
    }

    /**
     * 本阶段结束时调用一次，此时全部子阶段已结束。自然结束、被 abort、子阶段抛异常时都会调用。
     * onStart 抛异常时同样调用
     */
    protected void onEnd(MiniGame game) {
    }

    // ===== 生命周期 =====

    @Override
    public final boolean tick(MiniGame game){
        if (busy) throw new IllegalStateException("reentrant tick");
        if (state == State.DONE) return true;

        busy = true;
        try {
            if (state == State.PENDING) {
                state = State.RUNNING;
                try {
                    onStart(game);
                } catch (RuntimeException e) {
                    endAfterFailure(game, e);
                    throw e;
                }
            }

            var allDone = true;
            for (val r : runners) {
                if (!r.tick(game)) {
                    allDone = false;
                }
            }
            if (!allDone) return false;

            state = State.DONE;
            onEnd(game);
            return true;
        } finally {
            busy = false;
        }
    }

    @Override
    public final void abort(MiniGame game){
        if (busy) throw new IllegalStateException("reentrant abort");
        if (state != State.RUNNING) return;

        busy = true;
        try {
            state = State.DONE;
            RuntimeException failure = null;
            for (val runner : runners) {
                failure = cleanupFailure(failure, () -> runner.abort(game));
            }
            // 全部子阶段结束之后才结束本阶段，子阶段结束失败也不跳过
            failure = cleanupFailure(failure, () -> onEnd(game));
            if (failure != null) throw failure;
        } finally {
            busy = false;
        }
    }

    @Override
    public final void reset() {
        if (busy) throw new IllegalStateException("reentrant reset");
        if (state == State.RUNNING) throw new IllegalStateException("abort before reset");

        busy = true;
        try {
            for (val runner : runners) {
                runner.reset();
            }
            state = State.PENDING;
        } finally {
            busy = false;
        }
    }

    @Override
    public final boolean isDone() {
        return state == State.DONE;
    }

    @Override
    public String toString() {
        return "Stage[" + name + "]";
    }

    // ===== 内部 =====

    // onStart 失败，本阶段直接结束，再抛出原异常
    private void endAfterFailure(MiniGame game, RuntimeException failure) {
        state = State.DONE;
        try {
            onEnd(game);
        } catch (RuntimeException cleanupFailure) {
            failure.addSuppressed(cleanupFailure);
        }
    }

    // 一步失败不影响后面的清理，最后统一抛出
    private static RuntimeException cleanupFailure(RuntimeException failure, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            if (failure == null) return e;
            failure.addSuppressed(e);
        }
        return failure;
    }

    private enum State {
        PENDING,
        RUNNING,
        DONE
    }

    /**
     * {@link ComplexGameStage} 构建器。addTask / addRunner 逐个加入子阶段，onStart / onEnd 传入 lambda 充当钩子，
     * 方便分步添加task，免去为了写钩子而继承 LargeGameStage
     */
    public static final class Builder {

        private final String name;
        private final List<StageRunner> runners = new ArrayList<>();
        private Consumer<MiniGame> onStart;
        private Consumer<MiniGame> onEnd;

        private Builder(@NotNull String name) {
            this.name = Objects.requireNonNull(name);
        }

        /**
         * 加入一个子任务，将为这个子任务构建 {@link StageTaskRunner}，然后按加入顺序驱动。
         */
        public Builder addTask(@NotNull StageTask task) {
            runners.add(new StageTaskRunner(Objects.requireNonNull(task, "task")));
            return this;
        }

        /**
         * 加入一个子阶段runner（嵌套的 LargeGameStage 或自定义 StageRunner），按加入顺序驱动
         */
        public Builder addRunner(@NotNull StageRunner runner) {
            runners.add(Objects.requireNonNull(runner, "runner"));
            return this;
        }

        /**
         * 设置阶段开启回调，多次设置以最后一次为准
         */
        public Builder onStart(@NotNull Consumer<MiniGame> onStart) {
            this.onStart = Objects.requireNonNull(onStart, "onStart");
            return this;
        }

        /**
         * 设置阶段结束回调，多次设置以最后一次为准
         */
        public Builder onEnd(@NotNull Consumer<MiniGame> onEnd) {
            this.onEnd = Objects.requireNonNull(onEnd, "onEnd");
            return this;
        }

        /**
         * 构建一个匿名 {@link ComplexGameStage} 对象。
         * <p>已将onStart和onEnd钩子重写。lambda将在对应生命周期方法中调用。
         */
        public ComplexGameStage build() {
            val start = onStart;
            val end = onEnd;
            return new ComplexGameStage(name, runners) {
                @Override
                protected void onStart(MiniGame game) {
                    if (start != null) start.accept(game);
                }

                @Override
                protected void onEnd(MiniGame game) {
                    if (end != null) end.accept(game);
                }
            };
        }

    }
}
