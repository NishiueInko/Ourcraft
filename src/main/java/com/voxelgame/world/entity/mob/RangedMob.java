package com.voxelgame.world.entity.mob;

import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoal;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.monster.Skeleton;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.math.Vector3;

public abstract class RangedMob extends HostileMob {

    private static final float RETAIN_DISTANCE = 2f;

    private static final float MIN_FLIGHT_TIME = 0.075f;

    private final float detectionRangeSquared;
    private final float retentionRangeSquared;
    private final float attackRangeSquared;
    private final float preparationSeconds;
    private final float shotSpeed;
    private final float shotGravity;

    private final Vector3 aimPoint = new Vector3();
    private final Vector3 shotOrigin = new Vector3();
    private final Vector3 displacement = new Vector3();
    private final Raycast.HitResult occluder = Raycast.HitResult.miss();

    private double shotReadyAt;
    private double chargeSince;
    private LivingEntity chargingTarget;

    protected RangedMob(MobType type, float x, float y, float z, float detectionRange, float attackRange,
              float preparationSeconds, float shotSpeed, float shotGravity) {
        super(type, x, y, z, 0f, 0, false);
        detectionRangeSquared = detectionRange * detectionRange;
        float retentionRange = detectionRange + RETAIN_DISTANCE;
        retentionRangeSquared = retentionRange * retentionRange;
        attackRangeSquared = attackRange * attackRange;
        this.preparationSeconds = preparationSeconds;
        this.shotSpeed = shotSpeed;
        this.shotGravity = shotGravity;
        setMoveSpeed(2.5f);
        MobGoals.addDefaults(goals(), type, false);
        goals().add(new RangedAttackGoal());
    }

    @Override
    protected final void updateGoals(World world, float dt) {
        refreshTarget(world);
        super.updateGoals(world, dt);
    }

    @Override
    protected final void updateMounted(World world, float dt) {
        refreshTarget(world);
        LivingEntity target = target();
        if (target != null) {
            updateAttack(world, target, true);
        } else {
            clearAim();
        }
    }

    private void refreshTarget(World world) {
        LivingEntity activeTarget = target();
        if (activeTarget != null && activeTarget.isAlive()
                && distanceSquared(activeTarget) <= retentionRangeSquared) {
            return;
        }
        setTarget(null);
        Player player = world.getPlayer();
        if (player != null && player.isAlive()
                && distanceSquared(player) <= detectionRangeSquared && lineClear(world)) {
            setTarget(player);
        }
    }

    protected final float distanceSquared(LivingEntity target) {
        target.copyCenterPosition(aimPoint);
        float dx = aimPoint.x - x();
        float dy = aimPoint.y - (y() + getHeight() * 0.5f);
        float dz = aimPoint.z - z();
        return dx * dx + dy * dy + dz * dz;
    }

    private boolean lineClear(World world) {
        shotOrigin.set(x(), y() + getHeight() * 0.78f, z());
        displacement.set(aimPoint).sub(shotOrigin);
        float distance = displacement.len();
        return distance <= 0.0001f
                || !Raycast.castOccluder(world, shotOrigin, displacement, distance, occluder).isHit();
    }

    private void updateAttack(World world, LivingEntity target, boolean mounted) {
        float distanceSquared = distanceSquared(target);
        boolean canShoot = distanceSquared <= attackRangeSquared && lineClear(world);
        float targetFeetY = aimPoint.y - target.getHeight() * 0.5f;
        lookAt(aimPoint.x, targetFeetY + target.getHeight() * 0.8f, aimPoint.z);
        if (canShoot) {
            faceBody(aimPoint.x, aimPoint.z);
        }
        if (!mounted) {
            if (canShoot) {
                moveWhileAiming(world, aimPoint.x, aimPoint.z);
            } else {
                moveToward(world, aimPoint.x, targetFeetY, aimPoint.z, 1f);
            }
        }
        if (!canShoot) {
            clearAim();
            return;
        }
        double now = ageSeconds();
        if (chargingTarget != target) {
            chargingTarget = target;
            chargeSince = now;
        }
        float aimProgress = Math.max(0f, Math.min(1f, (float) (now - chargeSince) / preparationSeconds));
        if (now >= shotReadyAt && aimProgress >= 1f) {
            launch(world, target, (float) Math.sqrt(distanceSquared));
            shotReadyAt = now + intervalSeconds(distanceSquared);
            // Cung nhả dây ngay khi phóng tên, rồi bắt đầu kéo đủ 20 tick trước phát kế
            if (this instanceof Skeleton) {
                chargeSince = Math.max(now, shotReadyAt - preparationSeconds);
                aimProgress = 0f;
            } else {
                chargeSince = now;
            }
        }
        applyAimPose(aimProgress);
    }

    private void launch(World world, LivingEntity target, float distance) {
        float horizontalDistance = (float) Math.sqrt(displacement.x * displacement.x + displacement.z * displacement.z);
        float flightTime = Math.max(MIN_FLIGHT_TIME, horizontalDistance / shotSpeed);
        float vx = displacement.x / flightTime;
        float vy = displacement.y / flightTime + shotGravity * flightTime * 0.5f;
        float vz = displacement.z / flightTime;
        fire(world, target, distance, shotOrigin.x, shotOrigin.y, shotOrigin.z, vx, vy, vz);
    }

    private void clearAim() {
        chargingTarget = null;
        mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
    }

    protected void moveWhileAiming(World world, float targetX, float targetZ) {
        stopMoving();
    }

    protected abstract void applyAimPose(float progress);

    protected abstract float intervalSeconds(float distanceSquared);

    protected abstract void fire(World world, LivingEntity target, float distance,
                       float x, float y, float z, float vx, float vy, float vz);

    private final class RangedAttackGoal implements MobGoal {

        @Override
        public int priority() { return 4; }

        @Override
        public int controls() { return MOVE | LOOK; }

        @Override
        public boolean canStart(World world, MobEntity mob) { return target() != null; }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) { return canStart(world, mob); }

        @Override
        public void start(World world, MobEntity mob) {
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            LivingEntity target = target();
            if (target != null) {
                updateAttack(world, target, false);
            }
        }

        @Override
        public void stop(World world, MobEntity mob) {
            stopMoving();
            clearAim();
        }
    }
}
