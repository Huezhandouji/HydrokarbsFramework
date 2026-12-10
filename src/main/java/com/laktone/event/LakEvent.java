package com.laktone.event;

public abstract class LakEvent {

    public boolean isCancellable() {
        return false;
    }

}
