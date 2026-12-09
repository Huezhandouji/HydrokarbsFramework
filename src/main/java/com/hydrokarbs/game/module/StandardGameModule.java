package com.hydrokarbs.game.module;

import com.hydrokarbs.game.MiniGame;
import org.jetbrains.annotations.ApiStatus;

public abstract class StandardGameModule implements GameModule {

    private boolean enabled;

    @Override
    @ApiStatus.Internal
    public final void install() {
        onInstall();
    }

    @Override
    @ApiStatus.Internal
    public final void enable(MiniGame game) {
        if (enabled) return;
        onEnable(game);
        this.enabled = true;
    }

    @ApiStatus.Internal
    public final void tick(MiniGame game) {
        onTick(game);
    }

    @Override
    @ApiStatus.Internal
    public final void disable(MiniGame game) {
        if (!enabled) return;
        onDisable(game);
        this.enabled = false;
    }

    @Override
    @ApiStatus.Internal
    public final void uninstall() {
        onUninstall();
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public void onInstall() {}

    public void onEnable(MiniGame game) {}

    public void onTick(MiniGame game) {}

    public void onDisable(MiniGame game) {}

    public void onUninstall() {}


}
