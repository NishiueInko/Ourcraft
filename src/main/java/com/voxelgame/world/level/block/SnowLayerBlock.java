package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

final class SnowLayerBlock extends Block {

    private static final Bounds[] LAYER_BOUNDS = createLayerBounds();

    SnowLayerBlock() {
        super((byte) 21, "Snow Layer", 0.25f, true, false, false, new float[]{0.94f, 0.96f, 1.0f});
    }

    private static Bounds[] createLayerBounds() {
        Bounds[] bounds = new Bounds[8];
        for (int state = 0; state < bounds.length; state++) {
            bounds[state] = new Bounds(0, 0, 0, 1, (state + 1) * 0.125f, 1);
        }
        return bounds;
    }

    @Override
    public int getTileIndex(Face face) {
        return Texture.TILE_SNOW;
    }

    @Override
    public GeometryType getGeometryType() {
        return GeometryType.SNOW_LAYER;
    }

    @Override
    public int normalizeState(int state) {
        return Math.max(0, Math.min(7, state));
    }

    @Override
    public Bounds getSelectionBounds(int state) {
        return LAYER_BOUNDS[normalizeState(state)];
    }

    @Override
    public Bounds getCollisionBounds(int state) {
        int layer = normalizeState(state);
        return layer == 0 ? null : layer == 7 ? FULL_BOUNDS : LAYER_BOUNDS[layer - 1];
    }

    @Override
    public boolean isReplaceable(int state) {
        return state == 0;
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        Block below = fromId(world.getBlock(x, y - 1, z));
        return below.getGeometryType() == GeometryType.FULL_CUBE && below.isSolid();
    }
}
