package com.voxelgame.world.item;

import com.voxelgame.client.render.Camera;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

public final class GoatHornItem extends ToolItem {

    GoatHornItem(int id, String displayName, int maxStackSize, String textureName,
                 int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
    }

    @Override
    public boolean onInstantUse(World world, Player player, Camera camera, ItemUseHandler handler) {
        if (world == null || player == null || !player.isAlive()) {
            return false;
        }
        handler.triggerGoatHorn(world);
        return true;
    }
}
