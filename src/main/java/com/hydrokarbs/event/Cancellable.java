package com.hydrokarbs.event;

public interface Cancellable {

    boolean isCancelled();

    void setCancelled(boolean cancelled);

}
