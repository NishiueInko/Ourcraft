package com.voxelgame.world.entity;

public enum DamageSource {
    MELEE(true), ARROW(true), POTION_MAGIC(false), EXPLOSION(true), FALL(false),
    CACTUS(true), LAVA(false), FIRE(false), SUNLIGHT(false), DROWNING(false), WATER(false);

    private final boolean armorApplies;

    DamageSource(boolean armorApplies) {
        this.armorApplies = armorApplies;
    }

    public boolean armorApplies() {
        return armorApplies;
    }
}
