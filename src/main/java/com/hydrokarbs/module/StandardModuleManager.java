package com.hydrokarbs.module;

import com.hydrokarbs.game.MiniGame;
import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class StandardModuleManager implements GameModuleHolder {

    private final MiniGame game;

    // 以模块的类为key，同一个类只保留一个实例，顺序即安装顺序
    private final Map<Class<? extends GameModule>, GameModule> modules = new LinkedHashMap<>();

    public StandardModuleManager(@NotNull MiniGame game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public void installModule(@NotNull GameModule module) {
        Objects.requireNonNull(module, "module");
        if (modules.containsKey(module.getClass())) {
            throw new IllegalStateException("module already installed: " + module.getClass().getName());
        }
        module.install();
        modules.put(module.getClass(), module);
    }

    @Override
    public void enableModule(@Nullable Class<? extends GameModule> moduleClass) {
        for (val module : targets(moduleClass)) {
            module.enable(game);
        }
    }

    @Override
    public void enableAllModules() {
        for (val module : List.copyOf(modules.values())) {
            module.enable(game);
        }
    }

    @Override
    public void disableModule(@Nullable Class<? extends GameModule> moduleClass) {
        for (val module : targets(moduleClass)) {
            module.disable(game);
        }
    }

    // 按实例精确匹配：该实例未安装时静默跳过，与disableModule(Class)缺号时行为一致
    @Override
    public void disableModule(@NotNull GameModule module) {
        Objects.requireNonNull(module, "module");
        if (installed(module)) module.disable(game);
    }

    @Override
    public void disableAllModules() {
        for (val module : List.copyOf(modules.values())) {
            module.disable(game);
        }
    }

    @Override
    public void uninstallModule(@NotNull Class<? extends GameModule> moduleClass) {
        val module = getModuleFirst(moduleClass);
        if (module == null) {
            throw new IllegalStateException("module not installed: " + moduleClass.getName());
        }
        uninstall(module);
    }

    // 按实例精确匹配：传入的不是本管理器登记的那个实例时视为未安装
    @Override
    public void uninstallModule(@NotNull GameModule module) {
        Objects.requireNonNull(module, "module");
        if (!installed(module)) {
            throw new IllegalStateException("module not installed: " + module.getClass().getName());
        }
        uninstall(module);
    }

    @Override
    public void uninstallAllModules() {
        for (val module : List.copyOf(modules.values())) {
            uninstall(module);
        }
    }

    @Override
    public boolean hasModule(@NotNull Class<? extends GameModule> moduleClass) {
        return getModuleFirst(moduleClass) != null;
    }

    // 按类型匹配：传入接口或父类时，取安装顺序上第一个该类型的模块
    @Override
    public <T extends GameModule> T getModuleFirst(@NotNull Class<T> moduleClass) {
        for (val module : modules.values()) {
            if (moduleClass.isInstance(module)) return moduleClass.cast(module);
        }
        return null;
    }

    // 按类型匹配：返回所有该类型的模块，顺序即安装顺序
    @Override
    public <T extends GameModule> List<T> getAllModulesByClass(@NotNull Class<T> moduleClass) {
        val result = new ArrayList<T>();
        for (val module : modules.values()) {
            if (moduleClass.isInstance(module)) result.add(moduleClass.cast(module));
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public List<GameModule> getAllInstalledModules() {
        return Collections.unmodifiableList(new ArrayList<>(modules.values()));
    }

    public void tick() {
        // 拷贝一份，允许模块在tick里安装、卸载模块
        // tick不在GameModule契约上（tick由实现处理），只驱动StandardGameModule
        for (val module : List.copyOf(modules.values())) {
            if (module instanceof StandardGameModule standardModule && standardModule.isEnabled()) standardModule.tick(game);
        }
    }

    @Override
    public void reset() {
        disableAllModules();
        enableAllModules();
    }

    // moduleClass为null时是全部已安装模块，否则是第一个该类型的模块（没有则为空）
    private List<GameModule> targets(@Nullable Class<? extends GameModule> moduleClass) {
        if (moduleClass == null) return List.copyOf(modules.values());
        val module = getModuleFirst(moduleClass);
        return module == null ? List.of() : List.of(module);
    }

    // 同一类只保留一个实例，登记的就是不是传入对象即为精确匹配
    private boolean installed(@NotNull GameModule module) {
        return modules.get(module.getClass()) == module;
    }

    private void uninstall(GameModule module) {
        // 已启用的模块先结束，保证不会跳过onDisable
        module.disable(game);
        modules.remove(module.getClass());
        module.uninstall();
    }
}
