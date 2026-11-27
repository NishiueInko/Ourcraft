package com.voxelgame.world.item;

import com.voxelgame.world.level.block.Block;

public abstract class ToolItem extends Item {

    protected ToolItem(int id, String displayName, int maxStackSize, String textureName,
                       int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, Block.AIR, textureName, atlasTileIndex, false, fallbackRgb);
    }
}
