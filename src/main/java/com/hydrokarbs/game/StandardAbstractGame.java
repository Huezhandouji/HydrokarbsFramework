package com.hydrokarbs.game;

import com.hydrokarbs.event.builtin.StageFlowEvent;
import com.hydrokarbs.game.stage.GameStageManager;
import com.hydrokarbs.game.stage.StandardGameStageManager;
import com.hydrokarbs.game.stage.StageRunner;
import com.hydrokarbs.module.GameModule;
import com.hydrokarbs.module.GameModuleHolder;
import com.hydrokarbs.module.StandardModuleManager;
import com.hydrokarbs.module.standard.EventBusModule;
import com.hydrokarbs.module.standard.GreenrobotEventBusModule;
import com.hydrokarbs.module.standard.HkPlayerManagerModule;
import com.hydrokarbs.module.standard.StandardPlayerManagerModule;
import lombok.val;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * MiniGame 的标准机制实现, bukkit scheduler 驱动
 * <p>本类同时实现 {@link GameStageManager} 与 {@link GameModuleHolder} ，
 * {@code getStageManager()} / {@code getModuleManager()} 返回自身，各接口方法在
 * 处理完特殊情况（内置模块保护、状态守卫、终止分流）后委托给内置的
 * StandardGameStageManager / StandardModuleManager。
 */
public abstract class StandardAbstractGame implements MiniGame, GameStageManager, GameModuleHolder {

    private final Plugin plugin;
    private BukkitTask tickerTask;

    private State state = State.PENDING;
    private boolean initialized;

    // 内置标准实现：门面处理完特殊情况后交由它们执行
    private final StandardModuleManager standardModuleManager;
    private StandardGameStageManager standardStageManager;

    // installBuiltinModule 登记的模块类，卸载路径受保护
    private final Set<Class<? extends GameModule>> builtinModules = new HashSet<>();

    // 默认捆绑模块
    private EventBusModule builtinEventBusModule;
    private HkPlayerManagerModule builtinHkPlayerManagerModule;

    // 阶段回调内 terminate 的分流标志
    private boolean insideStageTick;
    private boolean endDeferred;

    protected StandardAbstractGame(@NotNull Plugin plugin) {
        this.plugin = plugin;
        // 构造即建：门面方法在 launch 之前就已可用（旧设计在 init 前拿到的是 null）
        this.standardModuleManager = new StandardModuleManager(this);
    }

    // ===== MiniGame 契约 =====

    /**
     * 初始化游戏（若未初始化），启动游戏并注册ticker驱动。
     * <p>本游戏已在驱动时为空操作（不会重复注册ticker）
     * <p>初始化或start的异常原样抛给调用者，此时不会注册ticker，可重试
     */
    @Override
    public final void launch() {
        if (tickerTask != null) return;
        if (!initialized) init();
        // 先启动游戏再注册ticker：start()抛出时不会注册ticker
        start();
        tickerTask = plugin.getServer().getScheduler().runTaskTimer(
                plugin,
                this::doTick,
                1L, 1L
        );
    }

    /**
     * 结束游戏并取消ticker。
     * <p>游戏不处于RUNNING状态时为空操作
     * <p>end的异常原样抛给调用者（ticker已先行取消，不会残留）
     */
    @Override
    public final void terminate() {
        if (state != State.RUNNING) return;
        doEnd();
    }

    @Override
    public final GameModuleHolder getModuleManager() {
        return this;
    }

    @Override
    public final GameStageManager getStageManager() {
        return this;
    }

    // 接口已不再声明，保留给持有具体类型的调用方
    @Override
    public final State getState() {
        return state;
    }

    public final boolean isInitialized() {
        return initialized;
    }

    // ===== GameStageManager 套壳 =====

    @Override
    public final void setStageIndex(int stageIndex) {
        requireStageManager().setStageIndex(stageIndex);
    }

    @Override
    public final void jumpTo(int stageIndex, MiniGame game) {
        requireStageManager().jumpTo(stageIndex, game);
    }

    /**
     * 重置
     * <p>RUNNING 时抛异常（需先 terminate），未初始化时空操作。
     * 阶段管理器重置 + 模块全部禁用（不启用，等下次 start 在 RUNNING 态下启用），
     * 全部成功后回到 PENDING；失败则状态不动、可重试。
     */
    @Override
    public final void reset() {
        if (state == State.RUNNING) {
            throw new IllegalStateException("terminate the game before reset()");
        }
        if (!initialized) return;
        RuntimeException failure = null;
        failure = cleanupFailure(failure, () -> standardStageManager.reset());
        failure = cleanupFailure(failure, standardModuleManager::disableAllModules);
        if (failure != null) throw failure;
        state = State.PENDING;
    }

