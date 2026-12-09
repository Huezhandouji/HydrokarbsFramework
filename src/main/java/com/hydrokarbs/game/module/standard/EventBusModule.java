package com.hydrokarbs.game.module.standard;

import com.hydrokarbs.game.module.StandardGameModule;
import org.jetbrains.annotations.NotNull;

public abstract class EventBusModule extends StandardGameModule {

    abstract public void registerListener(@NotNull Object listener);

    abstract public void unregisterListener(@NotNull Object listener);

    abstract public void publishEvent(@NotNull Object event);

}
