package com.voxelgame.world.level.block;

public abstract class GravityBlock extends SolidBlock {

    protected GravityBlock(byte id, String displayName, float hardness, int uniformTile, float[] iconColor) {
        super(id, displayName, hardness, uniformTile, iconColor);
    }

    @Override
    public boolean isGravityBlock() {
        return true;
    }
}
