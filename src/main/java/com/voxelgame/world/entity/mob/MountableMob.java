package com.voxelgame.world.entity.mob;

import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.core.Interactable;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public abstract class MountableMob extends MobEntity implements Interactable {

    public static final int MAX_TEMPER = 100;
    public static final int TEMPER_PER_ATTEMPT = 5;
    private static final float CHARGE_SECONDS = 0.9f;

    private static final float GRAVITY_MAGNITUDE = 26f;
    private static final float SURFACE_EPSILON = 0.001f;

    private static final float DISMOUNT_RISE = 1f;
    private static final float DISMOUNT_DROP = 2f;

    private static final float MIN_WADING_DEPTH = 2f;
    private static final float RIDDEN_WATER_SPEED = 0.4f;

    private final float jumpHeight;

    private final Vector3 dismountProbe = new Vector3();
    private boolean tamed;
    private int temper;
    private float tamingTimeLeft;
    private Player primaryRider;

    private float inputX;
    private float inputZ;
    private boolean sprinting;
    private boolean spaceDown;
    private boolean charging;
    private float charge;
    private float releasedCharge;

    protected MountableMob(MobType type, float x, float y, float z, int seats, float stepHeight,
                           float moveSpeed, float jumpHeight, boolean initiallyTamed) {
        this(type, x, y, z, seats, stepHeight, moveSpeed, jumpHeight, initiallyTamed, true);
    }

    protected MountableMob(MobType type, float x, float y, float z, int seats, float stepHeight,
                           float moveSpeed, float jumpHeight, boolean initiallyTamed, boolean installDefaultGoals) {
        this(type, x, y, z, seats, stepHeight, moveSpeed, jumpHeight, initiallyTamed,
                installDefaultGoals, type.health());
    }

    protected MountableMob(MobType type, float x, float y, float z, int seats, float stepHeight,
                           float moveSpeed, float jumpHeight, boolean initiallyTamed, boolean installDefaultGoals,
                           float maxHealth) {
        super(type, x, y, z, 0f, seats, installDefaultGoals, 1f, maxHealth);
        this.jumpHeight = jumpHeight;
        setMoveSpeed(moveSpeed);
        setStepHeight(stepHeight);
        setDirectStep(true);
        if (initiallyTamed) {
            tame();
        }
    }

    @Override
    public boolean onInteract(World world, Player player, Item heldItem) {
        if (!canPlayerMount(world, player)) {
            return false;
        }
        for (int seat = 0; seat < getSeatCount(); seat++) {
            if (getPassenger(seat) == null && seatClear(world, seat, player, x(), y(), z(), 0f)
                    && player.tryMount(this, seat)) {
                if (seat == 0) {
                    startPrimaryRide(player);
                }
                onPlayerMounted(world, player, seat);
                return true;
            }
        }
        return false;
    }

    protected boolean canPlayerMount(World world, Player player) {
        return isAlive() && !isBaby() && player.isAlive() && player.getMount() == null;
    }

    protected void onPlayerMounted(World world, Player player, int seat) {
    }

    private void startPrimaryRide(Player player) {
        clearRiderInput();
        primaryRider = player;
        tamingTimeLeft = ThreadLocalRandom.current().nextFloat(2.2f, 3.5f);
    }

    public final void updateRiderInput(Player player, float worldX, float worldZ, boolean sprint,
                                       boolean heldSpace, float dt) {
        if (getPassenger(0) != player || !isAlive()) {
            return;
        }
        if (primaryRider != player) {
            startPrimaryRide(player);
        }
        float lengthSquared = worldX * worldX + worldZ * worldZ;
        float divisor = lengthSquared > 1f ? (float) Math.sqrt(lengthSquared) : 1f;
        inputX = worldX / divisor;
        inputZ = worldZ / divisor;
        sprinting = sprint;
        if (heldSpace) {
            if (!spaceDown) {
                charging = tamed && canChargeAbility();
            }
            if (charging && canChargeAbility()) {
                charge = Math.min(1f, charge + Math.max(0f, dt) / CHARGE_SECONDS);
            } else {
                charging = false;
                charge = 0f;
            }
        } else if (spaceDown) {
            releasedCharge = charging ? charge : 0f;
            charging = false;
            charge = 0f;
        }
        spaceDown = heldSpace;
    }

    @Override
    protected final void updateGoals(World world, float dt) {
        dismountInDeepWater(world);
        if (!(getPassenger(0) instanceof Player driver)) {
            if (primaryRider != null) {
                clearRiderInput();
            }
            updateUnridden(world, dt);
            return;
        }
        if (primaryRider != driver) {
            startPrimaryRide(driver);
        }
        goals().stopAll(world, this);
        if (!tamed) {
            updateTaming(world, driver, dt);
            return;
        }
        if (!canRiderDrive(world)) {
            releasedCharge = 0f;
            stopMoving();
            return;
        }
        float speed = riddenSpeed(sprinting);
        steer(inputX, inputZ, speed);
        if (inputX != 0f || inputZ != 0f) {
            faceBody(x() + inputX * 2f, z() + inputZ * 2f);
        }
        if (releasedCharge > 0f && canChargeAbility()) {
            onChargedAction(world, releasedCharge, inputX, inputZ);
        }
        releasedCharge = 0f;
    }

    private boolean hasRider() {
        for (int seat = 0; seat < getSeatCount(); seat++) {
            if (getPassenger(seat) != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public final boolean canFloat() {
        return super.canFloat() && !hasRider();
    }

    @Override
    protected final float waterSpeedMultiplier() {
        return hasRider() ? RIDDEN_WATER_SPEED : super.waterSpeedMultiplier();
    }

    final boolean canWadeInto(World world, float x, float z) {
        return getPassenger(0) instanceof Player
                && world.liquidAt(x, y() - 0.25f, z) == Block.WATER
                && navigator().avoidsHazards(world, x, y(), z);
    }

    private void dismountInDeepWater(World world) {
        float wadingDepth = Math.max(MIN_WADING_DEPTH, type().height());
        if (!inWater() || !hasRider() || world.liquidAt(x(), y() + wadingDepth, z()) != Block.WATER) {
            return;
        }
        for (int seat = 0; seat < getSeatCount(); seat++) {
            LivingEntity rider = getPassenger(seat);
            if (rider instanceof Player player) {
                player.syncMountedPosition();
            } else if (rider != null) {
                copySeatPosition(seat, dismountProbe);
                rider.setPosition(dismountProbe.x, dismountProbe.y, dismountProbe.z);
            }
            if (rider != null) {
                rider.leaveMount();
            }
        }
        clearRiderInput();
        mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
    }

    protected void updateUnridden(World world, float dt) {
        super.updateGoals(world, dt);
    }

    protected boolean canRiderDrive(World world) {
        return true;
    }

    protected float riddenSpeed(boolean sprint) {
        return moveSpeed();
    }

    protected boolean canChargeAbility() {
        return isOnGround() && !inWater();
    }

    protected void onChargedAction(World world, float strength, float directionX, float directionZ) {
        float height = jumpHeight * MathUtils.lerp(0.25f, 1f, strength);
        float vy = (float) Math.sqrt(2f * GRAVITY_MAGNITUDE * height);
        queueLeap(0f, vy, 0f, 0f);
    }

    private void updateTaming(World world, Player driver, float dt) {
        stopMoving();
        if (inWater()) {
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
            return;
        }
        tamingTimeLeft = Math.max(0f, tamingTimeLeft - dt);
        if (tamingTimeLeft > 0f) {
            float rear = MathUtils.clamp((0.4f - tamingTimeLeft) / 0.4f, 0f, 1f);
            mobVisualState().setPose(rear > 0f ? MobVisualState.Pose.REAR : MobVisualState.Pose.IDLE, rear);
            return;
        }
        if (ThreadLocalRandom.current().nextInt(MAX_TEMPER) < temper) {
            tame();
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        } else if (tryDismount(world, driver)) {
            temper = Math.min(MAX_TEMPER, temper + TEMPER_PER_ATTEMPT);
        } else {
            tamingTimeLeft = 0.25f;
        }
    }

    protected final void tame() {
        tamed = true;
        temper = MAX_TEMPER;
        setPersistent(true);
    }

    @Override
    public Vector3 copySeatPosition(int seat, Vector3 out) {
        float yaw = mobVisualState().bodyYaw();
        float forward = seatForwardOffset(seat);
        return out.set(x() - MathUtils.sinDeg(yaw) * forward, y() + seatHeight(seat),
                z() - MathUtils.cosDeg(yaw) * forward);
    }

    protected float seatForwardOffset(int seat) {
        return 0f;
    }

    protected float seatHeight(int seat) {
        return getHeight() * 0.86f;
    }

    private float seatClearanceRadius(int seat, LivingEntity rider) {
        return Math.abs(seatForwardOffset(seat)) + rider.getHalfWidth();
    }

    @Override
    protected final void sweepAttachedTerrainBoxes(World world, int axis, float distance) {
        if (axis == 1 && distance < 0f) {
            return;
        }
        for (int seat = 0; seat < getSeatCount(); seat++) {
            LivingEntity rider = getPassenger(seat);
            if (rider != null) {
                sweepTerrainBox(world, axis, distance, x(), y() + seatHeight(seat), z(),
                        seatClearanceRadius(seat, rider), rider.getHeight());
            }
        }
    }

    public final boolean seatsClear(World world, float x, float y, float z, float lift) {
        for (int seat = 0; seat < getSeatCount(); seat++) {
            LivingEntity rider = getPassenger(seat);
            if (rider != null && !seatClear(world, seat, rider, x, y, z, lift)) {
                return false;
            }
        }
        return true;
    }

    private boolean seatClear(World world, int seat, LivingEntity rider, float x, float y, float z, float lift) {
        float radius = seatClearanceRadius(seat, rider) - CONTACT_EPSILON;
        float left = x - radius;
        float right = x + radius;
        float back = z - radius;
        float front = z + radius;
        float bottom = y + seatHeight(seat) + CONTACT_EPSILON;
        float top = bottom + rider.getHeight() + lift - 2f * CONTACT_EPSILON;
        int minX = MathUtils.floor(left);
        int maxX = MathUtils.floor(right);
        int minY = MathUtils.floor(bottom);
        int maxY = MathUtils.floor(top);
        int minZ = MathUtils.floor(back);
        int maxZ = MathUtils.floor(front);
        if (!world.isInsideWorld(minX, minY, minZ) || !world.isInsideWorld(maxX, maxY, maxZ)) {
            return false;
        }
        for (int blockX = minX; blockX <= maxX; blockX++) {
            for (int blockY = minY; blockY <= maxY; blockY++) {
                for (int blockZ = minZ; blockZ <= maxZ; blockZ++) {
                    Block.Bounds bounds = world.getCollisionBounds(blockX, blockY, blockZ);
                    if (bounds != null && bounds.intersects(blockX, blockY, blockZ, left, bottom, back, right, top, front)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public final boolean tryDismount(World world, Player rider) {
        if (rider.getMount() != this) {
            return false;
        }
        boolean isDriver = getPassenger(0) == rider;
        if (isDriver) {
            charging = false;
            charge = 0f;
            releasedCharge = 0f;
        }
        float spacing = getHalfWidth() + rider.getHalfWidth() + SURFACE_EPSILON;
        float bestDistance = Float.POSITIVE_INFINITY;
        float bestX = 0f;
        float bestY = 0f;
        float bestZ = 0f;
        // Ưu tiên hai bên theo hướng thân khi khoảng cách ngang bằng nhau
        float yaw = mobVisualState().bodyYaw();
        float leftX = MathUtils.cosDeg(yaw);
        float leftZ = -MathUtils.sinDeg(yaw);
        for (int row = -2; row <= 2; row++) {
            for (int col = -2; col <= 2; col++) {
                float dx = col * spacing * leftX + row * spacing * leftZ;
                float dz = col * spacing * leftZ - row * spacing * leftX;
                if (Math.max(Math.abs(dx), Math.abs(dz)) + SURFACE_EPSILON < spacing) {
                    continue;
                }
                float distance = dx * dx + dz * dz + (row == 0 ? 0f : SURFACE_EPSILON);
                if (distance >= bestDistance) {
                    continue;
                }
                float testX = x() + dx;
                float testZ = z() + dz;
                float floor = dismountFloor(world, rider, testX, testZ);
                if (Float.isFinite(floor)) {
                    bestDistance = distance;
                    bestX = testX;
                    bestY = floor;
                    bestZ = testZ;
                }
            }
        }
        if (!Float.isFinite(bestDistance)) {
            return false;
        }
        rider.leaveMount();
        rider.setPosition(bestX, bestY, bestZ);
        if (isDriver) {
            clearRiderInput();
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }
        return true;
    }

    private float dismountFloor(World world, Player rider, float x, float z) {
        int blockX = MathUtils.floor(x);
        int blockZ = MathUtils.floor(z);
        float low = y() - DISMOUNT_DROP;
        float high = y() + DISMOUNT_RISE;
        int minY = Math.max(0, MathUtils.floor(low) - 1);
        int maxY = Math.min(World.WORLD_SIZE_Y - 1, MathUtils.floor(high - SURFACE_EPSILON));
        for (int blockY = maxY; blockY >= minY; blockY--) {
            if (!world.isInsideWorld(blockX, blockY, blockZ)) {
                return Float.NaN;
            }
            byte id = world.getBlock(blockX, blockY, blockZ);
            if (id == Block.AIR.getId() || id == Block.WATER.getId()
                    || id == Block.LAVA.getId() || id == Block.CACTUS.getId()) {
                continue;
            }
            Block.Bounds bounds = world.getCollisionBounds(blockX, blockY, blockZ);
            if (bounds == null || x < blockX + bounds.minX() || x > blockX + bounds.maxX()
                    || z < blockZ + bounds.minZ() || z > blockZ + bounds.maxZ()) {
                continue;
            }
            float top = blockY + bounds.maxY();
            if (top >= low && top <= high && hasDismountRoom(world, rider, x, top, z)) {
                return top;
            }
        }
        return Float.NaN;
    }

    private boolean hasDismountRoom(World world, Player rider, float x, float y, float z) {
        float radius = rider.getHalfWidth() - SURFACE_EPSILON;
        float left = x - radius;
        float right = x + radius;
        float back = z - radius;
        float front = z + radius;
        float bottom = y + SURFACE_EPSILON;
        float top = y + rider.getHeight() - SURFACE_EPSILON;
        int minX = MathUtils.floor(left);
        int maxX = MathUtils.floor(right);
        int minY = MathUtils.floor(bottom);
        int maxY = MathUtils.floor(top);
        int minZ = MathUtils.floor(back);
        int maxZ = MathUtils.floor(front);
        if (!world.isInsideWorld(minX, minY, minZ) || !world.isInsideWorld(maxX, maxY, maxZ)) {
            return false;
        }
        for (int blockX = minX; blockX <= maxX; blockX++) {
            for (int blockY = minY; blockY <= maxY; blockY++) {
                for (int blockZ = minZ; blockZ <= maxZ; blockZ++) {
                    byte id = world.getBlock(blockX, blockY, blockZ);
                    if (id == Block.WATER.getId() || id == Block.LAVA.getId() || id == Block.CACTUS.getId()) {
                        return false;
                    }
                    Block.Bounds bounds = world.getCollisionBounds(blockX, blockY, blockZ);
                    if (bounds != null && bounds.intersects(blockX, blockY, blockZ, left, bottom, back, right, top, front)) {
                        return false;
                    }
                }
            }
        }
        for (int i = 0; i < world.entityCount(); i++) {
            Entity entity = world.entityAt(i);
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity == rider || entity == this) {
                continue;
            }
            entity.copyPosition(dismountProbe);
            float otherRadius = entity.getHalfWidth();
            if (dismountProbe.x - otherRadius < right && dismountProbe.x + otherRadius > left
                    && dismountProbe.z - otherRadius < front && dismountProbe.z + otherRadius > back
                    && dismountProbe.y < top && dismountProbe.y + entity.getHeight() > bottom) {
                return false;
            }
        }
        return true;
    }

    private void clearRiderInput() {
        primaryRider = null;
        inputX = 0f;
        inputZ = 0f;
        sprinting = false;
        spaceDown = false;
        charging = false;
        charge = 0f;
        releasedCharge = 0f;
    }

    public final boolean isTamed() { return tamed; }

    public final int temper() { return temper; }

    public final float jumpHeight() { return jumpHeight; }

    public final float chargeProgress() { return charge; }

    public boolean isDashMount() { return false; }

    public float dashCooldownRemaining() { return 0f; }
}
