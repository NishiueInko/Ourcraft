package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;

public final class DecorativeChestBlock extends SolidBlock {

    private static final byte ID = 26;

    private static final float HARDNESS = 2.5f;

    DecorativeChestBlock() {
        super(ID, "Decorative Chest", HARDNESS,
                new float[]{0.21f, 0.43f, 0.40f});
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case SOUTH -> Texture.TILE_CHEST_FRONT;
            case TOP -> Texture.TILE_CHEST_TOP;
            case NORTH, EAST, WEST, BOTTOM -> Texture.TILE_CHEST_SIDE;
        };
    }
}
