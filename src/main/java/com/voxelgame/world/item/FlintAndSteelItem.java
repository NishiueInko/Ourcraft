package com.voxelgame.world.item;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

public final class FlintAndSteelItem extends ToolItem {

    public static final float IGNITE_DURATION_SECONDS = 8.0f;

    FlintAndSteelItem(int id, String displayName, int maxStackSize, String textureName,
                      int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
    }

    @Override
    public boolean onInteractMob(World world, Player player, MobEntity target) {
        if (target == null || !target.isAlive() || player == null || !player.isAlive()) {
            return false;
        }
        target.ignite(IGNITE_DURATION_SECONDS);
        AudioManager audio = world != null ? world.getAudio() : null;
        if (audio != null) {
            audio.playEffect(AudioManager.Effect.CLICK, 0.45f);
        }
        return true;
    }
}
