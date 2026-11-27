package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;

public class OakLogBlock extends LogBlock {

    public OakLogBlock() {
        super(
                (byte) 5,
                "Oak Log",
                3.0f,
                Texture.TILE_OAK_LOG_TOP,
                Texture.TILE_OAK_LOG_SIDE,
                new float[]{0.43f, 0.33f, 0.20f}
        );
    }
}
