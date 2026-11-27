package com.voxelgame.world.entity.mob;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisual;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.core.Interactable;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.ai.MobGoalSelector;
import com.voxelgame.world.entity.mob.ai.SimpleGridNavigator;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.MathUtils;
import java.util.concurrent.ThreadLocalRandom;

public abstract class MobEntity extends LivingEntity implements MobVisual {

    private static final float GRAVITY = -26f;
    private static final float MAX_FALL_SPEED = -40f;
    private static final float WATER_GRAVITY = GRAVITY * 0.25f;
    private static final float WATER_FALL_SPEED = -2.8f;
    private static final float FLOAT_SPEED = 2.5f;

    private static final float JUMP_SPEED = 8.6f;
    private static final float MAX_JUMP_STEP = 1f;

    private static final float NORMAL_SAFE_FALL = 3f;
    private static final float LONG_SAFE_FALL = 8f;

    private static final float NEUTRAL_ANGER_SECONDS = 15f;
    private static final float STEP_SOUND_SPACING = 0.9f;

    private static final float BABY_DIMENSIONS_SCALE = 0.5f;
    private static final float BABY_SCALE = 0.6f;
    private static final float BABY_PITCH = 1.5f;

    private final MobType type;
    private final MobGoalSelector goals = new MobGoalSelector();
    private final SimpleGridNavigator navigator = new SimpleGridNavigator(this);
    private final MobVisualState visual;

    private boolean baby;
    private boolean persistent;
    private boolean autoFloat = true;
    private boolean canFloat = true;
    private boolean inWater;
    private boolean directStep;
    private float stepHeight = MAX_JUMP_STEP;
    private float maxSafeFall;
    private float moveSpeed;
    private float noActionTime;

    private LivingEntity target;
    private Entity lastAttacker;
    private int hurtSequence;
    private float angerTimer;
    private float panicTime;
    private boolean stoppedAfterDeath;
    private boolean lootDropped;

    private float wishX;
    private float wishZ;
    private float pushX;
    private float pushZ;
    private boolean requestJump;
    private boolean requestFloat;

    private boolean wallClimbRequested;
    private boolean climbing;
    private float leapRemaining;
    private float leapX;
    private float leapZ;
    private boolean lookRequested;
    private boolean faceRequested;
    private float faceX;
    private float faceZ;
    private float lookX;
    private float lookY;
    private float lookZ;

    private float bodyYaw;
    private float headYaw;
    private float headPitch;
    private float limbSwing;
    private float limbSwingAmount;
    private double ageSeconds;
    private float stepSoundDistance;
    private float idleSoundTimer;

    public MobEntity(MobType type, float x, float y, float z) {
        this(type, x, y, z, 0);
    }

    protected MobEntity(MobType type, float x, float y, float z, int seatCount) {
        this(type, x, y, z, 0f, seatCount);
    }

    protected MobEntity(MobType type, float x, float y, float z, float armor, int seatCount) {
        this(type, x, y, z, armor, seatCount, true);
    }

    protected MobEntity(MobType type, float x, float y, float z, float armor, int seatCount,
                        boolean installDefaultGoals) {
        this(type, x, y, z, armor, seatCount, installDefaultGoals, 1f);
    }

    protected MobEntity(MobType type, float x, float y, float z, float armor, int seatCount,
                        boolean installDefaultGoals, float dimensionsScale) {
        this(type, x, y, z, armor, seatCount, installDefaultGoals, dimensionsScale, type.health());
    }

    protected MobEntity(MobType type, float x, float y, float z, float armor, int seatCount,
                        boolean installDefaultGoals, float dimensionsScale, float maxHealth) {
        super(x, y, z, type.width() * 0.5f * dimensionsScale, type.height() * dimensionsScale,
                maxHealth, armor, type.undead(), seatCount);
        this.type = type;
        visual = new MobVisualState(type.appearance());
        persistent = type.category() == MobCategory.CREATURE;
        maxSafeFall = type == MobType.CHICKEN || type == MobType.GOAT ? LONG_SAFE_FALL : NORMAL_SAFE_FALL;
        moveSpeed = type.attitude() == MobAttitude.HOSTILE ? 3f : 2.45f;
        idleSoundTimer = ThreadLocalRandom.current().nextFloat(2.5f, 5f);
        if (installDefaultGoals) {
            MobGoals.addDefaults(goals, type);
        }
    }

