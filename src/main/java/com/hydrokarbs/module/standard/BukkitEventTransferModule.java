package com.hydrokarbs.module.standard;

import com.hydrokarbs.event.HkBukkitForwardedCancellableEvent;
import com.hydrokarbs.event.HkBukkitForwardedEvent;
import com.hydrokarbs.event.builtin.HkBlockBreakEvent;
import com.hydrokarbs.event.builtin.HkBlockPlaceEvent;
import com.hydrokarbs.event.builtin.HkPlayerDeathEvent;
import com.hydrokarbs.event.builtin.HkPlayerInteractEvent;
import com.hydrokarbs.event.builtin.HkPlayerJoinEvent;
import com.hydrokarbs.event.builtin.HkPlayerMoveEvent;
import com.hydrokarbs.event.builtin.HkPlayerQuitEvent;
import com.hydrokarbs.event.builtin.HkPlayerRespawnEvent;
import com.hydrokarbs.game.MiniGame;
import com.hydrokarbs.module.StandardGameModule;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Bukkit 事件转发模块：监听常见 Bukkit 事件，包装成 Hk 事件发布到 {@link EventBusModule}。
 * <p>Hk 事件只持有原始 Bukkit 事件（{@link HkBukkitForwardedEvent#getRawEvent()}），不逐个拷贝其数据；
 * 按可否取消分别继承 {@link HkBukkitForwardedEvent} / {@link HkBukkitForwardedCancellableEvent}，
 * 本模块按此基类重载转发方法（编译期决定走哪个）。
 * <p>监听器随模块启停注册/注销，事件只在游戏运行期间流入总线；
 * 总线被单独禁用的期间发布被其静默忽略（见 GreenrobotEventBusModule 的契约）。
 * <p>启用要求事件总线模块已安装，缺失时抛 {@link IllegalStateException}（fail-fast，游戏启动失败）。
 * <p>可取消事件双向同步：已被取消的 Bukkit 事件不再转发（ignoreCancelled）；
 * 转发后若 Hk 事件被总线监听器取消，取消状态写回它持有的原 Bukkit 事件。
 */
public class BukkitEventTransferModule extends StandardGameModule implements Listener {

    private final Plugin plugin;
    private EventBusModule eventBusModule;

    public BukkitEventTransferModule(@NotNull Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin arg cannot be null");
    }


    @Override
    public final void onEnable(MiniGame game) {
        this.eventBusModule = game.getModuleManager().getModuleFirst(EventBusModule.class);
        if (this.eventBusModule == null) {
            // 总线是游戏的内置模块，正常装配下不会缺失；缺失即装配错误，fail-fast
            throw new IllegalStateException("EventBusModule is not installed; BukkitEventTransferModule requires an event bus");
        }
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public final void onDisable(MiniGame game) {
        // 先注销监听再清引用：注销之后不会有事件进入本模块的处理器
        HandlerList.unregisterAll(this);
        this.eventBusModule = null;
    }

    // ===== 转发 =====

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        forward(new HkPlayerJoinEvent(event));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        forward(new HkPlayerQuitEvent(event));
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        forward(new HkPlayerRespawnEvent(event));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        forward(new HkPlayerDeathEvent(event));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        forward(new HkPlayerMoveEvent(event));
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        forward(new HkPlayerInteractEvent(event));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        forward(new HkBlockBreakEvent(event));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        forward(new HkBlockPlaceEvent(event));
    }

    // ===== 转发方式：按 Hk 事件的基类重载 =====

    // 不可取消的 Hk 事件：直接发布
    private void forward(HkBukkitForwardedEvent<?> hkEvent) {
        eventBusModule.publishEvent(hkEvent);
    }

    // 可取消的 Hk 事件：发布后回写取消状态，被总线监听器取消时同步取消它持有的原 Bukkit 事件
    private void forward(HkBukkitForwardedCancellableEvent<?> hkEvent) {
        eventBusModule.publishEvent(hkEvent);
        if (hkEvent.isCancelled()) ((Cancellable) hkEvent.getRawEvent()).setCancelled(true);
    }
}
