package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

public class WaterBlock extends LiquidBlock {

    public WaterBlock() {
        super(
                (byte) 7,
                "Water",
                Texture.TILE_WATER,
                new float[]{0.20f, 0.45f, 0.88f}
        );
    }
}
