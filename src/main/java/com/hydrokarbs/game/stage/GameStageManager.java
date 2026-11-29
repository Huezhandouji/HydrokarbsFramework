package com.hydrokarbs.game.stage;

import lombok.val;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class GameStageManager {

    private final NavigableMap<Integer, IStageRunner> stages;

    private Integer currentStageIndex;
    private IStageRunner currentStage;
    private boolean finished;
    private boolean busy;
    private boolean acceptingRequests;

    private Integer pendingJumpId;
    private boolean pendingAbort;

    public GameStageManager(@NotNull Map<Integer, ? extends IStageRunner> stages) {
        Objects.requireNonNull(stages, "stages");
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("no stages");
        }

        TreeMap<Integer, IStageRunner> copy = new TreeMap<>();
        for (val entry : stages.entrySet()) {
            val index = Objects.requireNonNull(entry.getKey(), "stage index");
            if (index < 0) {
                throw new IllegalArgumentException("negative stage index: " + index);
            }
            copy.put(index, Objects.requireNonNull(entry.getValue(), "stage " + index));
        }
        this.stages = Collections.unmodifiableNavigableMap(copy);
    }

}