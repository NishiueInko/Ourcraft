package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

final class SnowBlock extends Block {

    SnowBlock() {
        super((byte) 22, "Snow Block", 0.35f, true, false, true, new float[]{0.94f, 0.96f, 1.0f});
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_SNOW;
    }
}
