package com.voxelgame.entity.mob;

public final class ZombieVillager extends Zombie {

    public ZombieVillager(float x, float y, float z) {
        this(x, y, z, rollsBaby());
    }

    public ZombieVillager(float x, float y, float z, boolean baby) {
        super(MobType.ZOMBIE_VILLAGER, x, y, z, baby);
    }
}
