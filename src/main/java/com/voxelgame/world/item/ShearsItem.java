package com.voxelgame.world.item;

import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.block.LeavesBlock;
import com.voxelgame.world.level.block.WoolBlock;

public final class ShearsItem extends ToolItem {

    public static final float MINING_SPEED_MULTIPLIER = 5.0f;

    ShearsItem(int id, String displayName, int maxStackSize, String textureName,
               int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
    }

    @Override
    public float getMiningSpeedMultiplier(Block block) {
        if (block instanceof LeavesBlock || block instanceof WoolBlock) {
            return MINING_SPEED_MULTIPLIER;
        }
        return 1.0f;
    }
}
