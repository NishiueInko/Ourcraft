package com.voxelgame.world.entity.mob;

public enum MobCategory {
    MONSTER(70),
    CREATURE(10);

    private final int cap;

    MobCategory(int cap) {
        this.cap = cap;
    }

    public int cap() {
        return cap;
    }
}
