package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.world.entity.mob.EquineMob;
import com.voxelgame.world.entity.mob.MobType;

import java.util.concurrent.ThreadLocalRandom;

public final class Donkey extends EquineMob {

    public Donkey(float x, float y, float z) {
        super(MobType.DONKEY, x, y, z, 7.5f, 2.1f, randomHealth(ThreadLocalRandom.current()));
    }
}
