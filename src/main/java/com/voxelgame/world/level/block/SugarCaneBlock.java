package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class SugarCaneBlock extends PlantBlock {

    SugarCaneBlock() {
        super(20, "Sugar Cane", Texture.TILE_SUGAR_CANE);
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        int baseY = y - 1;
        Block below = fromId(world.getBlock(x, baseY, z));
        if (below == SUGAR_CANE) {
            return true;
        }
        if (below != GRASS && below != DIRT && below != SAND) {
            return false;
        }
        byte water = WATER.getId();
        return world.getBlock(x - 1, baseY, z) == water || world.getBlock(x + 1, baseY, z) == water
                || world.getBlock(x, baseY, z - 1) == water || world.getBlock(x, baseY, z + 1) == water;
    }
}
