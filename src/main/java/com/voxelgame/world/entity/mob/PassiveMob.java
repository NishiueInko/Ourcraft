package com.voxelgame.world.entity.mob;

public abstract class PassiveMob extends MobEntity {

    protected PassiveMob(MobType type, float x, float y, float z) {
        super(type, x, y, z);
    }

    protected PassiveMob(MobType type, float x, float y, float z, float armor, int seatCount,
                         boolean installDefaultGoals) {
        super(type, x, y, z, armor, seatCount, installDefaultGoals);
    }
}
