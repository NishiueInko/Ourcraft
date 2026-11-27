package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobAttitude;
import com.voxelgame.world.entity.mob.MobSpawner;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.NeutralMob;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

public final class Spider extends NeutralMob {
    private static final float WALK_SPEED = 3f;
    private static final float TARGET_RANGE = 16f;
    private static final float LEAP_MIN_DISTANCE_SQUARED = 2f * 2f;
    private static final float LEAP_MAX_DISTANCE_SQUARED = 4f * 4f;
    private static final float LEAP_HORIZONTAL_SPEED = 5.1f;
    private static final float LEAP_VERTICAL_SPEED = 6.7f;
    private static final float LEAP_RECOVERY_SECONDS = 1.4f;

    private final Vector3 targetCenter = new Vector3();
    private final Vector3 wallRayOrigin = new Vector3();
    private final Vector3 wallRayDirection = new Vector3();
    private final Raycast.HitResult wallHit = Raycast.HitResult.miss();
    private boolean dark;
    private double nextLeap;

    public Spider(float x, float y, float z) {
        super(MobType.SPIDER, x, y, z, 0f, 1, false);
        setMoveSpeed(WALK_SPEED);
        MobGoals.addDefaults(goals(), type(), false);
        goals().add(new MobGoals.MeleeAttackGoal(4, 1f, 2f, 0.85f, 1f, TARGET_RANGE));
    }

    @Override
    public MobAttitude attitude() {
        return dark ? MobAttitude.HOSTILE : MobAttitude.NEUTRAL;
    }

    @Override
    protected void updateGoals(World world, float dt) {
        dark = MobSpawner.isNightDark(world.worldTime())
                || world.hasWeatherRoof(MathUtils.floor(x()), y() + getHeight(), MathUtils.floor(z()));
        LivingEntity current = target();
        if (!dark && angerTimer() <= 0f) {
            current = null;
        } else if (!inRange(current) && dark) {
            LivingEntity player = world.getPlayer();
            current = inRange(player) ? player : null;
        }
        setTarget(current);
        super.updateGoals(world, dt);
        if (!inWater() && inRange(current)) {
            attackMovement(world);
        }
    }

    private void attackMovement(World world) {
        float dx = targetCenter.x - x();
        float dy = targetCenter.y - (y() + getHeight() * 0.5f);
        float dz = targetCenter.z - z();
        float horizontal = dx * dx + dz * dz;
        if (!(horizontal > 0.001f)) {
            return;
        }
        float distanceSquared = horizontal + dy * dy;
        if (hasWallAhead(world, dx, dz)) {
            steerTowardWall(targetCenter.x, targetCenter.z);
        } else if (onGround && ageSeconds() >= nextLeap && distanceSquared >= LEAP_MIN_DISTANCE_SQUARED
                && distanceSquared <= LEAP_MAX_DISTANCE_SQUARED) {
            float speed = LEAP_HORIZONTAL_SPEED / (float) Math.sqrt(horizontal);
            nextLeap = ageSeconds() + LEAP_RECOVERY_SECONDS;
            queueLeap(dx * speed, LEAP_VERTICAL_SPEED, dz * speed);
        }
    }

    private boolean hasWallAhead(World world, float dx, float dz) {
        wallRayOrigin.set(x(), y() + getHeight() * 0.55f, z());
        wallRayDirection.set(dx, 0f, dz);
        return Raycast.castOccluder(world, wallRayOrigin, wallRayDirection, getHalfWidth() + 0.55f, wallHit).isHit();
    }

    @Override
    protected boolean climbWall(World world, Block wall) {
        return !inWater() && wall.isSolid() && wall != Block.CACTUS;
    }

    private boolean inRange(LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive()) {
            return false;
        }
        candidate.copyCenterPosition(targetCenter);
        return targetCenter.dst2(x(), y() + getHeight() * 0.5f, z()) <= TARGET_RANGE * TARGET_RANGE;
    }
}
