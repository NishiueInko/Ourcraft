package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.item.Item;

public final class WoolBlock extends SolidBlock {

    private static final float HARDNESS = 0.8f;

    WoolBlock(int id, String displayName, int tileIndex, float[] iconColor) {
        super((byte) id, displayName, HARDNESS, tileIndex, iconColor);
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.OPAQUE;
    }

    public Item getDropItem() {
        return Item.of(this);
    }
}
