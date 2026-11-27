package com.voxelgame.world.gamemode;

import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;

public final class SurvivalGameMode extends GameMode {

    public static final SurvivalGameMode INSTANCE = new SurvivalGameMode();

    private SurvivalGameMode() {
        super("survival", "SURVIVAL");
    }

    @Override
    public boolean canFly() {
        return false;
    }

    @Override
    public boolean canUseTerrainTools() {
        return false;
    }

    @Override
    public boolean isInvulnerable() {
        return false;
    }

    @Override
    public boolean consumesItems() {
        return true;
    }

    @Override
    public boolean breaksInstantly() {
        return false;
    }

    @Override
    public boolean canBreakBlock(Block block) {
        return block != null && block.isBreakable();
    }

    @Override
    public boolean dropsBlockItems() {
        return true;
    }

    @Override
    public boolean showsSurvivalHud() {
        return true;
    }

    @Override
    public boolean isTargetableByMobs() {
        return true;
    }

    @Override
    public boolean usesCreativeInventory() {
        return false;
    }

    @Override
    public void onEnter(Player player) {
        if (player != null) {
            player.setFlying(false);
            player.resetTerrainSpeed();
        }
    }

    @Override
    public GameMode toggle() {
        return CreativeGameMode.INSTANCE;
    }
}
