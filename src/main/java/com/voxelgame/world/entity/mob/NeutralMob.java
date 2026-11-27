package com.voxelgame.world.entity.mob;

public abstract class NeutralMob extends MobEntity {

    protected NeutralMob(MobType type, float x, float y, float z) {
        super(type, x, y, z);
    }

    protected NeutralMob(MobType type, float x, float y, float z, float armor, int seatCount,
                         boolean installDefaultGoals) {
        super(type, x, y, z, armor, seatCount, installDefaultGoals);
    }

    protected NeutralMob(MobType type, float x, float y, float z, float armor, int seatCount,
                         boolean installDefaultGoals, float dimensionsScale) {
        super(type, x, y, z, armor, seatCount, installDefaultGoals, dimensionsScale);
    }
}
