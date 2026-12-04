package com.hydrokarbs.module.standard;

import com.hydrokarbs.player.HkManagedPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * 玩家管理器模块的标准实现。工厂直接构造基类 {@link HkManagedPlayer}，
 * 是 StandardAbstractGame 内置装配的默认玩家管理器。
 * <p>玩法需要自定义玩家子类时，改为继承 {@link HkPlayerManagerModule}
 * 并覆写 {@code createHkPlayer}，再经游戏的 {@code createBuiltinPlayerManager} 钩子接入。
 */
public final class StandardPlayerManagerModule extends HkPlayerManagerModule {

    @Override
    @NotNull
    protected HkManagedPlayer createHkPlayer(@NotNull Player rawPlayer) {
        return new HkManagedPlayer(this, rawPlayer);
    }
}
