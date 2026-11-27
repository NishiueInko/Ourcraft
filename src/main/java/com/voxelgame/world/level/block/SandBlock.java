package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;

final class SandBlock extends GravityBlock {

    SandBlock() {
        super((byte) 9, "Sand", 0.75f, Texture.TILE_SAND, new float[]{0.85f, 0.78f, 0.52f});
    }
}
