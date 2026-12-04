package com.hydrokarbs.module.standard;

import com.hydrokarbs.event.builtin.HkPlayerAttemptJoinGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerEvent;
import com.hydrokarbs.event.builtin.HkPlayerJoinEvent;
import com.hydrokarbs.event.builtin.HkPlayerLeaveGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerPostJoinGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerPreJoinGameEvent;
import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.module.StandardGameModule;
import com.hydrokarbs.player.HkManagedPlayer;
import lombok.val;
import org.bukkit.entity.Player;
import org.greenrobot.eventbus.Subscribe;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 玩家管理器模块基类：托管玩家的名册、加入/退出流程与玩家事件路由。
 * <p>加入流程（{@link #joinPlayer}）：发布可取消的 {@link HkPlayerAttemptJoinGameEvent}（默认放行，取消即拒绝），
 * 通过后经 {@link #createHkPlayer(Player)} 创建托管实例，依次发布 Pre（已建未入册）与 Post（已入册）事件。
 * 退出流程（{@link #leavePlayer(HkManagedPlayer)}）：发布不可取消的 {@link HkPlayerLeaveGameEvent}
 * （触发时仍在名册），事件返回后移出并终结实例。
 * <p>事件路由：启用时向游戏的 {@link EventBusModule}（内置模块，必有）登记自身作唯一桥接，
 * 路由范围是名册内玩家的全部 HkPlayerEvent 与本管理器发出的 Attempt/Pre 事件（多管理器并存时
 * 靠事件上的 source 区分归属）；名册外玩家的事件不路由，业务要监听全局事件直接用总线原生监听。
 * <p>离线冲刷依赖 {@link HkPlayerJoinEvent} 到达总线（即装配了 BukkitEventTransferModule 的常规工程）。
 * <p>游戏 reset / terminate 触发模块禁用时静默清名册：逐个终结托管实例，不发 Leave 事件——
 * 此时总线很可能已停用（builtin 总线先于本模块禁用，发布会被静默丢弃）；
 * 子类要做逐玩家业务清理可覆写 onDisable，在 super 之前遍历名册。
 * <p>本类不直接构造托管实例：标准实现见 {@link StandardPlayerManagerModule}，
 * 玩法可继承本类并覆写 {@link #createHkPlayer(Player)} 让自定义玩家子类进入名册。
 */
public abstract class HkPlayerManagerModule extends StandardGameModule {

    // 所属游戏：首次启用时捕获（供 isBelongs 查询），模块实例终身归属一个游戏，不随启停清除
    private MiniGame game;

    // 事件总线：onEnable 时解析并登记桥接，onDisable 时注销并释放
    private EventBusModule eventBus;

    // 名册：UUID 直查，LinkedHashMap 保持加入顺序
    private final Map<UUID, HkManagedPlayer> roster = new LinkedHashMap<>();

    // 管理器级订阅：(事件类型 → consumer 列表)，登记不受启停影响，顺序即注册顺序
    private final Map<Class<? extends HkPlayerEvent>, List<Consumer<? extends HkPlayerEvent>>> handlers = new LinkedHashMap<>();

    // ===== 加入 / 退出 =====

    /**
     * 将玩家加入名册并走完整加入流程：Attempt（可取消，默认放行）→ 创建实例 → Pre → 入册 → Post。
     * <p>返回 true 当且仅当本次调用完成了加入：玩家已在名册或 Attempt 被取消时返回 false，
     * 且不发布任何后续事件。
     * <p>模块未启用时抛 {@link IllegalStateException}；工厂返回 null 或产出不属于本管理器的实例
     * 时同样 fail-fast，工厂抛出的异常原样外抛。
     */
    public boolean joinPlayer(@NotNull Player rawPlayer) {
        requireEnabled();
        Objects.requireNonNull(rawPlayer, "rawPlayer");
        if (findPlayer(rawPlayer) != null) return false;

        val attempt = new HkPlayerAttemptJoinGameEvent(this, rawPlayer);
        eventBus.publishEvent(attempt);
        if (attempt.isCancelled()) return false;

        val player = createHkPlayer(rawPlayer);
        if (player == null) {
            throw new IllegalStateException("createHkPlayer() returned null: " + rawPlayer.getUniqueId());
        }
        if (!player.isBelongs(this)) {
            throw new IllegalStateException("created player does not belong to this manager: " + rawPlayer.getUniqueId());
        }

        eventBus.publishEvent(new HkPlayerPreJoinGameEvent(this, rawPlayer, player));
        roster.put(player.getUniqueId(), player);
        eventBus.publishEvent(new HkPlayerPostJoinGameEvent(this, rawPlayer, player));
        return true;
    }

    /**
     * 将托管玩家移出名册：发布不可取消的 LeaveGameEvent（触发时仍在名册），
     * 事件返回后移除并终结实例。离线安全——按实例操作，不依赖 Bukkit 的 Player 引用。
     * <p>返回 true 当且仅当该实例原在名册中；名册外实例（含模块禁用后的清册）返回 false。
     */
    public boolean leavePlayer(@NotNull HkManagedPlayer player) {
        Objects.requireNonNull(player, "player");
        // 按实例精确匹配：同 UUID 的其他实例视为名册外
        if (roster.get(player.getUniqueId()) != player) return false;
        // 名册非空即模块在启用中；守卫防御将来清册时序变化
        requireEnabled();

        eventBus.publishEvent(new HkPlayerLeaveGameEvent(this, player.getRawPlayer(), player));
        roster.remove(player.getUniqueId());
        player.discard();
        return true;
    }

    /**
     * 按 Bukkit 玩家移出名册：等价于 {@code leavePlayer(findPlayer(rawPlayer))}。
     * <p>按 UUID 匹配，调用方持有的 Player 引用来自历史会话也能正确解析；未被管理时返回 false。
     */
    public boolean leavePlayer(@NotNull Player rawPlayer) {
        Objects.requireNonNull(rawPlayer, "rawPlayer");
        val player = findPlayer(rawPlayer);
        return player != null && leavePlayer(player);
    }

    // ===== 查询与归属 =====

    /**
     * 按 Bukkit 玩家查找名册中的托管实例（UUID 匹配）；未被管理时返回 null。
     */
    @Nullable
    public HkManagedPlayer findPlayer(@NotNull Player rawPlayer) {
        Objects.requireNonNull(rawPlayer, "rawPlayer");
        return roster.get(rawPlayer.getUniqueId());
    }

    /**
     * 名册快照（不可变，顺序即加入顺序）
     */
    @NotNull
    public List<HkManagedPlayer> getManagedPlayers() {
        return List.copyOf(roster.values());
    }

    /**
     * 本管理器是否属于指定游戏。游戏引用在首次启用时捕获：启用前恒为 false。
     */
    public boolean isBelongs(@Nullable MiniGame game) {
        return game != null && game == this.game;
    }

    // ===== 管理器级订阅 =====

    /**
     * 订阅名册内玩家的某类事件：路由到本管理器的、类型匹配的每个事件都会执行 consumer；
     * 本管理器发出的加入流程事件（Attempt/Pre）同样派发给匹配的订阅。
     * <p>任何时间可调用，不受模块启停影响（与 {@link GreenrobotEventBusModule} 的监听器登记簿同语义）；
     * 重复登记同一 (类型, consumer) 对为空操作；模块卸载时登记簿清空。
     */
    public <E extends HkPlayerEvent> void registerHkPlayerEventHandler(@NotNull Class<E> eventType, @NotNull Consumer<E> handler) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(handler, "handler");
        // 成对去重：同一 (类型, consumer) 重复登记为空操作
        val registered = handlersOf(eventType);
        if (!registered.contains(handler)) registered.add(handler);
    }

    /**
     * 注销 {@link #registerHkPlayerEventHandler} 登记的订阅：未登记时为空操作。
     */
    public <E extends HkPlayerEvent> void unregisterHkPlayerEventHandler(@NotNull Class<E> eventType, @NotNull Consumer<E> handler) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(handler, "handler");
        handlersOf(eventType).remove(handler);
    }

    // ===== 桥接与路由 =====

    /**
     * 事件总线桥接（框架内部机制）：订阅一切 HkPlayerEvent 并路由，业务代码不应直接调用。
     * <p>路由顺序：玩家重新进服时先冲刷离线排队操作（先恢复状态再通知反应），
     * 再派发实例订阅，最后派发管理器级订阅；
     * consumer 异常逐个捕获、不影响其余执行，聚合后外抛（由总线默认策略记录日志，不中断发布方）。
     */
    @ApiStatus.Internal
    @Subscribe
    public void onBusPlayerEvent(@NotNull HkPlayerEvent event) {
        val rawPlayer = event.getRawPlayer();
        val managed = rawPlayer == null ? null : findPlayer(rawPlayer);

        // 玩家重新进服：先冲刷离线期间排队的操作，再派发订阅
        if (managed != null && event instanceof HkPlayerJoinEvent) {
            managed.flushPendingOperations();
        }

        RuntimeException failure = null;
        if (managed != null) {
            try {
                managed.dispatchEvent(event);
            } catch (RuntimeException e) {
                failure = e;
            }
        }
        // 名册内玩家的全部事件 + 本管理器发出的加入流程事件（Attempt/Pre，玩家尚未入册）
        if (managed != null || isOwnJoinFlowEvent(event)) {
            try {
                dispatchToHandlers(event);
            } catch (RuntimeException e) {
                failure = aggregateFailure(failure, e);
            }
        }
        if (failure != null) throw failure;
    }

    // 本管理器发出的加入流程事件（Attempt/Pre）：玩家未入册，靠事件上的 source 判别归属
    private boolean isOwnJoinFlowEvent(@NotNull HkPlayerEvent event) {
        if (event instanceof HkPlayerAttemptJoinGameEvent attempt) return attempt.getSource() == this;
        if (event instanceof HkPlayerPreJoinGameEvent pre) return pre.getSource() == this;
        return false;
    }

    // 管理器级订阅派发：快照遍历（派发中注册/注销的自下个事件起生效），类型按 isInstance 匹配
    private void dispatchToHandlers(@NotNull HkPlayerEvent event) {
        RuntimeException failure = null;
        for (val entry : List.copyOf(handlers.entrySet())) {
            for (val handler : List.copyOf(entry.getValue())) {
                try {
                    acceptHandler(entry.getKey(), handler, event);
                } catch (RuntimeException e) {
                    failure = aggregateFailure(failure, e);
                }
            }
        }
        if (failure != null) throw failure;
    }

    // (类型, consumer) 成对登记，isInstance 已保证 cast 安全
    @SuppressWarnings("unchecked")
    private static <E extends HkPlayerEvent> void acceptHandler(@NotNull Class<E> eventType, @NotNull Consumer<? extends HkPlayerEvent> handler, @NotNull HkPlayerEvent event) {
        if (eventType.isInstance(event)) {
            ((Consumer<E>) handler).accept(eventType.cast(event));
        }
    }

    // ===== 生命周期 =====

    @Override
    public void onEnable(MiniGame game) {
        // 首次启用捕获游戏引用；模块实例终身归属一个游戏，不随启停清除
        if (this.game == null) this.game = game;
        // 总线是游戏的内置模块，正常装配下不会缺失；缺失即装配错误，fail-fast
        val bus = game.getModuleManager().getModuleFirst(EventBusModule.class);
        if (bus == null) {
            throw new IllegalStateException("EventBusModule is not installed; HkPlayerManagerModule requires an event bus");
        }
        this.eventBus = bus;
        bus.registerListener(this);
    }

    @Override
    public void onDisable(MiniGame game) {
        // 先注销桥接：清册期间不再有事件路由进来
        if (eventBus != null) {
            eventBus.unregisterListener(this);
            eventBus = null;
        }
        sweepRoster();
    }

    @Override
    public void onUninstall() {
        // 名册已在 onDisable 清空，此处清空订阅登记簿
        handlers.clear();
    }

    // 静默清名册：逐个终结托管实例（排队操作与订阅随实例一起废弃），不走 LeaveGameEvent
    private void sweepRoster() {
        for (val player : roster.values()) {
            player.discard();
        }
        roster.clear();
    }

    // ===== 工厂钩子 =====

    /**
     * 创建托管玩家实例：在 Attempt 通过后、Pre 发布前调用，玩家此刻在线。
     * <p>返回的实例应以此管理器构造（isBelongs 校验不通过时 fail-fast）。
     * 玩法继承本管理器覆写此方法，即可让自定义玩家子类进入名册；
     * 直接构造基类实例的标准实现见 {@link StandardPlayerManagerModule}。
     */
    @NotNull
    protected abstract HkManagedPlayer createHkPlayer(@NotNull Player rawPlayer);

    // ===== 内部 =====

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("player manager module is not enabled");
        }
    }

    // 按类型取登记列表（无则建），顺序即注册顺序
    @SuppressWarnings("unchecked")
    private <E extends HkPlayerEvent> List<Consumer<E>> handlersOf(@NotNull Class<E> eventType) {
        return (List<Consumer<E>>) (List<?>) handlers.computeIfAbsent(eventType, ig -> new ArrayList<>());
    }

    // 一步失败不影响后面的派发，最后统一外抛（首个异常，其余 suppressed）
    @Nullable
    private static RuntimeException aggregateFailure(@Nullable RuntimeException failure, @NotNull RuntimeException e) {
        if (failure == null) return e;
        failure.addSuppressed(e);
        return failure;
    }
}
