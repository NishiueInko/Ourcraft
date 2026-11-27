package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class DeadBushBlock extends PlantBlock {

    DeadBushBlock() {
        super(13, "Dead Bush", Texture.TILE_DEAD_BUSH);
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        Block below = fromId(world.getBlock(x, y - 1, z));
        return below == SAND || below == DIRT;
    }
}
