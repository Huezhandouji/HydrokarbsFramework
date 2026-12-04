package com.hydrokarbs.event.builtin;

import com.hydrokarbs.event.HkEvent;
import lombok.Getter;
import lombok.Setter;

public class StageFlowEvent extends HkEvent {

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
