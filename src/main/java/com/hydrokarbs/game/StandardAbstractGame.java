package com.hydrokarbs.game;

import com.hydrokarbs.game.stage.IGameStageManager;
import com.hydrokarbs.module.IGameModule;
import com.hydrokarbs.module.IGameModuleHolder;
import com.hydrokarbs.module.StandardGameModule;
import com.hydrokarbs.module.StandardModuleManager;
import org.jetbrains.annotations.NotNull;

public abstract class StandardAbstractGame implements IMiniGame {

    private IMiniGame.State state = State.PENDING;
    private boolean initialized;

    private IGameStageManager stageManager;
    private IGameModuleHolder moduleManager;

    @Override
    public IGameModuleHolder getModuleManager() {
        return moduleManager;
    }

    @Override
    public void jumpToStageIndex(int stageIndex) {
        stageManager.jumpTo(stageIndex, this);
    }

    @Override
    public void setNextStageIndex(int stageIndex) {
        stageManager.setStageIndex(stageIndex);
    }

    @Override
    public final void init() {
        if (initialized) return;
        moduleManager = new StandardModuleManager(this);
        stageManager = buildGameStages();
        onInitialize();
        initialized = true;
    }

    @Override
    public final void start() {
        if (!initialized || state == State.RUNNING) return;
        // 先置为RUNNING，onStart和模块的onEnable看到的才是运行中的状态
        IMiniGame.State previous = state;
        state = State.RUNNING;
        try {
            onStart();
            moduleManager.enableAllModules();
        } catch (RuntimeException e) {
            state = previous;
            throw e;
        }
    }

    @Override
    public final void tick() {
        if (state != State.RUNNING) return;
        moduleManager.tick();
        stageManager.tick(this);
    }

    @Override
    public final void end() {
        if (state != State.RUNNING) return;
        state = State.TERMINATED;
        RuntimeException failure = null;
        failure = cleanupFailure(failure, () -> stageManager.abort(this));
        failure = cleanupFailure(failure, () -> stageManager.reset());
        failure = cleanupFailure(failure, moduleManager::disableAllModules);
        failure = cleanupFailure(failure, this::onTerminate);
        if (failure != null) throw failure;
    }

    @Override
    public @NotNull State getState() {
        return state;
    }

    @Override
    public boolean isInitialized() {
        return initialized;
    }

    public void installModule(IGameModule module) {
        this.moduleManager.installModule(module);
    }

    public void uninstallModule(Class<? extends IGameModule> moduleClass) {
        this.moduleManager.uninstallModule(moduleClass);
    }

    protected abstract IGameStageManager buildGameStages();

    public void onInitialize() {
    }

    public void onStart() {
    }

    public void onTerminate() {
    }

    // 一步失败不影响后面的清理，最后统一抛出
    private static RuntimeException cleanupFailure(RuntimeException failure, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            if (failure == null) return e;
            failure.addSuppressed(e);
        }
        return failure;
    }
}
