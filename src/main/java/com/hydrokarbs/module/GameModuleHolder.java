package com.hydrokarbs.module;

import com.hydrokarbs.artifact.Reusable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface GameModuleHolder extends Reusable {

    void installModule(@NotNull GameModule module);

    void enableModule(@Nullable Class<? extends GameModule> moduleClass);

    void enableAllModules();

    void disableModule(@Nullable Class<? extends GameModule> moduleClass);

    /**
     * 禁用指定实例：按实例精确匹配（不做类型查找），该实例未安装时静默跳过。
     */
    void disableModule(@NotNull GameModule module);

    void disableAllModules();

    void uninstallModule(@NotNull Class<? extends GameModule> moduleClass);

    /**
     * 卸载指定实例：按实例精确匹配（不做类型查找），该实例未安装时抛 {@link IllegalStateException}。
     */
    void uninstallModule(@NotNull GameModule module);

    void uninstallAllModules();

    boolean hasModule(@NotNull Class<? extends GameModule> moduleClass);

    <T extends GameModule> T getModuleFirst(@NotNull Class<T> moduleClass);

    <T extends GameModule> List<T> getAllModulesByClass(@NotNull Class<T> moduleClass);

    List<GameModule> getAllInstalledModules();

}
