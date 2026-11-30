package com.hydrokarbs.module;

import com.hydrokarbs.game.IMiniGame;
import org.jetbrains.annotations.ApiStatus;

public abstract class StandardGameModule implements IGameModule{

    private boolean enabled;

    @Override
    @ApiStatus.Internal
    public final void install() {
        onInstall();
    }

    @Override
    @ApiStatus.Internal
    public final void enable(IMiniGame game) {
        if (enabled) return;
        onEnable(game);
        this.enabled = true;
    }

    @Override
    @ApiStatus.Internal
    public final void tick(IMiniGame game) {
        onTick(game);
    }

    @Override
    @ApiStatus.Internal
    public final void disable(IMiniGame game) {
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

    public void onEnable(IMiniGame game) {}

    public void onTick(IMiniGame game) {}

    public void onDisable(IMiniGame game) {}

    public void onUninstall() {}


}