    @Override
    protected void updateLiving(World world, float dt) {
        ageSeconds += dt;
        updateReactionTimers(dt);
        inWater = touchesLiquid(world, Block.WATER);
        if (!persistent && hasPlayerPassenger()) {
            persistent = true;
        }
        LivingEntity mount = getMount();
        if (mount != null) {
            mount.copySeatPosition(getMountedSeat(), position);
            velocity.setZero();
            onGround = false;
            stopMoving();
            goals.stopAll(world, this);
            updateMounted(world, dt);
            updateAnimation(0f, 0f, dt);
        } else {
            updateGoals(world, dt);
            if (!isAlive()) {
                return;
            }
            float oldX = position.x;
            float oldZ = position.z;
            move(world, dt);
            updateAnimation(position.x - oldX, position.z - oldZ, dt);
        }
        wishX = 0f;
        wishZ = 0f;
        requestJump = false;
        requestFloat = false;
        wallClimbRequested = false;
        lookRequested = false;
        faceRequested = false;
        inWater = touchesLiquid(world, Block.WATER);
        if (burnsInSunlight() && isSunExposed(world)) {
            ignite(2f);
        }
        updateIdleSound(world, dt);
    }

    protected void updateGoals(World world, float dt) {
        goals.tick(world, this, dt);
    }

    protected void updateMounted(World world, float dt) {
    }

    private void updateReactionTimers(float dt) {
        panicTime = Math.max(0f, panicTime - dt);
        if (angerTimer > 0f) {
            angerTimer = Math.max(0f, angerTimer - dt);
            if (angerTimer == 0f && attitude() == MobAttitude.NEUTRAL) {
                target = null;
            }
        }
        if (target != null && !isValidTarget(target)) {
            target = null;
        }
    }

    private static boolean isValidTarget(LivingEntity candidate) {
        return candidate != null && candidate.isAlive()
                && (!(candidate instanceof Player player) || player.getGameMode().isTargetableByMobs());
    }

    private void move(World world, float dt) {
        climbing = false;
        if (leapRemaining > 0f) {
            leapRemaining = Math.max(0f, leapRemaining - dt);
            wishX = leapX;
            wishZ = leapZ;
        }
        float speedScale = getMovementSpeedMultiplier() * (inWater ? waterSpeedMultiplier() : 1f);
        float blend = Math.min(1f, dt * 18f);
        velocity.x = wishX == 0f ? 0f : MathUtils.lerp(velocity.x, wishX * speedScale, blend);
        velocity.z = wishZ == 0f ? 0f : MathUtils.lerp(velocity.z, wishZ * speedScale, blend);
        if (requestJump && onGround && !inWater && navigator.canRise(world, x(), y(), z(), 0.1f)) {
            beginJump();
        }
        moveHorizontal(world, 0, velocity.x * dt, pushX * dt);
        moveHorizontal(world, 2, velocity.z * dt, pushZ * dt);
        float pushDecay = Math.max(0f, 1f - dt * 6.5f);
        pushX *= pushDecay;
        pushZ *= pushDecay;

        if (climbing && !inWater) {
            velocity.y = 3.2f;
        } else if (inWater) {
            boolean rise = canFloat() && (autoFloat || requestFloat);
            velocity.y = rise ? Math.max(velocity.y, FLOAT_SPEED)
                    : Math.max(WATER_FALL_SPEED, velocity.y + WATER_GRAVITY * dt);
        } else {
            velocity.y = Math.max(terminalFallSpeed(), velocity.y + GRAVITY * dt);
        }
        Block hit = moveAxis(world, 1, velocity.y * dt);
        onGround = hit != null && velocity.y < 0f;
        if (hit != null) {
            velocity.y = 0f;
        }
        if (onGround) {
            leapRemaining = 0f;
        }
    }

    private void moveHorizontal(World world, int axis, float requested, float pushed) {
        boolean xAxis = axis == 0;
        float destX = x() + (xAxis ? requested : 0f);
        float destZ = z() + (xAxis ? 0f : requested);
        if (requested != 0f) {
            boolean legal = onGround && !inWater
                    ? Float.isFinite(navigator.findFeetY(world, destX, y(), destZ))
                    : navigator.avoidsHazards(world, destX, y(), destZ);
            boolean approachesWall = !legal && wallClimbRequested && navigator.avoidsHazards(world, destX, y(), destZ)
                    && !navigator.canOccupy(world, destX, y(), destZ);
            boolean entersWater = !legal && this instanceof MountableMob mount
                    && mount.canWadeInto(world, destX, destZ);
            if (!legal && !approachesWall && !entersWater) {
                requested = 0f;
            }
        }
        float start = xAxis ? x() : z();
        float distance = requested + pushed;
        Block hit = moveAxis(world, axis, distance);
        if (hit == null) {
            return;
        }
        if (requested != 0f && !inWater && climbWall(world, hit)) {
            climbing = true;
        }
        float rise = obstacleTop - y();
        float stepLimit = directStep ? stepHeight : Math.min(stepHeight, MAX_JUMP_STEP);
        if (requested != 0f && onGround && !inWater && hit != Block.CACTUS
                && rise > CONTACT_EPSILON && rise <= stepLimit + CONTACT_EPSILON
                && navigator.canRise(world, x(), y(), z(), rise)
                && navigator.canOccupy(world, destX, y() + rise, destZ)) {
            if (!directStep) {
                beginJump();
                return;
            }
            position.y += rise;
            float reached = xAxis ? x() : z();
            if (moveAxis(world, axis, start + distance - reached) == null) {
                return;
            }
        }
        if (xAxis) {
            velocity.x = 0f;
        } else {
            velocity.z = 0f;
        }
    }

