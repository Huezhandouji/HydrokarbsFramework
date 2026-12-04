package com.hydrokarbs.player;

import com.hydrokarbs.artifact.ConsumerQueue;
import com.hydrokarbs.event.builtin.HkPlayerEvent;
import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.module.standard.HkPlayerManagerModule;
import lombok.Getter;
import lombok.val;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 被玩家管理器托管的玩家。
 * <p>实例由所属管理器在加入流程中创建并持有；玩家行为既可经
 * {@link #runOnEvent(Consumer)} / {@link #runOnceOnHkPlayerEvent(Consumer)} 组合式挂接，
 * 也可继承本类承载每玩家状态与类型化 API（经管理器的 createHkPlayer 工厂钩子进入名册，
 * 见 HkPlayerManagerModule）。
 * 离线期间的操作经 {@link #runWhenOnline(Consumer)} 排队，玩家重新进服时由所属管理器调用
 * （依赖 {@link com.hydrokarbs.event.builtin.HkPlayerJoinEvent} 到达游戏事件总线，
 * 即装配了 BukkitEventTransferModule 的常规工程）。
 * <p>玩家实例的生命周期仅限一局游戏。由所属管理器在移出名册时终结（{@link #discard()}），
 * 终结后的实例应立即丢弃。
 */
public class HkManagedPlayer {

    // 所属管理器：归属查询与离线冲刷的入口
    private final HkPlayerManagerModule manager;

    // 玩家唯一标识（与 Player#getUniqueId 相同）
    @Getter
    private final UUID uniqueId;

    // 构造时缓存的名字
    @Getter
    private final String name;

    // 离线期排队的操作，玩家重新进服时由管理器冲刷
    private final ConsumerQueue<Player> pendingOperations = new ConsumerQueue<>();

    // 本玩家事件的持久订阅：每个路由到本实例的事件都执行，直至注销或实例终结
    private final List<Consumer<HkPlayerEvent>> eventConsumers = new ArrayList<>();

    // 本玩家事件的一次性订阅：下个事件触发后自移除
    private final List<Consumer<HkPlayerEvent>> onceConsumers = new ArrayList<>();

    // 实例是否已被管理器终结
    private boolean discarded;

    /**
     * 构造托管玩家。通常由所属管理器在加入流程中调用，不应在外部直接构造。
     */
    public HkManagedPlayer(@NotNull HkPlayerManagerModule manager, @NotNull Player rawPlayer) {
        this.manager = Objects.requireNonNull(manager, "manager");
        Objects.requireNonNull(rawPlayer, "rawPlayer");
        this.uniqueId = rawPlayer.getUniqueId();
        this.name = rawPlayer.getName();
    }

    // ===== 身份与在线状态 =====

    /**
     * 获取 Bukkit 玩家实例，按 UUID 实时查询：玩家不在线时返回 null。
     */
    @Nullable
    public Player getRawPlayer() {
        return Bukkit.getPlayer(uniqueId);
    }

    /**
     * 检测玩家是否在线
     */
    public boolean isOnline() {
        val player = getRawPlayer();
        return player != null && player.isOnline();
    }

    /**
     * 查询本实例是否包装了指定 Bukkit 玩家（UUID 相等）
     */
    public boolean isWrapper(@Nullable Player bukkitPlayer) {
        return bukkitPlayer != null && uniqueId.equals(bukkitPlayer.getUniqueId());
    }

    /**
     * 查询本实例是否属于指定玩家管理器
     */
    public boolean isBelongs(@Nullable HkPlayerManagerModule manager) {
        return this.manager == manager;
    }

    /**
     * 查询本实例是否属于指定游戏：从所属管理器查询。
     * <p>管理器在首次启用后持有游戏引用，启用前恒为 false。
     */
    public boolean isBelongs(@Nullable MiniGame game) {
        return this.manager.isBelongs(game);
    }

    // ===== 离线容错 =====

    /**
     * 在玩家在线时执行操作；离线时排队，玩家下次进服时由所属管理器冲刷。
     * <p>冲刷期间（玩家已在线）新排入的操作会立即内联执行，不会滞留队列。
     * <p>实例终结后排队的操作将无人冲刷：此方法在终结后抛出 {@link IllegalStateException}。
     */
    public void runWhenOnline(@NotNull Consumer<Player> operation) {
        requireNotDiscarded();
        Objects.requireNonNull(operation, "operation");
        val player = getRawPlayer();
        if (player != null && player.isOnline()) {
            operation.accept(player);
        } else {
            pendingOperations.add(operation);
        }
    }

    // ===== 事件订阅 =====

    /**
     * 订阅关于本玩家的事件：本实例在名册期间，管理器路由到本实例的每个事件都会执行 consumer。
     * <p>派发中注册的自下个事件起生效；重复登记同一 consumer 为空操作；
     * 实例终结时全部订阅随之清空。跨玩家的订阅见
     * {@link HkPlayerManagerModule#registerHkPlayerEventHandler}。
     */
    public void runOnEvent(@NotNull Consumer<HkPlayerEvent> consumer) {
        requireNotDiscarded();
        Objects.requireNonNull(consumer, "consumer");
        // 重复登记同一 consumer 为空操作
        if (!eventConsumers.contains(consumer)) {
            eventConsumers.add(consumer);
        }
    }

    /**
     * 注销 {@link #runOnEvent(Consumer)} 登记的订阅：未登记时为空操作。
     * <p>一次性订阅（{@link #runOnceOnHkPlayerEvent(Consumer)}）不支持注销，触发一次后自行移除。
     */
    public void unregisterOnEvent(@NotNull Consumer<HkPlayerEvent> consumer) {
        requireNotDiscarded();
        Objects.requireNonNull(consumer, "consumer");
        eventConsumers.remove(consumer);
    }

    /**
     * 订阅本玩家的下个事件。触发一次后自行移除，不支持注销。
     * <p>重复登记同一 consumer 为空操作。常用于"等到某个事件发生再做某事"的一次性挂起逻辑。
     */
    public void runOnceOnHkPlayerEvent(@NotNull Consumer<HkPlayerEvent> consumer) {
        requireNotDiscarded();
        Objects.requireNonNull(consumer, "consumer");
        // 重复登记同一 consumer 为空操作
        if (!onceConsumers.contains(consumer)) {
            onceConsumers.add(consumer);
        }
    }

    // ===== 终结与派发（管理器调用） =====

    /**
     * 终结本实例：清空离线排队操作（不会执行）与全部事件订阅（含一次性订阅）。
     * 由所属管理器在移出名册（leavePlayer / 游戏清册）时调用，终结后的实例应立即丢弃。
     */
    @ApiStatus.Internal
    public final void discard() {
        discarded = true;
        pendingOperations.clear();
        eventConsumers.clear();
        onceConsumers.clear();
    }

    /**
     * 冲刷离线期间排队的操作，玩家重新进服时由所属管理器调用。
     * 玩家此刻不在线时为空操作（排队操作保留，等下次冲刷）。
     */
    @ApiStatus.Internal
    public final void flushPendingOperations() {
        val player = getRawPlayer();
        if (player != null) pendingOperations.consumeAll(player);
    }

    /**
     * 派发路由到本实例的事件：执行持久订阅与一次性订阅，一次性订阅触发后清空。
     * 由所属管理器调用。
     * <p>派发走快照遍历，派发中注册/注销的自下个事件起生效；
     * consumer 的异常逐个捕获、不影响其余执行，最后聚合外抛（首个异常，其余 suppressed）。
     */
    @ApiStatus.Internal
    public final void dispatchEvent(@NotNull HkPlayerEvent event) {
        RuntimeException failure = null;
        for (val consumer : List.copyOf(eventConsumers)) {
            try {
                consumer.accept(event);
            } catch (RuntimeException e) {
                failure = aggregateFailure(failure, e);
            }
        }
        // 一次性订阅先整体取出再执行：执行中注册的新一次性订阅留给下个事件
        val once = List.copyOf(onceConsumers);
        onceConsumers.clear();
        for (val consumer : once) {
            try {
                consumer.accept(event);
            } catch (RuntimeException e) {
                failure = aggregateFailure(failure, e);
            }
        }
        if (failure != null) throw failure;
    }

    // ===== 内部 =====

    // 终结后的实例不再接收排队与订阅（排队的操作将无人冲刷，静默丢失更难排查，fail-fast）
    private void requireNotDiscarded() {
        if (discarded) {
            throw new IllegalStateException("player instance has been discarded: " + name);
        }
    }

    // 统一外抛异常（首个异常，其余 suppressed）
    @Nullable
    private static RuntimeException aggregateFailure(@Nullable RuntimeException failure, @NotNull RuntimeException e) {
        if (failure == null) return e;
        failure.addSuppressed(e);
        return failure;
    }
}
