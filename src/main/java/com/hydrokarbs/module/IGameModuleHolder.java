package com.hydrokarbs.module;

import com.hydrokarbs.game.stage.IGameStageManager;
import com.hydrokarbs.lifecycle.IReusable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public interface IGameModuleHolder extends IReusable {

    void installModule(@NotNull IGameModule module);

    void enableModule(@Nullable Class<? extends IGameModule> moduleClass);

    void enableAllModules();

    void disableModule(@Nullable Class<? extends IGameModule> moduleClass);

    void disableAllModules();

    void uninstallModule(@NotNull Class<? extends IGameModule> moduleClass);

    void uninstallAllModules();

    boolean hasModule(@NotNull Class<? extends IGameModule> moduleClass);

    <T extends IGameModule> T getModuleFirst(@NotNull Class<T> moduleClass);

    <T extends IGameModule> Map<Class<? extends T>, IGameModule> getAllModulesByClass(@NotNull Class<T> moduleClass);

    Map<Class<? extends IGameModule>, IGameModule> getAllInstalledModules();

    void tick();

}
