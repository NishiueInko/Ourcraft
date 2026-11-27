package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

final class SpruceLeavesBlock extends Block {

    SpruceLeavesBlock() {
        super((byte) 25, "Spruce Leaves", 0.30f, true, false, false, new float[]{0.26f, 0.48f, 0.28f});
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_SPRUCE_LEAVES;
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.CUTOUT;
    }

    @Override
    public int normalizeState(int state) {
        return state & 1;
    }
}
