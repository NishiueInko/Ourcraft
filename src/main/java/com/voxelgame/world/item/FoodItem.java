package com.voxelgame.world.item;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

public final class FoodItem extends ConsumableItem {

    private final FoodRegistry.FoodSpec foodSpec;

    FoodItem(int id, String displayName, int maxStackSize, String textureName,
             int atlasTileIndex, int fallbackRgb, FoodRegistry.FoodSpec foodSpec) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
        this.foodSpec = foodSpec;
    }

    public FoodRegistry.FoodSpec getFoodSpec() {
        return foodSpec;
    }

    @Override
    public UseAction getUseAction() {
        return UseAction.EAT;
    }

    @Override
    public boolean canStartContinuousUse(World world, Player player) {
        return player != null && player.getHunger() < player.getMaxHunger();
    }

    @Override
    public AudioManager.Effect getConsumeTickSound() {
        return AudioManager.Effect.EAT;
    }

    @Override
    public AudioManager.Effect getConsumeFinishSound() {
        return AudioManager.Effect.BURP;
    }

    @Override
    protected void applyConsumeEffect(World world, Player player) {
        if (player == null) {
            return;
        }
        Hotbar hotbar = player.getHotbar();
        if (player.consumeFood(this) && hotbar != null && player.getGameMode().consumesItems()) {
            hotbar.consumeSelectedItemStack();
        }
    }
}
