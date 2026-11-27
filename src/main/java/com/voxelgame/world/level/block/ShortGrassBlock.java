package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class ShortGrassBlock extends PlantBlock {

    ShortGrassBlock() {
        super(14, "Short Grass", Texture.TILE_SHORT_GRASS);
    }

    @Override
    public boolean isReplaceable(int state) {
        return true;
    }
}