    private void beginJump() {
        velocity.y = JUMP_SPEED;
        onGround = false;
    }

    protected final void queueLeap(float vx, float vy, float vz) {
        queueLeap(vx, vy, vz, 0.46f);
    }

    protected final void queueLeap(float vx, float vy, float vz, float seconds) {
        if (onGround && !inWater && vy > 0f) {
            leapX = vx;
            leapZ = vz;
            leapRemaining = seconds;
            velocity.y = vy;
            onGround = false;
        }
    }

    protected final void steerDirect(float x, float z, float speed) {
        float dx = x - position.x;
        float dz = z - position.z;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        if (length > CONTACT_EPSILON) {
            steer(dx / length, dz / length, speed);
        }
    }

    protected float terminalFallSpeed() {
        return MAX_FALL_SPEED;
    }

    protected float waterSpeedMultiplier() {
        return 0.67f;
    }

    protected final void steerTowardWall(float x, float z) {
        float dx = x - position.x;
        float dz = z - position.z;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        if (length > CONTACT_EPSILON) {
            steer(dx / length, dz / length, moveSpeed);
            wallClimbRequested = true;
        }
    }

    protected boolean climbWall(World world, Block wall) {
        return false;
    }

    @Override
    protected boolean ignoresFall() {
        return climbing || super.ignoresFall();
    }

    private void updateAnimation(float dx, float dz, float dt) {
        float distance = (float) Math.sqrt(dx * dx + dz * dz);
        if (faceRequested) {
            bodyYaw = moveAngle(bodyYaw, yawOf(faceX - x(), faceZ - z()), dt * 420f);
        } else if (distance > CONTACT_EPSILON) {
            float heading = yawOf(dx, dz);
            bodyYaw = moveAngle(bodyYaw, heading, dt * 420f);
        }
        float wantHeadYaw = 0f;
        float wantHeadPitch = 0f;
        if (lookRequested) {
            float toX = lookX - x();
            float toZ = lookZ - z();
            float horizontal = (float) Math.sqrt(toX * toX + toZ * toZ);
            if (horizontal > CONTACT_EPSILON) {
                wantHeadYaw = MathUtils.clamp(wrapDegrees(yawOf(toX, toZ) - bodyYaw), -75f, 75f);
            }
            wantHeadPitch = MathUtils.clamp(MathUtils.atan2(lookY - (y() + height * 0.8f), horizontal)
                    * MathUtils.radiansToDegrees, -65f, 65f);
        }
        headYaw = moveAngle(headYaw, wantHeadYaw, dt * 300f);
        headPitch = moveAngle(headPitch, wantHeadPitch, dt * 240f);
        // Mỗi tick 1/20 giây lấy 40% biên độ mới. Quy đổi theo dt để bước đều ở mọi FPS
        float ticks = dt * 20f;
        float targetSwing = Math.min(1f, distance * 4f / ticks);
        limbSwingAmount = MathUtils.lerp(limbSwingAmount, targetSwing, 1f - (float) Math.pow(0.6, ticks));
        limbSwing = (limbSwing + limbSwingAmount * ticks * 0.6662f * (baby ? 3f : 1f)) % MathUtils.PI2;
        float ageInTicks = (float) (ageSeconds * 20d);
        visual.updateBowAim(dt);
        visual.setAnimation(bodyYaw, headYaw, headPitch, limbSwing, limbSwingAmount, ageInTicks);
        if (onGround) {
            stepSoundDistance += distance;
        }
    }

    private static float yawOf(float dx, float dz) {
        return MathUtils.atan2(-dx, -dz) * MathUtils.radiansToDegrees;
    }

    private static float moveAngle(float current, float goal, float limit) {
        return wrapDegrees(current + MathUtils.clamp(wrapDegrees(goal - current), -limit, limit));
    }

