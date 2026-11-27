package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;

public class OakLeavesBlock extends LeavesBlock {

    public OakLeavesBlock() {
        super(
                (byte) 6,
                "Oak Leaves",
                0.30f,
                Texture.TILE_OAK_LEAVES,
                new float[]{0.20f, 0.52f, 0.15f}
        );
    }
}
