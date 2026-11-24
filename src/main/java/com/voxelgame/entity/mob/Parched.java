package com.voxelgame.entity.mob;

import com.voxelgame.entity.StatusEffectType;
import com.voxelgame.entity.projectile.ArrowType;

public final class Parched extends Skeleton {

    public Parched(float x, float y, float z) {
        super(MobType.PARCHED, x, y, z, ArrowType.WEAKNESS, 2f, 3.5f);
    }

    @Override
    public boolean isImmuneTo(StatusEffectType type) {
        return type == StatusEffectType.WEAKNESS || super.isImmuneTo(type);
    }
}
