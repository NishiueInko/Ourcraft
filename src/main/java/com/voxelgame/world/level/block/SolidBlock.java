package com.voxelgame.world.level.block;

public abstract class SolidBlock extends Block {

    private final int uniformTile;

    protected SolidBlock(byte id, String displayName, float hardness, int uniformTile, float[] iconColor) {
        super(id, displayName, hardness, true, false, true, iconColor);
        this.uniformTile = uniformTile;
    }

    protected SolidBlock(byte id, String displayName, float hardness, float[] iconColor) {
        this(id, displayName, hardness, 0, iconColor);
    }

    @Override
    public int getTileIndex(Face face) {
        return uniformTile;
    }
}
