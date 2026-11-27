package com.voxelgame.world.level.block;

import com.voxelgame.world.level.World;

public abstract class LiquidBlock extends Block {

    private final int tileIndex;

    protected LiquidBlock(byte id, String displayName, int tileIndex, float[] iconColor) {
        super(id, displayName, -1.0f, false, true, false, iconColor);
        this.tileIndex = tileIndex;
    }

    @Override
    public int getTileIndex(Face face) {
        return tileIndex;
    }

    @Override
    public void onBreak(World world, int x, int y, int z) {
        // Không rơi vật phẩm khi tương tác đào trên chất lỏng
    }

    @Override
    public int normalizeState(int state) {
        return Math.max(0, Math.min(7, state));
    }

    @Override
    public float getTopHeight(World world, int wx, int wy, int wz) {
        if (world != null && world.getBlock(wx, wy + 1, wz) == Block.AIR.getId()) {
            int level = normalizeState(world.getBlockState(wx, wy, wz));
            if (level == 0) {
                return 0.88f;
            }
            return Math.max(0.125f, 0.88f - level * 0.105f);
        }
        return 1.0f;
    }
}
