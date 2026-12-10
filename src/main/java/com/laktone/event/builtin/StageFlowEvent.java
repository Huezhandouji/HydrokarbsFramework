package com.laktone.event.builtin;

import com.laktone.event.LakEvent;
import lombok.Getter;
import lombok.Setter;

public class StageFlowEvent extends LakEvent {

    @Getter
    private final int oldStageIndex;

    @Getter
    private final int originalNextStageIndex;

    @Getter @Setter
    private int nextStageIndex;

    public StageFlowEvent(int oldStageIndex, int originalNextStageIndex) {
        this.oldStageIndex = oldStageIndex;
        this.originalNextStageIndex = originalNextStageIndex;
        this.nextStageIndex = originalNextStageIndex;
    }

}
