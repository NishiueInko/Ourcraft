package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class IceBlock extends Block {

    IceBlock() {
        super((byte) 23, "Ice", 0.75f, true, false, false, new float[]{0.56f, 0.76f, 0.95f});
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_ICE;
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.TRANSLUCENT;
    }

    @Override
    public float getFriction() {
        return 0.98f;
    }

    @Override
    public Block getBreakReplacement(World world, int x, int y, int z) {
        Block below = fromId(world.getBlock(x, y - 1, z));
        return below == WATER || below.getCollisionBounds(world.getBlockState(x, y - 1, z)) != null
                ? WATER : AIR;
    }

    @Override
    public void onBreak(World world, int x, int y, int z) {
    }
}
