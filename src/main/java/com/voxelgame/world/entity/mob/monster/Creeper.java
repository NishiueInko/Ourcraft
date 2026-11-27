package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.HostileMob;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;

public final class Creeper extends HostileMob {
    private static final float WALK_SPEED = 2.5f;
    private static final float DETECT_RANGE_SQUARED = 16f * 16f;
    private static final float PRIME_RANGE_SQUARED = 3f * 3f;
    private static final float CANCEL_RANGE_SQUARED = 7f * 7f;
    private static final double FUSE_SECONDS = 1.5d;
    private static final float BLAST_RADIUS = 3f;
    private static final float BLAST_DAMAGE = 43f;

    private final Vector3 targetCenter = new Vector3();
    private LivingEntity fuseTarget;
    private double fuseSeconds;

    public Creeper(float x, float y, float z) {
        super(MobType.CREEPER, x, y, z, 0f, 0, false);
        setMoveSpeed(WALK_SPEED);
        MobGoals.addDefaults(goals(), type(), false);
    }

    @Override
    protected void updateGoals(World world, float dt) {
        if (fuseTarget != null) {
            if (distanceSquared(fuseTarget) <= CANCEL_RANGE_SQUARED) {
                tickFuse(world, dt);
                return;
            }
            fuseTarget = null;
            fuseSeconds = 0d;
            mobVisualState().setFuseProgress(0f);
        }
        LivingEntity target = target();
        float distance = distanceSquared(target);
        if (distance > DETECT_RANGE_SQUARED) {
            Player player = world.getPlayer();
            distance = distanceSquared(player);
            target = distance <= DETECT_RANGE_SQUARED ? player : null;
            setTarget(target);
        }
        if (target == null) {
            super.updateGoals(world, dt);
            return;
        }
        goals().stopAll(world, this);
        if (distance <= PRIME_RANGE_SQUARED) {
            fuseTarget = target;
            playSound(world, MobSoundEvent.CREEPER_PRIMED);
            tickFuse(world, dt);
        } else {
            lookAt(targetCenter.x, targetCenter.y, targetCenter.z);
            moveToward(world, targetCenter.x, targetCenter.y - target.getHeight() * 0.5f, targetCenter.z, 1f);
        }
    }

    private void tickFuse(World world, float dt) {
        stopMoving();
        lookAt(targetCenter.x, targetCenter.y, targetCenter.z);
        fuseSeconds += dt;
        mobVisualState().setFuseProgress((float) (fuseSeconds / FUSE_SECONDS));
        if (fuseSeconds >= FUSE_SECONDS) {
            playSound(world, MobSoundEvent.EXPLODE);
            world.explode(this, x(), y() + getHeight() * 0.5f, z(), BLAST_RADIUS, BLAST_DAMAGE);
            discard();
        }
    }

    private float distanceSquared(LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive()) {
            return Float.POSITIVE_INFINITY;
        }
        candidate.copyCenterPosition(targetCenter);
        return targetCenter.dst2(x(), y() + getHeight() * 0.5f, z());
    }

    @Override
    public void playSound(World world, MobSoundEvent event) {
        if (event != MobSoundEvent.AMBIENT) {
            super.playSound(world, event);
        }
    }
}
