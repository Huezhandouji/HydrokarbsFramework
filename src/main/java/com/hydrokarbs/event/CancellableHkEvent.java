package com.hydrokarbs.event;

import lombok.Getter;
import lombok.Setter;

public abstract class CancellableHkEvent extends HkEvent implements Cancellable {

    @Getter @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancellable() {
        return true;
    }

}
