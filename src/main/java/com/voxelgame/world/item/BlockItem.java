package com.voxelgame.world.item;

import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.level.block.Block;

public final class BlockItem extends Item {

    BlockItem(int id, Block block) {
        super(id, block.getDisplayName(), Hotbar.MAX_STACK_SIZE, block, null, -1, false, 0xFFFFFF);
    }

    BlockItem(int id, String displayName, int maxStackSize, Block block, String textureName,
              int atlasTileIndex, boolean cubeItem, int fallbackRgb) {
        super(id, displayName, maxStackSize, block, textureName, atlasTileIndex, cubeItem, fallbackRgb);
    }
}
