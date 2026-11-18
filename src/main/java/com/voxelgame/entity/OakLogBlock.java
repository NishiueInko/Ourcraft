package com.voxelgame.entity;

import com.voxelgame.engine.Texture;

public class OakLogBlock extends Block {

    public OakLogBlock() {
        super(
                (byte) 5,
                "Oak Log",
                3.0f,
                true,
                false,
                true,
                new float[]{0.43f, 0.33f, 0.20f}
        );
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case TOP, BOTTOM -> Texture.TILE_OAK_LOG_TOP;
            case NORTH, SOUTH, EAST, WEST -> Texture.TILE_OAK_LOG_SIDE;
        };
    }
}
