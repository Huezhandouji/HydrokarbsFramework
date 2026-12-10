package com.laktone.game.module.standard;

import com.laktone.game.module.StandardGameModule;
import org.jetbrains.annotations.NotNull;

public abstract class EventBusModule extends StandardGameModule {

    abstract public void registerListener(@NotNull Object listener);

    abstract public void unregisterListener(@NotNull Object listener);

    abstract public void publishEvent(@NotNull Object event);

}
