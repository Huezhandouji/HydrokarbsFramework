package com.hydrokarbs.game.module.standard;


import com.hydrokarbs.game.MiniGame;
import lombok.val;
import org.greenrobot.eventbus.EventBus;
import org.jspecify.annotations.NonNull;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 基于 GreenRobot EventBus 的事件总线模块。
 * <p>监听器的登记与注销任何时间可调用，不受模块启停影响。
 * <p>维护一个监听器登记本，在任何时候注册到本模块的监听器将被记录，注销时记录被清除。
 * 监听器将在启用时统一挂到bus，禁用时统一在bus上除名，禁用期间只修改登记本。
 * <p>模块禁用或未挂载期间发布的事件将被静默忽略。
 */
public class GreenrobotEventBusModule extends EventBusModule {

    // 监听器登记簿：去重、保安装顺序；启用时统一注册到bus，禁用时统一注销
    private final Set<Object> listeners = new LinkedHashSet<>();

    private EventBus eventBus;


    @Override
    public void onInstall() {
        this.eventBus = new EventBus();
    }

    @Override
    public void onEnable(MiniGame game) {
        for (val listener : listeners) {
            eventBus.register(listener);
        }
    }

    @Override
    public void onDisable(MiniGame game) {
        for (val listener : listeners) {
            eventBus.unregister(listener);
        }
    }

    @Override
    public void onUninstall() {
        this.eventBus = null;
    }

    /**
     * 登记监听器，任何时间可调用，不受模块启停影响。
     * <p>启用中将立即挂到bus开始收事件，禁用期间只写入登记本，下次启用时统一挂载。
     * <p>重复登记同一对象为空操作。
     */
    @Override
    public void registerListener(@NonNull Object listener) {
        if (!listeners.add(listener)) return;
        if (isBusActive()) eventBus.register(listener);
    }

    /**
     * 注销监听器，任何时间可调用，不受模块启停影响。
     * <p>不在登记簿中为空操作，bus未挂载时将仅修改登记本。
     */
    @Override
    public void unregisterListener(@NonNull Object listener) {
        if (!listeners.remove(listener)) return;
        if (isBusActive()) eventBus.unregister(listener);
    }

    /**
     * 发布事件。模块禁用（或未挂载）期间将会被静默忽略
     */
    @Override
    public void publishEvent(@NonNull Object event) {
        if (!isBusActive()) return;
        eventBus.post(event);
    }

    private boolean isBusActive() {
        return isEnabled() && eventBus != null;
    }
}
