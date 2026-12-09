package com.hydrokarbs.game;

import com.hydrokarbs.event.builtin.StageFlowEvent;
import com.hydrokarbs.game.stage.GameStageManager;
import com.hydrokarbs.game.stage.StandardGameStageManager;
import com.hydrokarbs.game.stage.StageRunner;
import com.hydrokarbs.game.module.GameModuleHolder;
import com.hydrokarbs.game.module.StandardModuleManager;
import com.hydrokarbs.game.module.standard.GreenrobotEventBusModule;
import com.hydrokarbs.game.module.standard.HkPlayerManagerModule;

import lombok.val;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * MiniGame 的标准机制实现, bukkit scheduler 驱动
 * <p>持有两个管理器：{@link StandardModuleManager}（模块的安装、启停与内置保护）与
 * {@link StandardGameStageManager}（阶段流转与打断）。{@code getModuleManager()} / {@code getStageManager()}
 * 仅 RUNNING 时返回它们，PENDING / TERMINATED 时返回 null；生命周期钩子内经
 * {@link #moduleManager()} / {@link #stageManager()} 取用，不受状态限制。
 */
@SuppressWarnings("unused")
public abstract class MiniGameBase implements MiniGame {

    private final Plugin plugin;
    private BukkitTask tickerTask;

    private State state = State.PENDING;
    private boolean initialized;

    // init 时建立并一直持有。init 失败则回滚丢弃
    private StandardModuleManager moduleManager;
    private StandardGameStageManager stageManager;

    // 阶段回调内 terminate 的分流标志
    private boolean insideStageTick;
    private boolean endDeferred;

    protected MiniGameBase(@NotNull Plugin plugin) {
        this.plugin = plugin;
    }

    // ===== 钩子 =====

    /**
     * 构建阶段表：key为阶段索引（身份，不是数组下标），由框架包装成 StandardGameStageManager。
     */
    protected abstract Map<Integer, ? extends StageRunner> buildGameStages();

    /**
     * 构建内置玩家管理器，默认是 HkPlayerManagerModule；要用自定义子类时覆写这个钩子。
     */
    protected HkPlayerManagerModule buildPlayerManagerModule() {
        return new HkPlayerManagerModule();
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

    // ===== 钩子取用管理器的入口 =====

    /**
     * 获取本游戏的模块管理器，供生命周期钩子和外部直接取用，以提供灵活性。init 之后即可取用，不受游戏状态限制.
     * <p>（作为对比，供内部构件使用的 {@link #getModuleManager()} 仅 RUNNING 时非 null）
     * @throws IllegalStateException 游戏尚未初始化
     */
    public final StandardModuleManager moduleManager() {
        if (moduleManager == null) {
            throw new IllegalStateException("game is not initialized; call launch() first");
        }
        return moduleManager;
    }

    /**
     * 获取本游戏的阶段管理器，供生命周期钩子和外部直接取用，以提供灵活性。init 之后即可取用，不受游戏状态限制
     * <p>（作为对比，供内部构件使用的 {@link #getStageManager()} 仅 RUNNING 时非 null）
     * @throws IllegalStateException 游戏尚未初始化
     */
    public final StandardGameStageManager stageManager() {
        if (stageManager == null) {
            throw new IllegalStateException("game is not initialized; call launch() first");
        }
        return stageManager;
    }

    // ===== MiniGame 接口 =====

    /**
     * 初始化游戏（若未初始化），启动游戏并注册ticker驱动。
     * <p>本游戏已在驱动时为空操作（不会重复注册ticker）
     * <p>初始化或start的异常原样抛给调用者，此时不会注册ticker，可重试；
     * 初始化失败会回滚本次装入的模块（含内置）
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

    /**
     * {@inheritDoc}
     * <p>RUNNING 时返回游戏持有的模块管理器实例，PENDING / TERMINATED 时返回 null。
     */
    @Override @Nullable
    public final GameModuleHolder getModuleManager() {
        return state == State.RUNNING ? moduleManager : null;
    }

    /**
     * {@inheritDoc}
     * <p>RUNNING 时返回游戏持有的阶段管理器实例，PENDING / TERMINATED 时返回 null。
     */
    @Override @Nullable
    public final GameStageManager getStageManager() {
        return state == State.RUNNING ? stageManager : null;
    }

    // 接口已不再声明，保留给持有具体类型的调用方
    @Override
    public final State getState() {
        return state;
    }

    public final boolean isInitialized() {
        return initialized;
    }

    // ===== 核心生命周期：private，下属构件无法触达 =====

    private void init() {
        if (initialized) return;
        // 管理器随每次初始化尝试新建：失败后整体丢弃，launch 可重试
        stageManager = new StandardGameStageManager(this, buildGameStages());
        moduleManager = new StandardModuleManager(this);
        try {
            // 安装内置事件总线模块
            val eventBus = new GreenrobotEventBusModule();
            moduleManager.installBuiltinModule(eventBus);

            // 向内置事件总线发布stage流转事件
            stageManager.setOnStageFlow((game, from, to) -> {
                val event = new StageFlowEvent(from, to);
                eventBus.publishEvent(event);
                if (event.getOriginalNextStageIndex() != event.getNextStageIndex()) {
                    stageManager.setStageIndex(event.getNextStageIndex());
                }
            });

            // 安装内置玩家管理器（默认实现，玩法可覆写 buildPlayerManagerModule 换成自定义子类）
            moduleManager.installBuiltinModule(buildPlayerManagerModule());

            onInitialize();
            initialized = true;
        } catch (RuntimeException e) {
            // 回滚本次装配（卸载已装入的模块，含内置）；回滚自身的失败不掩盖原始异常
            stageManager = null;
            try {
                moduleManager.uninstallAllModulesForcibly();
            } catch (RuntimeException rollbackFailure) {
                e.addSuppressed(rollbackFailure);
            } finally {
                moduleManager = null;
            }
            throw e;
        }
    }

    private void start() {
        if (!initialized || state == State.RUNNING) return;
        // 先置为RUNNING，onStart和模块的onEnable看到的才是运行中的状态
        State previous = state;
        state = State.RUNNING;
        try {
            onStart();
            moduleManager.enableAllModules();
        } catch (RuntimeException e) {
            state = previous;
            throw e;
        }
    }

    private void tick() {
        if (state != State.RUNNING) return;
        moduleManager.tick();
        // 模块可能在tick里terminate，此时不应再推进阶段
        if (state != State.RUNNING) return;
        boolean stageFlowAlive;
        insideStageTick = true;
        try {
            stageFlowAlive = stageManager.tick();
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
                stageManager.abort();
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
        // 打断仍在进行的stage并复位全部runner，下次launch从头开始
        failure = cleanupFailure(failure, stageManager::reset);
        failure = cleanupFailure(failure, moduleManager::disableAllModules);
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

    // 收集异常，将其作为被抑制的异常收集到主异常中，统一抛出。
    private static RuntimeException cleanupFailure(RuntimeException failure, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException e) {
            if (failure == null) return e;
            failure.addSuppressed(e);
        }
        return failure;
    }

    // ===== Builder =====

    public static Builder builder(@NotNull Plugin plugin) {
        return new Builder(plugin);
    }

    /**
     * 为测试或简单小游戏提供的便捷Builder
     * <p>如果小游戏稍大，你应该直接扩展 {@link MiniGameBase} 并填写钩子，这样可读性会好
     */
    public static final class Builder {

        private final Plugin plugin;
        private Supplier<Map<Integer, StageRunner>> stagesSupplier;
        private Supplier<HkPlayerManagerModule> playerManagerSupplier;
        private Consumer<MiniGameBase> onInitialize;
        private Consumer<MiniGameBase> onStart;
        private Consumer<MiniGameBase> onTerminate;
        private BiPredicate<MiniGameBase, Throwable> onGameError;

        private Builder(@NotNull Plugin plugin) {
            this.plugin = Objects.requireNonNull(plugin, "plugin");
        }

        /**
         * 设置阶段表的构建函数，游戏初始化时调用。必须设置
         */
        public Builder stages(@NotNull Supplier<Map<Integer, StageRunner>> stagesSupplier) {
            this.stagesSupplier = Objects.requireNonNull(stagesSupplier, "stagesSupplier");
            return this;
        }

        /**
         * 设置内置玩家管理器的构建函数，游戏初始化时调用；不设置时用默认的 {@link HkPlayerManagerModule}
         */
        public Builder playerManager(@NotNull Supplier<HkPlayerManagerModule> playerManagerSupplier) {
            this.playerManagerSupplier = Objects.requireNonNull(playerManagerSupplier, "playerManagerSupplier");
            return this;
        }

        public Builder onInitialize(@NotNull Consumer<MiniGameBase> onInitialize) {
            this.onInitialize = Objects.requireNonNull(onInitialize, "onInitialize");
            return this;
        }

        public Builder onStart(@NotNull Consumer<MiniGameBase> onStart) {
            this.onStart = Objects.requireNonNull(onStart, "onStart");
            return this;
        }

        public Builder onTerminate(@NotNull Consumer<MiniGameBase> onTerminate) {
            this.onTerminate = Objects.requireNonNull(onTerminate, "onTerminate");
            return this;
        }

        /**
         * 设置运行期错误策略，lambda 返回 true 表示游戏继续运行；不设置时记录日志并 fail-fast
         */
        public Builder onGameError(@NotNull BiPredicate<MiniGameBase, Throwable> onGameError) {
            this.onGameError = Objects.requireNonNull(onGameError, "onGameError");
            return this;
        }

        /**
         * 构建一个匿名 {@link MiniGameBase} 对象。
         * <p>已将所有钩子重写。lambda将在对应钩子中调用。
         */
        public MiniGameBase build() {
            val stages = Objects.requireNonNull(stagesSupplier, "stages");
            val playerManager = playerManagerSupplier;
            val initialize = onInitialize;
            val start = onStart;
            val terminate = onTerminate;
            val gameError = onGameError;
            return new MiniGameBase(plugin) {
                @Override
                protected Map<Integer, ? extends StageRunner> buildGameStages() {
                    return stages.get();
                }

                @Override
                protected HkPlayerManagerModule buildPlayerManagerModule() {
                    return playerManager != null ? playerManager.get() : super.buildPlayerManagerModule();
                }

                @Override
                protected void onInitialize() {
                    if (initialize != null) initialize.accept(this);
                }

                @Override
                protected void onStart() {
                    if (start != null) start.accept(this);
                }

                @Override
                protected void onTerminate() {
                    if (terminate != null) terminate.accept(this);
                }

                @Override
                protected boolean onGameError(Throwable error) {
                    return gameError != null ? gameError.test(this, error) : super.onGameError(error);
                }
            };
        }

    }
}
