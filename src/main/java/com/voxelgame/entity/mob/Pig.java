package com.voxelgame.entity.mob;

public final class Pig extends MobEntity {

    public Pig(float x, float y, float z) {
        super(MobType.PIG, x, y, z);
        setMoveSpeed(2.5f);
    }
}