    private static float wrapDegrees(float angle) {
        return (angle + 540f) % 360f - 180f;
    }

    private void updateIdleSound(World world, float dt) {
        if (stepSoundDistance >= STEP_SOUND_SPACING) {
            stepSoundDistance %= STEP_SOUND_SPACING;
            playSound(world, MobSoundEvent.STEP);
        }
        idleSoundTimer -= dt;
        if (idleSoundTimer <= 0f) {
            idleSoundTimer = ThreadLocalRandom.current().nextFloat(4f, 10f);
            playSound(world, MobSoundEvent.AMBIENT);
        }
    }

    public boolean isSunExposed(World world) {
        if (world.worldTime().sunY() <= 0.05f || touchesLiquid(world, Block.WATER)) {
            return false;
        }
        float headY = y() + height;
        return !world.hasWeatherRoof(MathUtils.floor(x()), headY, MathUtils.floor(z()))
                && !world.isRainingAt(x(), headY, z());
    }

    public void moveToward(World world, float x, float y, float z, float speedMultiplier) {
        if (!Float.isFinite(y)) {
            stopMoving();
            return;
        }
        navigator.moveToward(world, x, z, moveSpeed * speedMultiplier);
    }

    public void steer(float dx, float dz, float speed) {
        wishX = dx * speed;
        wishZ = dz * speed;
    }

    public void stopMoving() {
        wishX = 0f;
        wishZ = 0f;
        navigator.stop();
    }

    public void lookAt(float x, float y, float z) {
        lookX = x;
        lookY = y;
        lookZ = z;
        lookRequested = true;
    }

    public final void faceBody(float x, float z) {
        faceX = x;
        faceZ = z;
        faceRequested = Math.abs(x - position.x) + Math.abs(z - position.z) > CONTACT_EPSILON;
    }

    public void requestJump() {
        requestJump = true;
    }

    public void requestFloat() {
        requestFloat = true;
    }

    protected final void setAutoFloat(boolean enabled) {
        autoFloat = enabled;
    }

    public void setCanFloat(boolean allowed) {
        canFloat = allowed;
    }

    public boolean canFloat() {
        return canFloat;
    }

    public boolean canStandAt(World world, int x, int y, int z) {
        return Float.isFinite(navigator.findStandableY(world, x, y, z));
    }

    @Override
    public boolean damage(World world, float amount, DamageSource source, Entity attacker,
                          float knockbackX, float knockbackZ) {
        if (!super.damage(world, amount, source, attacker, knockbackX, knockbackZ)) {
            return false;
        }
        hurtSequence++;
        lastAttacker = attacker;
        if (isAlive()) {
            if (attacker != null && attacker != this && attitude() == MobAttitude.PASSIVE) {
                panicTime = ThreadLocalRandom.current().nextFloat(3f, 5f);
            }
            if (attacker instanceof LivingEntity living && living != this && living.isAlive()
                    && attitude() != MobAttitude.PASSIVE) {
                target = living;
                angerTimer = NEUTRAL_ANGER_SECONDS;
            }
            playSound(world, MobSoundEvent.HURT);
        } else {
            target = null;
            playSound(world, MobSoundEvent.DEATH);
            if (!lootDropped) {
                lootDropped = true;
                boolean onFire = getFireTimer() > 0f || source == DamageSource.FIRE || source == DamageSource.LAVA;
                MobLootTable.dropDeathLoot(world, this, onFire, attacker);
            }
        }
        return true;
    }

    @Override
    public boolean onPlayerInteract(World world, Player player) {
        if (!isAlive() || player == null || !player.isAlive()) {
            return false;
        }
        Hotbar hotbar = player.getHotbar();
        Item heldItem = (hotbar != null && hotbar.getSelectedCount() > 0 && hotbar.getSelectedItem() != null)
                ? hotbar.getSelectedItem() : Item.NONE;
        if (heldItem.onInteractMob(world, player, this)) {
            return true;
        }
        if (this instanceof Interactable interactable) {
            return interactable.onInteract(world, player, heldItem);
        }
        return false;
    }

    public boolean strikeMelee(World world, LivingEntity victim, float baseDamage, float knockbackX, float knockbackZ) {
        return victim.damage(world, getMeleeDamage(baseDamage), DamageSource.MELEE, this, knockbackX, knockbackZ);
    }

    public boolean isAlliedTo(MobEntity other) {
        LivingEntity mount = getMount();
        return other == this || type == other.type || other == mount || other.getMount() == this
                || mount != null && mount == other.getMount();
    }

