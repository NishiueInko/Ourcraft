package com.voxelgame.world.entity;

import com.voxelgame.world.effect.StatusEffectInstance;
import com.voxelgame.world.effect.StatusEffectType;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;

public abstract class LivingEntity extends Entity {

    private static final float HURT_SECONDS = 0.5f;

    private static final float DEATH_SECONDS = 1.0f;

    private static final float POISON_INTERVAL = 1.25f;
    private static final float FIRE_INTERVAL = 1.0f;

    private static final float TIMER_EPSILON = 0.000001f;

    private static final LivingEntity[] NO_PASSENGERS = new LivingEntity[0];

    protected float maxHealth;
    protected final float armor;
    protected final boolean undead;
    private float health;
    private float invulnerabilityTimer;
    private float hurtFlashTimer;
    private float fireTimer;
    private float fireElapsed;
    private float poisonElapsed;
    private float fallStartY;
    private float fallDistance;
    private boolean dead;
    private float deathTimer;
    private final StatusEffectInstance[] effects = new StatusEffectInstance[StatusEffectType.COUNT];
    private LivingEntity mount;

    private int mountedSeat = -1;
    private final LivingEntity[] passengers;

    protected LivingEntity(float x, float y, float z, float halfWidth, float height,
                           float maxHealth, float armor, boolean undead) {
        this(x, y, z, halfWidth, height, maxHealth, armor, undead, 0);
    }

    protected LivingEntity(float x, float y, float z, float halfWidth, float height,
                           float maxHealth, float armor, boolean undead, int seatCount) {
        super(x, y, z, halfWidth, height);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.armor = armor;
        this.undead = undead;
        passengers = seatCount == 0 ? NO_PASSENGERS : new LivingEntity[seatCount];
        for (int i = 0; i < effects.length; i++) {
            effects[i] = new StatusEffectInstance();
        }
        resetFallTracking();
    }

    @Override
    public final void update(World world, float deltaTime) {
        if (world == null || !(deltaTime > 0f) || !Float.isFinite(deltaTime)) {
            return;
        }
        if (dead) {
            deathTimer = Math.max(0f, deathTimer - deltaTime);
            finishLivingUpdate(world);
            return;
        }

        invulnerabilityTimer = Math.max(0f, invulnerabilityTimer - deltaTime);
        hurtFlashTimer = Math.max(0f, hurtFlashTimer - deltaTime);
        boolean ignoreFallBeforeMove = ignoresFall();
        updateLiving(world, deltaTime);
        if (!dead) {
            if (ignoreFallBeforeMove || ignoresFall()) {
                resetFallTracking();
            } else {
                updateFall(world);
            }
        }
        if (!dead) {
            updateFire(world, deltaTime);
        }
        if (!dead) {
            updateEffects(world, deltaTime);
        }
        finishLivingUpdate(world);
    }

    protected abstract void updateLiving(World world, float deltaTime);

    protected void finishLivingUpdate(World world) {
    }

    public boolean damage(World world, float amount, DamageSource source, Entity attacker,
                          float knockbackX, float knockbackZ) {
        if (dead || invulnerabilityTimer > TIMER_EPSILON || !(amount > 0f) || !Float.isFinite(amount)) {
            return false;
        }
        if (((source == DamageSource.FIRE || source == DamageSource.LAVA || source == DamageSource.SUNLIGHT)
                && isImmuneToFire())
                || source == DamageSource.DROWNING && hasEffect(StatusEffectType.WATER_BREATHING)) {
            return false;
        }
        if (source.armorApplies() && armor > 0f) {
            float effectiveArmor = Math.min(20f, Math.max(armor * 0.2f, armor - amount * 0.5f));
            amount *= 1f - effectiveArmor / 25f;
        }
        health = Math.max(0f, health - amount);
        invulnerabilityTimer = HURT_SECONDS;
        hurtFlashTimer = HURT_SECONDS;
        applyKnockback(knockbackX, knockbackZ);
        if (health <= 0f) {
            endLife(DEATH_SECONDS);
        }
        if (world != null && attacker != null) {
            world.playEntityHitSound(position.x, position.y, position.z);
        }
        return true;
    }

    public boolean dodgeProjectile(World world, Entity owner) {
        return false;
    }

    public final void discard() {
        endLife(0f);
    }

    private void endLife(float linger) {
        health = 0f;
        dead = true;
        deathTimer = linger;
        leaveMount();
        for (int seat = 0; seat < passengers.length; seat++) {
            if (passengers[seat] != null) {
                passengers[seat].leaveMount();
            }
        }
    }

