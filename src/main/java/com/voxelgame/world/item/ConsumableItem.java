package com.voxelgame.world.item;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;
import com.voxelgame.world.level.block.Block;

public abstract class ConsumableItem extends Item {

    protected ConsumableItem(int id, String displayName, int maxStackSize, String textureName,
                             int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, Block.AIR, textureName, atlasTileIndex, false, fallbackRgb);
    }

    @Override
    public float getUseDurationSeconds() {
        return ItemUseHandler.CONSUME_DURATION_SECONDS;
    }

    public abstract AudioManager.Effect getConsumeTickSound();

    public abstract AudioManager.Effect getConsumeFinishSound();

    public float getConsumeFinishGain() {
        return 0.45f;
    }

    @Override
    public final void onConsumeComplete(World world, Player player) {
        applyConsumeEffect(world, player);
        AudioManager audio = world != null ? world.getAudio() : null;
        if (audio != null) {
            audio.playEffect(getConsumeFinishSound(), getConsumeFinishGain());
        }
    }

    protected abstract void applyConsumeEffect(World world, Player player);
}
