package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;

public class DirtBlock extends SolidBlock {

    public DirtBlock() {
        super(
                (byte) 1,
                "Dirt",
                0.75f,
                Texture.TILE_DIRT,
                new float[] { 0.53f, 0.38f, 0.26f });
    }
}
