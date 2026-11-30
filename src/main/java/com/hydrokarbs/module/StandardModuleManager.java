package com.hydrokarbs.module;

import com.hydrokarbs.game.IMiniGame;
import lombok.val;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class StandardModuleManager implements IGameModuleHolder{

    private final IMiniGame game;

    // 以模块的类为key，同一个类只保留一个实例，顺序即安装顺序
    private final Map<Class<? extends IGameModule>, IGameModule> modules = new LinkedHashMap<>();

    public StandardModuleManager(@NotNull IMiniGame game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public void installModule(@NotNull IGameModule module) {
        Objects.requireNonNull(module, "module");
        if (modules.containsKey(module.getClass())) {
            throw new IllegalStateException("module already installed: " + module.getClass().getName());
        }
        module.install();
        modules.put(module.getClass(), module);
    }

    @Override
    public void enableModule(@Nullable Class<? extends IGameModule> moduleClass) {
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
    public void disableModule(@Nullable Class<? extends IGameModule> moduleClass) {
        for (val module : targets(moduleClass)) {
            module.disable(game);
        }
    }

    @Override
    public void disableAllModules() {
        for (val module : List.copyOf(modules.values())) {
            module.disable(game);
        }
    }

    @Override
    public void uninstallModule(@NotNull Class<? extends IGameModule> moduleClass) {
        val module = getModuleFirst(moduleClass);
        if (module == null) {
            throw new IllegalStateException("module not installed: " + moduleClass.getName());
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
    public boolean hasModule(@NotNull Class<? extends IGameModule> moduleClass) {
        return getModuleFirst(moduleClass) != null;
    }

    // 按类型匹配：传入接口或父类时，取安装顺序上第一个该类型的模块
    @Override
    public <T extends IGameModule> T getModuleFirst(@NotNull Class<T> moduleClass) {
        for (val module : modules.values()) {
            if (moduleClass.isInstance(module)) return moduleClass.cast(module);
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends IGameModule> Map<Class<? extends T>, IGameModule> getAllModulesByClass(@NotNull Class<T> moduleClass) {
        val result = new LinkedHashMap<Class<? extends T>, IGameModule>();
        for (val module : modules.values()) {
            if (moduleClass.isInstance(module)) {
                result.put((Class<? extends T>) module.getClass(), module);
            }
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public Map<Class<? extends IGameModule>, IGameModule> getAllInstalledModules() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(modules));
    }

    @Override
    public void tick() {
        // 拷贝一份，允许模块在tick里安装、卸载模块
        for (val module : List.copyOf(modules.values())) {
            if (module.isEnabled()) module.tick(game);
        }
    }

    @Override
    public void reset() {
        disableAllModules();
        enableAllModules();
    }

    // moduleClass为null时是全部已安装模块，否则是第一个该类型的模块（没有则为空）
    private List<IGameModule> targets(@Nullable Class<? extends IGameModule> moduleClass) {
        if (moduleClass == null) return List.copyOf(modules.values());
        val module = getModuleFirst(moduleClass);
        return module == null ? List.of() : List.of(module);
    }

    private void uninstall(IGameModule module) {
        // 已启用的模块先结束，保证不会跳过onDisable
        module.disable(game);
        modules.remove(module.getClass());
        module.uninstall();
    }
}
