package com.voxelgame.entity;

import com.voxelgame.engine.Texture;

public class OakLeavesBlock extends Block {

    public OakLeavesBlock() {
        super(
                (byte) 6,
                "Oak Leaves",
                0.30f,
                true,
                false,
                false,
                new float[]{0.20f, 0.52f, 0.15f}
        );
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_OAK_LEAVES;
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
