package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.projectile.ArrowType;

public final class Stray extends Skeleton {

    public Stray(float x, float y, float z) {
        super(MobType.STRAY, x, y, z, ArrowType.SLOWNESS, 3f, 2f);
    }
}
