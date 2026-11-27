package com.voxelgame.entity;

import com.voxelgame.engine.Texture;

public final class WoolBlock extends Block {

    private static final float HARDNESS = 0.8f;

    private final int tileIndex;

    WoolBlock(int id, String displayName, int tileIndex, float[] iconColor) {
        super((byte) id, displayName, HARDNESS, true, false, true, iconColor);
        this.tileIndex = tileIndex;
    }

    @Override
    public int getTileIndex(Face face) {
        return tileIndex;
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.OPAQUE;
    }

    public Item getDropItem() {
        return Item.of(this);
    }
}
