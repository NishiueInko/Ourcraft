package com.voxelgame.entity.mob;

import java.util.concurrent.ThreadLocalRandom;

public final class Donkey extends MountableMob {

    public Donkey(float x, float y, float z) {
        super(MobType.DONKEY, x, y, z, 1, 1f, 7.5f, 2.1f, false, true,
                Horse.randomHealth(ThreadLocalRandom.current()));
    }
}