    protected void applyKnockback(float x, float z) {
        velocity.x += x;
        velocity.z += z;
    }

    public void heal(float amount) {
        if (!dead && amount > 0f && Float.isFinite(amount)) {
            health = Math.min(maxHealth, health + amount);
        }
    }

    public boolean applyEffect(StatusEffectType type, int amplifier, float durationSeconds) {
        if (dead || amplifier < 0 || !(durationSeconds > 0f) || !Float.isFinite(durationSeconds)
                || isImmuneTo(type)) {
            return false;
        }
        StatusEffectInstance effect = effects[type.ordinal()];
        boolean active = effect.duration() > 0f;
        if (active && amplifier <= effect.amplifier() && durationSeconds <= effect.duration()) {
            return false;
        }
        effect.set(amplifier, durationSeconds);
        if (type == StatusEffectType.POISON && !active) {
            poisonElapsed = 0f;
        } else if (type == StatusEffectType.FIRE_RESISTANCE) {
            extinguish();
        }
        return true;
    }

    public boolean hasEffect(StatusEffectType type) {
        return effects[type.ordinal()].duration() > 0f;
    }

    public float getEffectDuration(StatusEffectType type) {
        return effects[type.ordinal()].duration();
    }

    public void clearStatusEffects() {
        for (int i = 0; i < effects.length; i++) {
            effects[i].set(0, 0f);
        }
        poisonElapsed = 0f;
    }

    public boolean isImmuneToFire() {
        return hasEffect(StatusEffectType.FIRE_RESISTANCE);
    }

    public boolean isImmuneTo(StatusEffectType type) {
        return undead && type == StatusEffectType.POISON;
    }

    public float getMovementSpeedMultiplier() {
        StatusEffectInstance slow = effects[StatusEffectType.SLOWNESS.ordinal()];
        StatusEffectInstance speed = effects[StatusEffectType.SWIFTNESS.ordinal()];
        float slowMultiplier = slow.duration() > 0f ? Math.max(0f, 1f - 0.15f * (slow.amplifier() + 1f)) : 1f;
        float speedMultiplier = speed.duration() > 0f ? 1f + 0.20f * (speed.amplifier() + 1f) : 1f;
        return slowMultiplier * speedMultiplier;
    }

    public float getMeleeDamage(float baseDamage) {
        StatusEffectInstance weakness = effects[StatusEffectType.WEAKNESS.ordinal()];
        float penalty = weakness.duration() > 0f ? 4f * (weakness.amplifier() + 1f) : 0f;
        return Math.max(0f, baseDamage - penalty);
    }

    private void updateEffects(World world, float deltaTime) {
        for (int i = 0; i < effects.length; i++) {
            StatusEffectInstance effect = effects[i];
            if (effect.duration() <= 0f) {
                continue;
            }
            float activeTime = effect.advance(deltaTime);
            if (i == StatusEffectType.POISON.ordinal()) {
                poisonElapsed += activeTime;
                while (poisonElapsed + TIMER_EPSILON >= POISON_INTERVAL) {
                    poisonElapsed = Math.max(0f, poisonElapsed - POISON_INTERVAL);
                    damage(world, Math.min(1f, health - 1f), DamageSource.POTION_MAGIC, null, 0f, 0f);
                }
            } else if (i == StatusEffectType.HUNGER.ordinal()) {
                onHungerEffect(effect.amplifier(), activeTime);
            }
        }
    }

    protected void onHungerEffect(int amplifier, float activeTime) {
    }

    public void ignite(float durationSeconds) {
        if (!dead && durationSeconds > fireTimer && Float.isFinite(durationSeconds)
                && !isImmuneToFire()) {
            fireTimer = durationSeconds;
        }
    }

    public float getFireTimer() {
        return fireTimer;
    }

    private void updateFire(World world, float deltaTime) {
        if (fireTimer <= 0f) {
            return;
        }
        if (touchesLiquid(world, Block.WATER) || world.isRainingAt(position.x, position.y + height, position.z)) {
            extinguish();
            return;
        }
        float activeTime = Math.min(fireTimer, deltaTime);
        fireTimer -= activeTime;
        fireElapsed += activeTime;
        while (!dead && fireElapsed + TIMER_EPSILON >= FIRE_INTERVAL) {
            fireElapsed = Math.max(0f, fireElapsed - FIRE_INTERVAL);
            damage(world, 1f, DamageSource.FIRE, null, 0f, 0f);
        }
        if (fireTimer <= 0f) {
            extinguish();
        }
    }

