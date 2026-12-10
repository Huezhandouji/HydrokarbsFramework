package com.laktone.event;

public interface Cancellable {

    boolean isCancelled();

    void setCancelled(boolean cancelled);

}
