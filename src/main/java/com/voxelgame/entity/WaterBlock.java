package com.voxelgame.entity;

import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

public class WaterBlock extends Block {

    public WaterBlock() {
        super(
                (byte) 7,
                "Water",
                -1.0f,
                false,
                true,
                false,
                new float[]{0.20f, 0.45f, 0.88f}
        );
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_WATER;
    }

    @Override
    public void onBreak(World world, int x, int y, int z) {
        // Chất lỏng không thể bị đập vỡ bằng tay không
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