    // ===== GameModuleHolder 套壳 =====

    @Override
    public final void installModule(@NotNull GameModule module) {
        standardModuleManager.installModule(module);
    }

    /**
     * 安装内置模块（框架标准模块、游戏基础设施）并登记。
     * <p>登记后的模块对查询可见，但卸载受保护
     * {@link #uninstallModule} 抛异常，{@link #uninstallAllModules} 跳过。
     * <p>在 onInitialize 里调用。
     */
    protected final void installBuiltinModule(@NotNull GameModule module) {
        standardModuleManager.installModule(module);
        builtinModules.add(module.getClass());
    }



    @Override
    public final void enableModule(@Nullable Class<? extends GameModule> moduleClass) {
        standardModuleManager.enableModule(moduleClass);
    }

    @Override
    public final void enableAllModules() {
        standardModuleManager.enableAllModules();
    }

    @Override
    public final void disableModule(@Nullable Class<? extends GameModule> moduleClass) {
        standardModuleManager.disableModule(moduleClass);
    }

    @Override
    public final void disableModule(@NotNull GameModule module) {
        standardModuleManager.disableModule(module);
    }

    @Override
    public final void disableAllModules() {
        standardModuleManager.disableAllModules();
    }

    @Override
    public final void uninstallModule(@NotNull Class<? extends GameModule> moduleClass) {
        if (builtinModules.contains(moduleClass)) {
            throw new IllegalStateException("built-in module cannot be uninstalled: " + moduleClass.getName());
        }
        standardModuleManager.uninstallModule(moduleClass);
    }

    /**
     * {@inheritDoc}
     * <p>内置模块同样受保护：同一类只保留一个实例，按类比对即等价于按实例比对。
     */
    @Override
    public final void uninstallModule(@NotNull GameModule module) {
        if (builtinModules.contains(module.getClass())) {
            throw new IllegalStateException("built-in module cannot be uninstalled: " + module.getClass().getName());
        }
        standardModuleManager.uninstallModule(module);
    }

    @Override
    public final void uninstallAllModules() {
        // 快照遍历（getAllInstalledModules 返回拷贝，顺序即安装顺序），内置模块保留
        for (GameModule module : standardModuleManager.getAllInstalledModules()) {
            if (!builtinModules.contains(module.getClass())) {
                standardModuleManager.uninstallModule(module.getClass());
            }
        }
    }

    @Override
    public final boolean hasModule(@NotNull Class<? extends GameModule> moduleClass) {
        return standardModuleManager.hasModule(moduleClass);
    }

    @Override
    public final <T extends GameModule> T getModuleFirst(@NotNull Class<T> moduleClass) {
        return standardModuleManager.getModuleFirst(moduleClass);
    }

    @Override
    public final <T extends GameModule> List<T> getAllModulesByClass(@NotNull Class<T> moduleClass) {
        return standardModuleManager.getAllModulesByClass(moduleClass);
    }

    @Override
    public final List<GameModule> getAllInstalledModules() {
        return standardModuleManager.getAllInstalledModules();
    }

    // ===== 核心生命周期：private，下属构件无法触达 =====

    private void init() {
        if (initialized) return;
        standardStageManager = new StandardGameStageManager(buildGameStages());

        // 安装内置事件总线模块
        this.builtinEventBusModule = new GreenrobotEventBusModule();
        installBuiltinModule(builtinEventBusModule);

        // 向内置事件总线发布stage流转事件
        this.standardStageManager.setOnStageFlow((fuck, from, to) -> {
            val event = new StageFlowEvent(from, to);
            builtinEventBusModule.publishEvent(event);
            if (event.getOriginalNextStageIndex() != event.getNextStageIndex()) {
                setStageIndex(event.getNextStageIndex());
            }
        });

        // 安装内置玩家管理器（默认标准实现，玩法可覆写 createBuiltinPlayerManager 替换为自定义管理器）
        this.builtinHkPlayerManagerModule = createBuiltinPlayerManager();
        installBuiltinModule(builtinHkPlayerManagerModule);

        onInitialize();
        initialized = true;
    }

    private void start() {
        if (!initialized || state == State.RUNNING) return;
        // 先置为RUNNING，onStart和模块的onEnable看到的才是运行中的状态
        State previous = state;
        state = State.RUNNING;
        try {
            onStart();
            standardModuleManager.enableAllModules();
        } catch (RuntimeException e) {
            state = previous;
            throw e;
        }
    }