    public final void retaliateAgainst(MobEntity other) {
        if (isAlive() && other.isAlive() && !isAlliedTo(other)) {
            enrage(other, NEUTRAL_ANGER_SECONDS);
        }
    }

    protected final void enrage(LivingEntity victim, float seconds) {
        if (victim != this && isValidTarget(victim)) {
            target = victim;
            angerTimer = Math.max(angerTimer, seconds);
        }
    }

    @Override
    protected void finishLivingUpdate(World world) {
        if (!isAlive() && !stoppedAfterDeath) {
            goals.stopAll(world, this);
            stopMoving();
            stoppedAfterDeath = true;
        }
    }

    @Override
    protected void applyKnockback(float x, float z) {
        pushX += x;
        pushZ += z;
        if (onGround && !inWater && (x * x + z * z) > 0.0001f) {
            velocity.y = Math.max(velocity.y, 4.8f);
            onGround = false;
        }
    }

    @Override
    protected float getFallReduction() {
        return Math.max(0f, maxSafeFall - NORMAL_SAFE_FALL);
    }

    public void playSound(World world, MobSoundEvent event) {
        AudioManager audio = world == null ? null : world.getAudio();
        if (audio != null) {
            if (event == MobSoundEvent.STEP && MobSoundEvent.usesBlockSteps(type.id())) {
                Block ground = Block.fromId(world.getBlock(MathUtils.floor(x()), MathUtils.floor(y() - 0.02f),
                        MathUtils.floor(z())));
                audio.playMobStep(ground, x(), y(), z());
                return;
            }
            audio.playMobSound(type.id(), event, x(), y() + height * 0.5f, z(), 0f, baby ? BABY_PITCH : 1f);
        }
    }

    @Override
    public MobVisualState mobVisualState() { return visual; }

    @Override
    public void render(ShaderProgram shader) {
    }

    public final MobType type() { return type; }

    public MobAttitude attitude() { return type.attitude(); }

    public boolean burnsInSunlight() { return type.burnsInSunlight(); }

    public final MobGoalSelector goals() { return goals; }

    public final SimpleGridNavigator navigator() { return navigator; }

    public final float x() { return position.x; }

    public final float y() { return position.y; }

    public final float z() { return position.z; }

    public final boolean inWater() { return inWater; }

    public final float pushX() { return pushX; }

    public final float pushZ() { return pushZ; }

    public final float moveSpeed() { return moveSpeed; }

    public final double ageSeconds() { return ageSeconds; }

    public final void setMoveSpeed(float speed) { moveSpeed = Float.isFinite(speed) ? Math.max(0f, speed) : 0f; }

    public final float stepHeight() { return stepHeight; }

    public final void setStepHeight(float height) {
        if (Float.isFinite(height)) {
            stepHeight = MathUtils.clamp(height, 0f, 1.5f);
        }
    }

    public final void setDirectStep(boolean enabled) { directStep = enabled; }

    public final float maxSafeFall() { return maxSafeFall; }

    public final void setMaxSafeFall(float blocks) {
        if (Float.isFinite(blocks)) {
            maxSafeFall = MathUtils.clamp(blocks, 0f, World.WORLD_SIZE_Y);
        }
    }

    public final LivingEntity target() { return target; }

    public final void setTarget(LivingEntity target) {
        this.target = (target == this || !isValidTarget(target)) ? null : target;
    }

    public final Entity lastAttacker() { return lastAttacker; }

    public final int hurtSequence() { return hurtSequence; }

    public final float panicTime() { return panicTime; }

    public final float angerTimer() { return angerTimer; }

    protected float adultVisualScale() { return 1f; }

    protected float babyVisualScale() { return BABY_SCALE * adultVisualScale(); }

    public final boolean isBaby() { return baby; }

    public final void setBaby(boolean baby) {
        this.baby = baby;
        float dimensionScale = baby ? BABY_DIMENSIONS_SCALE : 1f;
        halfWidth = type.width() * 0.5f * dimensionScale;
        height = type.height() * dimensionScale;
        visual.setScale(baby ? babyVisualScale() : adultVisualScale());
    }

    public final void setPersistent(boolean persistent) { this.persistent = persistent; }

    public final boolean isPersistent() {
        return persistent || hasPlayerPassenger();
    }

    private boolean hasPlayerPassenger() {
        for (int seat = 0; seat < getSeatCount(); seat++) {
            if (getPassenger(seat) instanceof Player) {
                return true;
            }
        }
        return false;
    }

    public final float noActionTime() { return noActionTime; }

    public final void setNoActionTime(float seconds) { noActionTime = Math.max(0f, seconds); }
}
