package com.voxelgame.world.gamemode;

import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;

public final class CreativeGameMode extends GameMode {

    public static final CreativeGameMode INSTANCE = new CreativeGameMode();

    private CreativeGameMode() {
        super("creative", "CREATIVE");
    }

    @Override
    public boolean canFly() {
        return true;
    }

    @Override
    public boolean canUseTerrainTools() {
        return true;
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public boolean consumesItems() {
        return false;
    }

    @Override
    public boolean breaksInstantly() {
        return true;
    }

    @Override
    public boolean canBreakBlock(Block block) {
        return block != null && block != Block.AIR && !block.isLiquid();
    }

    @Override
    public boolean dropsBlockItems() {
        return false;
    }

    @Override
    public boolean showsSurvivalHud() {
        return false;
    }

    @Override
    public boolean isTargetableByMobs() {
        return false;
    }

    @Override
    public boolean usesCreativeInventory() {
        return true;
    }

    @Override
    public void onEnter(Player player) {
        if (player != null) {
            player.restoreCreativeVitals();
        }
    }

    @Override
    public GameMode toggle() {
        return SurvivalGameMode.INSTANCE;
    }
}