    private void tick() {
        if (state != State.RUNNING) return;
        standardModuleManager.tick();
        // 模块可能在tick里terminate，此时不应再推进阶段
        if (state != State.RUNNING) return;
        boolean stageFlowAlive;
        insideStageTick = true;
        try {
            stageFlowAlive = standardStageManager.tick(this);
        } finally {
            insideStageTick = false;
        }
        if (endDeferred) {
            // 阶段回调里terminate过：manager此刻已脱离busy，补完reset及之后的清理
            flushDeferredEnd();
            return;
        }
        if (!stageFlowAlive) {
            // 阶段表全部走完（含jumpTo后无后续）：自动终止
            doEnd();
        }
    }

    private void end() {
        if (state != State.RUNNING) return;
        state = State.TERMINATED;
        if (insideStageTick) {
            // 特殊情况：阶段回调内terminate。abort交给manager排队，本次tick末打断流程照常发生；
            // reset此刻重入会抛异常，连同后续清理一起推迟到manager脱离busy之后。
            // 若已处在manager的中止回调内（如jumpTo触发的onEnd里terminate），重入的abort会抛异常——
            // 流程已在打断中，吞掉即可，清理由flushDeferredEnd补完。
            endDeferred = true;
            try {
                standardStageManager.abort(this);
            } catch (RuntimeException ignored) {
                // 流程已在打断中或已结束，无需重复请求
            }
            return;
        }
        runEndCleanup();
    }

    private void flushDeferredEnd() {
        if (!endDeferred) return;
        endDeferred = false;
        try {
            // abort已生效（manager已finished，幂等no-op）→ reset → disable → onTerminate
            runEndCleanup();
        } catch (RuntimeException cleanupFailure) {
            // 游戏已TERMINATED、ticker已取消，终止清理的失败只上报
            reportGameError(cleanupFailure);
        }
    }

    // 终止清理序列：顺序固定，一步失败不影响后面，最后统一抛出
    private void runEndCleanup() {
        RuntimeException failure = null;
        failure = cleanupFailure(failure, () -> standardStageManager.abort(this));
        failure = cleanupFailure(failure, () -> standardStageManager.reset());
        failure = cleanupFailure(failure, standardModuleManager::disableAllModules);
        failure = cleanupFailure(failure, this::onTerminate);
        if (failure != null) throw failure;
    }

    // ===== ticker驱动 =====

    private void doTick() {
        try {
            tick();
        } catch (Throwable t) {
            // tick 在调度线程上无人值守，异常不能裸抛（否则每 tick 刷一次日志）
            try {
                if (reportGameError(t)) return;
                // fail-fast：强制终止游戏；终止过程的失败同样只上报，不再外抛
                doEnd();
            } catch (Throwable endFailure) {
                reportGameError(endFailure);
            } finally {
                // 阶段回调里terminate且随后又抛异常：延迟清理不能丢
                flushDeferredEnd();
            }
        }
    }

    private void doEnd() {
        // 先停驱动源，再终止游戏，保证 end() 抛出时任务也不会残留
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        end();
    }

    /**
     * 上报运行期异常。钩子自身失败时降级为日志并按fail-fast处理
     * @return true 表示钩子要求游戏继续运行
     */
    private boolean reportGameError(Throwable error) {
        try {
            return onGameError(error);
        } catch (Throwable hookFailure) {
            // 钩子自身失败同样不能让异常回到调度线程，降级为日志并按默认策略处理
            plugin.getLogger().log(Level.SEVERE, "onGameError() method threw an exception.", hookFailure);
            return false;
        }
    }

    // ===== 钩子 =====

    /**
     * 构建阶段表：key为阶段索引（身份，不是数组下标），由框架包装成 StandardGameStageManager。
     */
    protected abstract Map<Integer, ? extends StageRunner> buildGameStages();

    /**
     * 供游戏重写。返回本局内置装配的玩家管理器，受保护不可卸载。
     * <p>默认返回标准实现 {@link StandardPlayerManagerModule}。玩法需要自定义玩家子类时，
     * 返回继承 {@link HkPlayerManagerModule} 并覆写 {@code createHkPlayer} 的管理器。
     * <p>在 init() 里调用，早于 onInitialize()。需要引用时可在覆写里存入自己的字段。
     */
    protected HkPlayerManagerModule createBuiltinPlayerManager() {
        return new StandardPlayerManagerModule();
    }

    protected void onInitialize() {
    }

    protected void onStart() {
    }

    protected void onTerminate() {
    }

    /**
     * 默认错误策略：记录日志并fail-fast
     */
    protected boolean onGameError(Throwable error) {
        plugin.getLogger().log(Level.SEVERE, "Runtime error in mini-game " + getClass().getName(), error);
        return false;
    }

    // ===== 内部 =====

    private StandardGameStageManager requireStageManager() {
        if (standardStageManager == null) {
            throw new IllegalStateException("game is not initialized; call launch() first");
        }
        return standardStageManager;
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
