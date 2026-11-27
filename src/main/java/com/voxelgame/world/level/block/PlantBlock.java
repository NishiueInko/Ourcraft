package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.level.World;

public abstract class PlantBlock extends Block {

    private static final Bounds PLANT_BOUNDS = new Bounds(0.15f, 0, 0.15f, 0.85f, 1, 0.85f);

    private final int tile;

    PlantBlock(int id, String name, int tile) {
        super((byte) id, name, 0.05f, false, false, false, new float[]{0.45f, 0.67f, 0.25f});
        this.tile = tile;
    }

    @Override
    public int getTileIndex(Face face) {
        return tile;
    }

    @Override
    public GeometryType getGeometryType() {
        return GeometryType.CROSS_PLANT;
    }

    @Override
    public RenderLayer getRenderLayer() {
        return RenderLayer.CUTOUT;
    }

    @Override
    public Bounds getSelectionBounds(int state) {
        return PLANT_BOUNDS;
    }

    @Override
    public boolean canPlaceAt(World world, int x, int y, int z) {
        Block below = fromId(world.getBlock(x, y - 1, z));
        return below == GRASS || below == DIRT;
    }
}
