package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

final class GravelBlock extends Block {

    GravelBlock() {
        super((byte) 10, "Gravel", 0.90f, true, false, true, new float[]{0.48f, 0.45f, 0.43f});
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_GRAVEL;
    }

    @Override
    public boolean isGravityBlock() {
        return true;
    }
}
