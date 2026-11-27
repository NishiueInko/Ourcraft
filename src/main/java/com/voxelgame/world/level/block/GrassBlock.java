package com.voxelgame.world.level.block;

import com.voxelgame.client.render.Texture;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.level.World;

import java.util.Random;

public class GrassBlock extends SolidBlock {

    public GrassBlock() {
        super(
                (byte) 2,
                "Grass Block",
                0.75f,
                new float[]{0.32f, 0.68f, 0.22f}
        );
    }

    @Override
    public int getTileIndex(Face face) {
        return switch (face) {
            case TOP -> Texture.TILE_GRASS_TOP;
            case BOTTOM -> Texture.TILE_DIRT;
            case NORTH, SOUTH, EAST, WEST -> Texture.TILE_GRASS_SIDE;
        };
    }

    @Override

    public int getTileIndex(Face face, int state, Block above) {
        if (above == SNOW_LAYER || above == SNOW_BLOCK) {
            return switch (face) {
                case TOP -> Texture.TILE_SNOW;
                case BOTTOM -> Texture.TILE_DIRT;
                default -> Texture.TILE_GRASS_SNOW_SIDE;
            };
        }
        return getTileIndex(face);
    }

    @Override

    public void onNeighborChange(World world, int x, int y, int z) {
        if (!canSurvive(world, x, y, z)) {
            world.setBlock(x, y, z, DIRT.getId());
        }
    }

    public void randomTick(World world, int x, int y, int z, Random random) {
        if (!canSurvive(world, x, y, z)) {
            world.setBlock(x, y, z, DIRT.getId());
            return;
        }
        if (world.worldTime().sunY() <= 0.05f || world.hasWeatherRoof(x, y + 2f, z)) {
            return;
        }
        for (int attempt = 0; attempt < 4; attempt++) {
            int targetX = x + random.nextInt(3) - 1;
            int targetY = y + random.nextInt(5) - 3;
            int targetZ = z + random.nextInt(3) - 1;
            if (world.getBlock(targetX, targetY, targetZ) == DIRT.getId()
                    && canSurvive(world, targetX, targetY, targetZ)
                    && !world.hasWeatherRoof(targetX, targetY + 2f, targetZ)) {
                world.setBlock(targetX, targetY, targetZ, GRASS.getId());
            }
        }
    }

    private static boolean canSurvive(World world, int x, int y, int z) {
        Block above = fromId(world.getBlock(x, y + 1, z));
        if (above == SNOW_LAYER) {
            return world.getBlockState(x, y + 1, z) == 0;
        }
        return !above.isLiquid() && !(above.isOpaque() && above.getGeometryType() == GeometryType.FULL_CUBE);
    }

    @Override
    public void onBreak(World world, int x, int y, int z) {
        if (world != null) {
            // Đập vỡ khối cỏ bằng tay không sẽ rơi ra khối Đất (Block.DIRT)
            world.spawnDroppedItem(new ItemEntity(x + 0.5f, y + 0.5f, z + 0.5f, Block.DIRT));
        }
    }
}
