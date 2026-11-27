package com.voxelgame.world.item;

import com.voxelgame.world.level.block.Block;

public final class SpearItem extends Item {

    SpearItem(int id, String displayName, int maxStackSize, String textureName,
              int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, Block.AIR, textureName, atlasTileIndex, false, fallbackRgb);
    }

    @Override
    public UseAction getUseAction() {
        return UseAction.SPEAR;
    }

    @Override
    public boolean slowsPlayerWhileUsing() {
        return false;
    }

    @Override
    public float getMeleeReach() {
        return ItemUseHandler.SPEAR_JAB_REACH;
    }

    @Override
    public float getMeleeDamage() {
        return ItemUseHandler.SPEAR_JAB_DAMAGE;
    }

    @Override
    public float getMeleeCooldown() {
        return ItemUseHandler.SPEAR_JAB_COOLDOWN;
    }
}
