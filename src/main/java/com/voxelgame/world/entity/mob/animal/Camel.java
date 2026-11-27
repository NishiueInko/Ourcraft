package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobAttitude;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.MountableMob;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public class Camel extends MountableMob {

    private static final float SITTING_HEIGHT = 0.945f;
    private static final float STANDING_SEAT_HEIGHT = 1.91f;

    private static final float WALK_SPEED = 4f;
    private static final float SPRINT_SPEED = 6.8f;
    private static final float STEP_HEIGHT = 1.5f;

    private static final float DASH_COOLDOWN = 2.75f;
    private static final float DASH_DURATION = 0.55f;
    private static final float DASH_HORIZONTAL_SPEED = 21f;
    private static final float DASH_VERTICAL_SPEED = 7.55f;

    private static final float CACTUS_HEAL = 2f;
    private static final float TEMPT_RANGE = 10f;

    private final Vector3 feederPosition = new Vector3();
    private double nextRest;
    private double restUntil;
    private double dashReadyAt;
    private boolean sitting;

    public Camel(float x, float y, float z) {
        this(MobType.CAMEL, x, y, z);
    }

    protected Camel(MobType type, float x, float y, float z) {
        super(type, x, y, z, 2, STEP_HEIGHT, WALK_SPEED, 1f, type == MobType.CAMEL, false);
        setMaxSafeFall(maxSafeFall() + 4f);
        scheduleRest();
        goals().add(new MobGoals.FloatInWaterGoal(0));
        goals().add(new MobGoals.PanicGoal(2));
        goals().add(new MobGoals.TemptFollowGoal(5, Block.CACTUS, TEMPT_RANGE, 0.85f));
        goals().add(new MobGoals.WanderGoal(6, 9, 0.7f));
        goals().add(new MobGoals.LookAtPlayerGoal(7, 8f));
        goals().add(new MobGoals.RandomLookAroundGoal(8));
    }

    @Override
    public boolean onInteract(World world, Player player, Item heldItem) {
        if (!isAlive() || player == null || !player.isAlive() || attitude() != MobAttitude.PASSIVE) {
            return false;
        }
        Hotbar hotbar = player.getHotbar();
        if (hotbar != null && getHealth() < getMaxHealth() && hotbar.getSelectedBlock() == Block.CACTUS
                && hotbar.getSelectedCount() > 0) {
            hotbar.consumeSelectedItem();
            heal(CACTUS_HEAL);
            tryStand(world);
            return true;
        }
        return super.onInteract(world, player, heldItem);
    }

    @Override
    protected boolean canPlayerMount(World world, Player player) {
        return attitude() == MobAttitude.PASSIVE && super.canPlayerMount(world, player) && tryStand(world);
    }

    @Override
    protected void onPlayerMounted(World world, Player player, int seat) {
        tame();
        scheduleRest();
    }

    @Override
    protected float seatHeight(int seat) {
        return STANDING_SEAT_HEIGHT + getHeight() - type().height();
    }

    @Override
    protected float seatForwardOffset(int seat) {
        return seat == 0 ? 0.45f : -0.55f;
    }

    @Override
    protected float riddenSpeed(boolean sprint) {
        return sprint ? SPRINT_SPEED : WALK_SPEED;
    }

    @Override
    protected boolean canRiderDrive(World world) {
        return attitude() == MobAttitude.PASSIVE && tryStand(world);
    }

    @Override
    public boolean isDashMount() {
        return true;
    }

    @Override
    public float dashCooldownRemaining() {
        return Math.max(0f, (float) (dashReadyAt - ageSeconds()));
    }

    @Override
    protected boolean canChargeAbility() {
        return !sitting && ageSeconds() >= dashReadyAt && super.canChargeAbility();
    }

    @Override
    protected void onChargedAction(World world, float charge, float directionX, float directionZ) {
        if (!canChargeAbility() || !navigator().canRise(world, x(), y(), z(), 0.15f)) {
            return;
        }
        if (directionX == 0f && directionZ == 0f) {
            float bodyYaw = mobVisualState().bodyYaw();
            directionX = -MathUtils.sinDeg(bodyYaw);
            directionZ = -MathUtils.cosDeg(bodyYaw);
        }
        float horizontalSpeed = DASH_HORIZONTAL_SPEED * (0.28f + 0.72f * charge);
        float verticalSpeed = DASH_VERTICAL_SPEED * (0.7f + 0.3f * charge);
        float vx = horizontalSpeed * directionX;
        float vz = horizontalSpeed * directionZ;
        queueLeap(vx, verticalSpeed, vz, DASH_DURATION);
        velocity.x = vx;
        velocity.z = vz;
        faceBody(x() + directionX, z() + directionZ);
        dashReadyAt = ageSeconds() + DASH_COOLDOWN;
        playSound(world, MobSoundEvent.CAMEL_DASH);
    }

    @Override
    protected void updateUnridden(World world, float dt) {
        if (attitude() != MobAttitude.PASSIVE) {
            return;
        }
        boolean needsToStand = getPassenger(0) != null || getPassenger(1) != null
                || inWater() || getHurtFlashTimer() > 0f || panicTime() > 0f || isTempted(world.getPlayer());
        if (sitting) {
            if ((!needsToStand && ageSeconds() < restUntil) || !tryStand(world)) {
                stopMoving();
                return;
            }
        } else if (!needsToStand && isOnGround() && ageSeconds() >= nextRest && isOnSand(world)) {
            goals().stopAll(world, this);
            stopMoving();
            height = SITTING_HEIGHT;
            sitting = true;
            restUntil = ageSeconds() + ThreadLocalRandom.current().nextFloat(3f, 6f);
            mobVisualState().setPose(MobVisualState.Pose.SIT, 1f);
            return;
        }
        super.updateUnridden(world, dt);
    }

    private boolean isOnSand(World world) {
        return world.getBlock((int) Math.floor(x()), (int) Math.floor(y() - 0.02f), (int) Math.floor(z()))
                == Block.SAND.getId();
    }

    private boolean isTempted(Player player) {
        if (player == null || !player.isAlive() || player.getHotbar().getSelectedBlock() != Block.CACTUS
                || player.getHotbar().getSelectedCount() <= 0) {
            return false;
        }
        return player.copyPosition(feederPosition).dst2(x(), y(), z()) <= TEMPT_RANGE * TEMPT_RANGE;
    }

    private boolean tryStand(World world) {
        if (!sitting) {
            return true;
        }
        float standingHeight = type().height();
        if (!navigator().canRise(world, x(), y(), z(), standingHeight - height)) {
            return false;
        }
        height = standingHeight;
        sitting = false;
        mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        scheduleRest();
        return true;
    }

    private void scheduleRest() {
        nextRest = ageSeconds() + ThreadLocalRandom.current().nextFloat(8f, 18f);
    }
}
