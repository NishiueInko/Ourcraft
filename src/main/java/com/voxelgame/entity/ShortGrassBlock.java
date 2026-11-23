package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

final class ShortGrassBlock extends PlantBlock {

    ShortGrassBlock() {
        super(14, "Short Grass", Texture.TILE_SHORT_GRASS);
    }

    @Override
    public boolean isReplaceable(int state) {
        return true;
    }
}
