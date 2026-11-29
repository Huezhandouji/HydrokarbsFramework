package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.AbstractGame;
import lombok.Getter;
import lombok.val;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class LargeGameStage implements IStageRunner {

    @Getter
    private final String name;
    private final List<IStageRunner> runners;

    private boolean aborted;
    private boolean busy;

    public LargeGameStage(@NotNull String name, @NotNull List<IStageRunner> runners){
        this.name = Objects.requireNonNull(name);
        this.runners = List.copyOf(runners);
    }

    public static LargeGameStage ofTasks(@NotNull String name, @NotNull IStageTask... tasks) {
        List<IStageRunner> runners = new ArrayList<>(tasks.length);
        for (val task : tasks) {
            runners.add(new StageTaskRunner(task));
        }
        return new LargeGameStage(name, runners);
    }

    public static LargeGameStage ofTasks(@NotNull IStageTask... tasks) {
        return ofTasks(
                UUID.randomUUID().toString(),
                tasks
        );
    }

    public static LargeGameStage ofRunners(@NotNull String name, @NotNull IStageRunner... runners){
        return new LargeGameStage(name, Arrays.stream(runners).toList());
    }

    public static LargeGameStage ofRunners(@NotNull IStageRunner... runners) {
        return ofRunners(
                UUID.randomUUID().toString(),
                runners
        );
    }

    @Override
    public boolean tick(AbstractGame game){
        if (busy) throw new IllegalStateException("reentrant tick");
        if (aborted) return true;

        busy = true;
        try {
            var allDone = true;
            for (val r : runners) {
                if (!r.tick(game)) {
                    allDone = false;
                }
            }
            return aborted || allDone;
        } finally {
            busy = false;
        }
    }

    @Override
    public void abort(AbstractGame game){
        if (aborted) return;
        if (busy) throw new IllegalStateException("reentrant abort");

        busy = true;
        try {
            aborted = true;
            RuntimeException first = null;
            for (val runner : runners) {
                try {
                    runner.abort(game);
                } catch (RuntimeException e) {
                    if (first == null) first = e;
                    else first.addSuppressed(e);
                }
            }
            if (first != null) throw first;
        } finally {
            busy = false;
        }
    }

    @Override
    public void reset() {
        if (busy) throw new IllegalStateException("reentrant reset");

        busy = true;
        try {
            for (val runner : runners) {
                runner.reset();
            }
            aborted = false;
        } finally {
            busy = false;
        }
    }

    @Override
    public boolean isDone() {
        if (aborted) return true;
        for (val r : runners){
            if (!r.isDone()) return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "Stage[" + name + "]";
    }

}
