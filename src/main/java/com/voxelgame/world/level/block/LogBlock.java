package com.voxelgame.world.level.block;

public abstract class LogBlock extends SolidBlock {

    private final int topBottomTile;

    private final int sideTile;

    protected LogBlock(byte id, String displayName, float hardness,
                       int topBottomTile, int sideTile, float[] iconColor) {
        super(id, displayName, hardness, iconColor);
        this.topBottomTile = topBottomTile;
        this.sideTile = sideTile;
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case TOP, BOTTOM -> topBottomTile;
            case NORTH, SOUTH, EAST, WEST -> sideTile;
        };
    }
}