    protected final void extinguish() {
        fireTimer = 0f;
        fireElapsed = 0f;
    }

    protected final boolean touchesLiquid(World world, Block liquid) {
        int minX = (int) Math.floor(position.x - halfWidth + CONTACT_EPSILON);
        int maxX = (int) Math.floor(position.x + halfWidth - CONTACT_EPSILON);
        int minY = (int) Math.floor(position.y + CONTACT_EPSILON);
        int maxY = (int) Math.floor(position.y + height - CONTACT_EPSILON);
        int minZ = (int) Math.floor(position.z - halfWidth + CONTACT_EPSILON);
        int maxZ = (int) Math.floor(position.z + halfWidth - CONTACT_EPSILON);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (world.getBlock(x, y, z) == liquid.getId()) {
                        if (world.getBlock(x, y + 1, z) != Block.AIR.getId() || position.y < y + 0.88f) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    protected final void updateFall(World world) {
        fallStartY = Math.max(fallStartY, position.y);
        fallDistance = fallStartY - position.y;
        if (fallDistance > 0f && touchesLiquid(world, Block.WATER)) {
            resetFallTracking();
        } else if (onGround) {
            damage(world, fallDistance - 3f - getFallReduction(), DamageSource.FALL, null, 0f, 0f);
            resetFallTracking();
        }
    }

    protected boolean ignoresFall() {
        return mount != null;
    }

    protected float getFallReduction() {
        return 0f;
    }

    protected final void resetFallTracking() {
        fallStartY = position.y;
        fallDistance = 0f;
    }

    @Override
    public void setPosition(float x, float y, float z) {
        super.setPosition(x, y, z);
        resetFallTracking();
    }

    public float getFallDistance() {
        return fallDistance;
    }

    public void stopMotion() {
        velocity.setZero();
    }

    protected final void restoreLife() {
        health = maxHealth;
        invulnerabilityTimer = 0f;
        hurtFlashTimer = 0f;
        dead = false;
        deathTimer = 0f;
        extinguish();
        poisonElapsed = 0f;
        for (int i = 0; i < effects.length; i++) {
            effects[i].set(0, 0f);
        }
        resetFallTracking();
    }

    public float getHealth() {
        return health;
    }

    public float getMaxHealth() {
        return maxHealth;
    }

    protected final void setMaxHealth(float newMaxHealth, boolean healToMax) {
        if (Float.isFinite(newMaxHealth) && newMaxHealth > 0f) {
            this.maxHealth = newMaxHealth;
            if (healToMax && !dead) {
                this.health = newMaxHealth;
            } else {
                this.health = Math.min(this.health, newMaxHealth);
            }
        }
    }

    public float getArmor() {
        return armor;
    }

    public boolean isUndead() {
        return undead;
    }

    public float getHurtFlashTimer() {
        return hurtFlashTimer;
    }

    public float getDeathTimer() {
        return deathTimer;
    }

    public boolean isAlive() {
        return !dead;
    }

    public boolean isReadyToRemove() {
        return dead && deathTimer <= TIMER_EPSILON;
    }

    public final LivingEntity getMount() {
        return mount;
    }

    public final int getMountedSeat() {
        return mountedSeat;
    }

    public Vector3 copySeatPosition(int seat, Vector3 out) {
        return out.set(position.x, position.y + height, position.z);
    }

    public final LivingEntity getPassenger(int seat) {
        return passengers[seat];
    }

    public final int getSeatCount() {
        return passengers.length;
    }

    public final boolean tryMount(LivingEntity vehicle, int seat) {
        if (vehicle == null || mount != null || dead || vehicle.dead
                || seat < 0 || seat >= vehicle.passengers.length || vehicle.passengers[seat] != null) {
            return false;
        }
        for (LivingEntity current = vehicle; current != null; current = current.mount) {
            if (current == this) {
                return false;
            }
        }
        mount = vehicle;
        mountedSeat = seat;
        vehicle.passengers[seat] = this;
        resetFallTracking();
        return true;
    }

    public final void leaveMount() {
        if (mount == null) {
            return;
        }
        mount.passengers[mountedSeat] = null;
        mount = null;
        mountedSeat = -1;
        resetFallTracking();
    }

    public boolean onPlayerInteract(World world, Player player) {
        return false;
    }
}
