package com.hydrokarbs.game.module.standard;

import com.hydrokarbs.event.HkPlayerEvent;
import com.hydrokarbs.event.builtin.HkPlayerAttemptJoinGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerJoinEvent;
import com.hydrokarbs.event.builtin.HkPlayerLeaveGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerPostJoinGameEvent;
import com.hydrokarbs.event.builtin.HkPlayerPreJoinGameEvent;
import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.game.module.StandardGameModule;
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
 * 玩家管理器模块：托管玩家的名册、加入/退出流程与玩家事件路由。
 * <p>加入（joinPlayer）：发布可取消的 Attempt 事件，通过后创建托管实例，依次发布 Pre（已建未入册）与 Post（已入册）事件。
 * 退出（leavePlayer）：发布不可取消的 Leave 事件（触发时仍在名册），事件返回后移出并终结实例。
 * <p>事件路由：启用时向游戏的事件总线登记自身作唯一桥接，路由名册内玩家的全部 HkPlayerEvent
 * 与本管理器发出的 Attempt/Pre 事件。名册外玩家的事件不路由。
 * <p>禁用时静默清名册：逐个终结托管实例，不发 Leave 事件（内置总线通常已先一步停用，发了也会被丢弃）。
 * 要做逐玩家业务清理可覆写 onDisable，在 super 之前遍历名册。
 * <p>默认构造 {@link HkManagedPlayer}；要换成自定义玩家子类，继承本类并覆写 {@link #createManagedPlayer(Player)}。
 */
public class HkPlayerManagerModule extends StandardGameModule {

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
     * 将玩家加入名册：Attempt（可取消）→ 创建实例 → Pre → 入册 → Post。
     * <p>玩家已在名册或 Attempt 被取消时返回 false，不再发布后续事件；模块未启用时抛 {@link IllegalStateException}。
     */
    public boolean joinPlayer(@NotNull Player rawPlayer) {
        requireEnabled();
        Objects.requireNonNull(rawPlayer, "rawPlayer");
        if (findPlayer(rawPlayer) != null) return false;

        val attempt = new HkPlayerAttemptJoinGameEvent(this, rawPlayer);
        eventBus.publishEvent(attempt);
        if (attempt.isCancelled()) return false;

        val player = createManagedPlayer(rawPlayer);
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
     * 将托管玩家移出名册：发布不可取消的 LeaveGameEvent（触发时仍在名册），事件返回后移出并终结实例。
     * <p>按实例匹配，玩家离线时也能调用；该实例不在名册中时返回 false。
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
     * 按 Bukkit 玩家移出名册（UUID 匹配），等价于 {@code leavePlayer(findPlayer(rawPlayer))}；未被管理时返回 false。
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
     * 订阅名册内玩家的某类事件：路由到本管理器的、类型匹配的每个事件都会执行 consumer，
     * 本管理器发出的加入流程事件（Attempt/Pre）同样派发。
     * <p>任何时间可调用，不受模块启停影响；重复登记同一 (类型, consumer) 为空操作。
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
     * 事件总线桥接：订阅一切 HkPlayerEvent 并路由，业务代码不应直接调用。
     * <p>路由顺序：玩家重新进服时先冲刷离线排队操作（先恢复状态再通知反应），再派发实例订阅，
     * 最后派发管理器级订阅。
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
     * 创建托管玩家实例，默认直接构造 {@link HkManagedPlayer}。在 Attempt 通过后、Pre 发布前调用，玩家此刻在线。
     * <p>需要自定义玩家子类时覆写，返回的实例须以本管理器构造。
     * <p>如果你使用 {@link HkManagedPlayer} 的派生托管玩家，推荐写几个获取对应托管玩家类型的方便方法。
     */
    @NotNull
    protected HkManagedPlayer createManagedPlayer(@NotNull Player rawPlayer) {
        return new HkManagedPlayer(this, rawPlayer);
    }

    // ===== 内部 =====

    private void requireEnabled() {
        if (!isEnabled()) {
            throw new IllegalStateException("player manager module is not enabled");
        }
    }

    // 按类型取登记列表，不存在则新建，顺序即注册顺序
    @SuppressWarnings("unchecked")
    private <E extends HkPlayerEvent> List<Consumer<E>> handlersOf(@NotNull Class<E> eventType) {
        return (List<Consumer<E>>) (List<?>) handlers.computeIfAbsent(eventType, ig -> new ArrayList<>());
    }

    // 收集异常，用于统一外抛
    private static @Nullable RuntimeException aggregateFailure(@Nullable RuntimeException failure, @NotNull RuntimeException e) {
        if (failure == null) return e;
        failure.addSuppressed(e);
        return failure;
    }
}
