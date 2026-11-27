package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class CactusBlock extends Block {

    private static final Bounds CACTUS_BOUNDS = new Bounds(0.0625f, 0, 0.0625f, 0.9375f, 1, 0.9375f);

    CactusBlock() {
        super((byte) 12, "Cactus", 0.6f, true, false, false, new float[]{0.30f, 0.53f, 0.24f});
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case TOP -> Texture.TILE_CACTUS_TOP;
            case BOTTOM -> Texture.TILE_CACTUS_BOTTOM;
            default -> Texture.TILE_CACTUS_SIDE;
        };
    }

    @Override
    public GeometryType getGeometryType() {
        return GeometryType.CACTUS;
    }

    @Override
    public Bounds getCollisionBounds(int state) {
        return CACTUS_BOUNDS;
    }

    @Override
    public Bounds getSelectionBounds(int state) {
        return CACTUS_BOUNDS;
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        Block below = fromId(world.getBlock(x, y - 1, z));
        return (below == SAND || below == CACTUS)
                && isClear(world, x - 1, y, z) && isClear(world, x + 1, y, z)
                && isClear(world, x, y, z - 1) && isClear(world, x, y, z + 1);
    }

    private boolean isClear(World world, int x, int y, int z) {
        Block side = fromId(world.getBlock(x, y, z));
        return side != LAVA && side.getCollisionBounds(world.getBlockState(x, y, z)) == null;
    }
}
