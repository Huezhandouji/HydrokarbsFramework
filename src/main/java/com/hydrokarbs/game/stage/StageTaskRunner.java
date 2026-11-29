package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.AbstractGame;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class StageTaskRunner implements IStageRunner {

    private final IStageTask task;
    private State state = State.PENDING;
    private boolean busy;

    @ApiStatus.Internal
    public StageTaskRunner(@NotNull IStageTask task){
        this.task = Objects.requireNonNull(task);
    }


    @Override
    public boolean tick(AbstractGame game) {
        if (busy) throw new IllegalStateException("reentrant tick");

        busy = true;
        try {
            return switch (state) {
                case PENDING -> {
                    state = State.RUNNING;
                    try {
                        task.onStart(game);
                    } catch (RuntimeException e) {
                        endAfterFailure(game, e);
                        throw e;
                    }
                    yield false;
                }
                case RUNNING -> {
                    boolean done;
                    try {
                        done = task.onTick(game);
                    } catch (RuntimeException e) {
                        endAfterFailure(game, e);
                        throw e;
                    }
                    if (!done) yield false;
                    state = State.DONE;
                    task.onEnd(game);
                    yield true;
                }
                case DONE -> true;
            };
        } finally {
            busy = false;
        }
    }

    private void endAfterFailure(AbstractGame game, RuntimeException failure) {
        state = State.DONE;
        try {
            task.onEnd(game);
        } catch (RuntimeException cleanupFailure) {
            failure.addSuppressed(cleanupFailure);
        }
    }

    @Override
    public void abort(AbstractGame game) {
        if (busy) throw new IllegalStateException("reentrant abort");
        if (state != State.RUNNING) return;

        busy = true;
        try {
            state = State.DONE;
            task.onEnd(game);
        } finally {
            busy = false;
        }
    }

    @Override
    public void reset() {
        if (busy) throw new IllegalStateException("reentrant reset");
        if (state == State.RUNNING) throw new IllegalStateException("abort before reset");

        busy = true;
        try {
            task.reset();
            state = State.PENDING;
        } finally {
            busy = false;
        }
    }

    @Override
    public boolean isDone() {
        return state == State.DONE;
    }

    private enum State {
        PENDING,
        RUNNING,
        DONE
    }
}
