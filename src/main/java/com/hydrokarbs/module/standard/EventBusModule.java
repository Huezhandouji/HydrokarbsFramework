package com.hydrokarbs.module.standard;

import com.hydrokarbs.module.StandardGameModule;
import org.jetbrains.annotations.NotNull;

public abstract class EventBusModule extends StandardGameModule {

    abstract public void registerListener(@NotNull Object listener);

    abstract public void unregisterListener(@NotNull Object listener);

    abstract public void publishEvent(@NotNull Object event);

}
