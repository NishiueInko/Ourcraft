package com.voxelgame.world.level.block;

import com.voxelgame.world.level.LeafDecaySystem;

public abstract class LeavesBlock extends Block {

    private final int tileIndex;

    protected LeavesBlock(byte id, String displayName, float hardness, int tileIndex, float[] iconColor) {
        super(id, displayName, hardness, true, false, false, iconColor);
        this.tileIndex = tileIndex;
    }

    @Override
    public int getTileIndex(Face face) {
        return tileIndex;
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.CUTOUT;
    }

    @Override
    public int normalizeState(int state) {
        return state & LeafDecaySystem.PERSISTENT_LEAF_STATE;
    }
}
