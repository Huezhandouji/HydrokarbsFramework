package com.hydrokarbs.event;

public abstract class HkEvent {

    public boolean isCancellable() {
        return false;
    }

}
