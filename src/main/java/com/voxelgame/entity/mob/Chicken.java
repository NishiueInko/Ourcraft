package com.voxelgame.entity.mob;

import com.voxelgame.engine.MobVisualState;
import com.voxelgame.engine.World;
import com.voxelgame.entity.DamageSource;
import com.voxelgame.entity.Entity;

public final class Chicken extends MobEntity {

    private static final float GLIDE_SPEED = -1.7f;

    public Chicken(float x, float y, float z) {
        super(MobType.CHICKEN, x, y, z);
        setMoveSpeed(2.5f);
    }

    @Override
    protected void updateLiving(World world, float dt) {
        super.updateLiving(world, dt);
        boolean descending = !isOnGround() && velocity.y < 0f;
        mobVisualState().setPose(descending ? MobVisualState.Pose.FLAP : MobVisualState.Pose.IDLE,
                descending ? 1f : 0f);
    }

    @Override
    protected float terminalFallSpeed() { return GLIDE_SPEED; }

    @Override
    protected boolean ignoresFall() { return true; }

    @Override
    public boolean damage(World world, float amount, DamageSource source, Entity attacker,
                          float knockbackX, float knockbackZ) {
        return source != DamageSource.FALL && super.damage(world, amount, source, attacker, knockbackX, knockbackZ);
    }
}
