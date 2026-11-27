package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

public class LavaBlock extends LiquidBlock {

    public LavaBlock() {
        super(
                (byte) 8,
                "Lava",
                Texture.TILE_LAVA,
                new float[]{0.92f, 0.42f, 0.10f}
        );
    }
}
