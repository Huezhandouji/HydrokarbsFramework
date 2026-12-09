package com.hydrokarbs.game.module;

import com.hydrokarbs.artifact.Reusable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 模块管理器。
 * <p>内置模块（游戏装配时登记的基础设施模块，登记入口在实现类上）对安装、启停与查询与普通模块无异，只是不能卸载。
 */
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

    /**
     * 卸载第一个该类型的模块（传入接口或父类时按类型匹配）；目标是内置模块时抛 {@link IllegalStateException}。
     */
    void uninstallModule(@NotNull Class<? extends GameModule> moduleClass);

    /**
     * 卸载指定实例：按实例精确匹配（不做类型查找），该实例未安装时抛 {@link IllegalStateException}；
     * 目标是内置模块时同样抛 {@link IllegalStateException}。
     */
    void uninstallModule(@NotNull GameModule module);

    /**
     * 卸载全部非内置模块。
     */
    void uninstallAllModules();

    boolean hasModule(@NotNull Class<? extends GameModule> moduleClass);

    <T extends GameModule> T getModuleFirst(@NotNull Class<T> moduleClass);

    <T extends GameModule> List<T> getAllModulesByClass(@NotNull Class<T> moduleClass);

    List<GameModule> getAllInstalledModules();

    /**
     * 重置：先禁用全部模块，再按安装顺序重新启用全部模块。
     * <p>用于游戏运行中不重启游戏地重启全部模块。
     */
    @Override
    void reset();

}
