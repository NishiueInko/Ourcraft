package com.voxelgame.world.item;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;

public final class PotionItem extends ConsumableItem {

    private final boolean clearsEffects;

    private final Item returnContainer;

    PotionItem(int id, String displayName, int maxStackSize, String textureName,
            int atlasTileIndex, int fallbackRgb, boolean clearsEffects, Item returnContainer) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
        this.clearsEffects = clearsEffects;
        this.returnContainer = returnContainer;
    }

    public Item getReturnContainer() {
        return returnContainer;
    }

    @Override
    public UseAction getUseAction() {
        return UseAction.DRINK;
    }

    @Override
    public AudioManager.Effect getConsumeTickSound() {
        return AudioManager.Effect.DRINK;
    }

    @Override
    public AudioManager.Effect getConsumeFinishSound() {
        return AudioManager.Effect.DRINK;
    }

    @Override
    public float getConsumeFinishGain() {
        return 0.50f;
    }

    @Override
    protected void applyConsumeEffect(World world, Player player) {
        if (player == null) {
            return;
        }
        Hotbar hotbar = player.getHotbar();
        if (clearsEffects) {
            player.clearStatusEffects();
            if (hotbar != null && player.getGameMode().consumesItems()) {
                int selectedSlot = hotbar.getSelectedSlot();
                hotbar.consumeSelectedItemStack();
                if (returnContainer != null) {
                    if (hotbar.getSlotCount(selectedSlot) == 0) {
                        hotbar.setSlot(selectedSlot, returnContainer, 1);
                    } else if (!hotbar.addItem(returnContainer, 1) && world != null) {
                        Vector3 pos = player.getPosition();
                        world.spawnDroppedItem(new ItemEntity(pos.x, pos.y + 1.0f, pos.z, returnContainer));
                    }
                }
            }
            return;
        }
        player.consumePotion(this);
    }
}
