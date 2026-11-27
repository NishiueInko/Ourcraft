package com.voxelgame.world.entity.mob;

public abstract class HostileMob extends MobEntity {

    protected HostileMob(MobType type, float x, float y, float z) {
        super(type, x, y, z);
    }

    protected HostileMob(MobType type, float x, float y, float z, float armor, int seatCount,
                         boolean installDefaultGoals) {
        super(type, x, y, z, armor, seatCount, installDefaultGoals);
    }

    protected HostileMob(MobType type, float x, float y, float z, float armor, int seatCount,
                         boolean installDefaultGoals, float dimensionsScale) {
        super(type, x, y, z, armor, seatCount, installDefaultGoals, dimensionsScale);
    }
}
