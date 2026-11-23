package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

final class SpruceLogBlock extends Block {

    SpruceLogBlock() {
        super((byte) 24, "Spruce Log", 3.0f, true, false, true, new float[]{0.39f, 0.27f, 0.16f});
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case TOP -> Texture.TILE_SPRUCE_LOG_TOP;
            case BOTTOM -> Texture.TILE_SPRUCE_LOG_TOP;
            default -> Texture.TILE_SPRUCE_WOOD;
        };
    }
}
