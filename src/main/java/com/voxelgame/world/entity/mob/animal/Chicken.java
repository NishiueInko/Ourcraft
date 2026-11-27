package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.PassiveMob;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.World;

import java.util.concurrent.ThreadLocalRandom;

public final class Chicken extends PassiveMob {

    private static final float GLIDE_SPEED = -1.7f;

    private static final float EGG_MIN_SECONDS = 300f;
    private static final float EGG_MAX_SECONDS = 600f;

    private float eggTimer = randomEggDelay();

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
        if (!isBaby() && isAlive()) {
            eggTimer -= dt;
            if (eggTimer <= 0f) {
                eggTimer = randomEggDelay();
                world.spawnDroppedItem(new ItemEntity(x(), y() + 0.25f, z(), Item.EGG));
                playSound(world, MobSoundEvent.AMBIENT);
            }
        }
    }

    private static float randomEggDelay() {
        return ThreadLocalRandom.current().nextFloat(EGG_MIN_SECONDS, EGG_MAX_SECONDS);
    }

    public void setEggTimerForTest(float seconds) {
        eggTimer = seconds;
    }

    public float eggTimer() {
        return eggTimer;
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
