package com.voxelgame.world.entity.mob;

import java.util.random.RandomGenerator;

public abstract class EquineMob extends MountableMob {

    private static final int EQUINE_SEAT_COUNT = 1;
    private static final float EQUINE_STEP_HEIGHT = 1f;

    protected EquineMob(MobType type, float x, float y, float z,
                        float moveSpeed, float jumpHeight, float maxHealth) {
        super(type, x, y, z, EQUINE_SEAT_COUNT, EQUINE_STEP_HEIGHT, moveSpeed, jumpHeight, false, true, maxHealth);
    }

    protected static int randomHealth(RandomGenerator random) {
        return 15 + random.nextInt(8) + random.nextInt(9);
    }
}
