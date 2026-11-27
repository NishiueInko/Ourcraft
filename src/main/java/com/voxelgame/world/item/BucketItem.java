package com.voxelgame.world.item;

public final class BucketItem extends ToolItem {

    BucketItem(int id, String displayName, int maxStackSize, String textureName,
               int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, textureName, atlasTileIndex, fallbackRgb);
    }
}
