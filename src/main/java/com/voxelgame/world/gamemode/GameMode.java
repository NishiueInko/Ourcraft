package com.voxelgame.world.gamemode;

import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;

public abstract class GameMode {

    private final String id;

    private final String displayName;

    private final String toastLabel;

    protected GameMode(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
        this.toastLabel = "MODE: " + displayName;
    }

    public final String getId() {
        return id;
    }

    public final String getDisplayName() {
        return displayName;
    }

    public final String getToastLabel() {
        return toastLabel;
    }

    public abstract boolean canFly();

    public abstract boolean canUseTerrainTools();

    public abstract boolean isInvulnerable();

    public abstract boolean consumesItems();

    public abstract boolean breaksInstantly();

    public abstract boolean canBreakBlock(Block block);

    public abstract boolean dropsBlockItems();

    public abstract boolean showsSurvivalHud();

    public abstract boolean isTargetableByMobs();

    public abstract boolean usesCreativeInventory();

    public abstract void onEnter(Player player);

    public abstract GameMode toggle();

    @Override
    public String toString() {
        return displayName;
    }
}
