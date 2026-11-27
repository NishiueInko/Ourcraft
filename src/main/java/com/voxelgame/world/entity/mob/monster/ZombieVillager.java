package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.world.entity.mob.MobType;

public final class ZombieVillager extends Zombie {

    public ZombieVillager(float x, float y, float z) {
        this(x, y, z, rollsBaby());
    }

    public ZombieVillager(float x, float y, float z, boolean baby) {
        super(MobType.ZOMBIE_VILLAGER, x, y, z, baby);
    }
}
