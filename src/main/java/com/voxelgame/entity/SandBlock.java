package com.voxelgame.entity;

import com.voxelgame.engine.Texture;

final class SandBlock extends Block {

    SandBlock() {
        super((byte) 9, "Sand", 0.75f, true, false, true, new float[]{0.85f, 0.78f, 0.52f});
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_SAND;
    }

    @Override
    public boolean isGravityBlock() {
        return true;
    }
}
