package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class SnowBlock extends SolidBlock {

    SnowBlock() {
        super((byte) 22, "Snow Block", 0.35f, Texture.TILE_SNOW, new float[]{0.94f, 0.96f, 1.0f});
    }
}
