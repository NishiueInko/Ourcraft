package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.NeutralMob;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public final class Enderman extends NeutralMob {

    private static final float SIGHT_RANGE = 64f;
    private static final float EYE_RADIUS = 0.28f;
    private static final int TELEPORT_RADIUS = 32;
    private static final int TELEPORT_ATTEMPTS = 24;
    private static final int NEAR_FALLBACK_RADIUS = 4;

    public static final float BLOCK_CHECK_INTERVAL = 0.10f;
    public static final int PICKUP_CHANCE_DIVISOR = 20;
    public static final int PLACE_CHANCE_DIVISOR = 2000;

    private final Vector3 eye = new Vector3();
    private final Vector3 direction = new Vector3();
    private final Vector3 placement = new Vector3();
    private final Vector3 wetFallback = new Vector3();
    private final Raycast.HitResult obstruction = Raycast.HitResult.miss();
    private float gazeDelay;
    private float wetDelay;
    private float combatTeleportDelay = 2.8f;
    private float blockDelay = BLOCK_CHECK_INTERVAL;
    private Block heldBlock = Block.AIR;

    public Enderman(float x, float y, float z) {
        super(MobType.ENDERMAN, x, y, z, 0f, 0, false);
        setMoveSpeed(3f);
        MobGoals.addDefaults(goals(), type(), false);
        goals().add(new MobGoals.MeleeAttackGoal(4, 1f, 7f, 0.85f, 1f, SIGHT_RANGE));
    }

    @Override
    protected void updateGoals(World world, float dt) {
        wetDelay -= dt;
        if (wetDelay <= 0f && (inWater() || world.isRainingAt(x(), y() + getHeight(), z()))) {
            wetDelay = 1f;
            damage(world, 1f, DamageSource.WATER, null, 0f, 0f);
            if (!isAlive()) {
                return;
            }
            teleport(world, NEAR_FALLBACK_RADIUS);
        }

        gazeDelay -= dt;
        Player player = world.getPlayer();
        if (target() == null && gazeDelay <= 0f) {
            gazeDelay = 0.10f;
            if (player != null && player.isAlive() && seesEyes(world, player)) {
                enrage(player, 25f);
                playSound(world, MobSoundEvent.ENDERMAN_STARE);
            }
        }

        LivingEntity victim = target();
        if (victim != null) {
            mobVisualState().setPose(MobVisualState.Pose.ANGRY, 1f);
            setMoveSpeed(4.1f);
            combatTeleportDelay -= dt;
            if (combatTeleportDelay <= 0f) {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                combatTeleportDelay = random.nextFloat(2.5f, 4.5f);
                victim.copyPosition(placement);
                if (placement.dst2(x(), y(), z()) > 36f && random.nextInt(4) == 0) {
                    teleport(world, NEAR_FALLBACK_RADIUS);
                }
            }
        } else {
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
            setMoveSpeed(3f);
            blockDelay -= dt;
            if (blockDelay <= 0.0001f) {
                blockDelay = BLOCK_CHECK_INTERVAL;
                moveNaturalBlock(world);
            }
        }
        super.updateGoals(world, dt);
    }

    private boolean seesEyes(World world, Player player) {
        if (!player.copyAim(eye, direction)) {
            return false;
        }
        float dx = x() - eye.x;
        float dy = y() + getHeight() * 0.92f - eye.y;
        float dz = z() - eye.z;
        float distance = dx * dx + dy * dy + dz * dz;
        float along = direction.dot(dx, dy, dz);
        return distance <= SIGHT_RANGE * SIGHT_RANGE && along > 0f
                && distance - along * along <= EYE_RADIUS * EYE_RADIUS
                && !Raycast.castOccluder(world, eye, direction, along, obstruction).isHit();
    }

    @Override
    public boolean damage(World world, float amount, DamageSource source, Entity attacker, float knockbackX,
                          float knockbackZ) {
        boolean newAttacker = attacker instanceof LivingEntity && target() != attacker;
        boolean applied = super.damage(world, amount, source, attacker, knockbackX, knockbackZ);
        if (applied && isAlive() && newAttacker && target() == attacker) {
            playSound(world, MobSoundEvent.ENDERMAN_SCREAM);
        }
        return applied;
    }

    @Override
    public boolean dodgeProjectile(World world, Entity owner) {
        teleport(world, TELEPORT_RADIUS);
        return true;
    }

    private boolean teleport(World world, int fallbackRadius) {
        int bx = MathUtils.floor(x());
        int bz = MathUtils.floor(z());
        ThreadLocalRandom random = ThreadLocalRandom.current();
        wetFallback.y = Float.NaN;
        for (int i = 0; i < TELEPORT_ATTEMPTS; i++) {
            int tx = bx + random.nextInt(-TELEPORT_RADIUS, TELEPORT_RADIUS + 1);
            int tz = bz + random.nextInt(-TELEPORT_RADIUS, TELEPORT_RADIUS + 1);
            if (findLanding(world, tx, tz)) {
                finishTeleport(world, placement);
                return true;
            }
        }
        if (Float.isNaN(wetFallback.y) && findFallbackLanding(world, bx, bz, fallbackRadius)) {
            finishTeleport(world, placement);
            return true;
        }
        if (!Float.isNaN(wetFallback.y)) {
            finishTeleport(world, wetFallback);
            return true;
        }
        return false;
    }

    private boolean findFallbackLanding(World world, int bx, int bz, int radius) {
        for (int ring = 1; ring <= radius; ring++) {
            for (int delta = -ring; delta <= ring; delta++) {
                if (findLanding(world, bx + delta, bz - ring) || findLanding(world, bx + delta, bz + ring)
                        || (Math.abs(delta) < ring && (findLanding(world, bx - ring, bz + delta)
                        || findLanding(world, bx + ring, bz + delta)))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean findLanding(World world, int bx, int bz) {
        if (!world.isInsideWorld(bx, 0, bz)) {
            return false;
        }
        float tx = bx + 0.5f;
        float tz = bz + 0.5f;
        float dx = tx - x();
        float dz = tz - z();
        float horizontal = dx * dx + dz * dz;
        if (horizontal < 1f || horizontal > TELEPORT_RADIUS * TELEPORT_RADIUS) {
            return false;
        }
        float ty = navigator().findStandableY(world, bx, MathUtils.floor(y()), bz);
        if (!Float.isFinite(ty)) {
            int surface = MathUtils.floor(world.getPrecipitationSurface(bx, bz));
            ty = navigator().findStandableY(world, bx, surface, bz);
        }
        float dy = ty - y();
        if (!Float.isFinite(ty) || horizontal + dy * dy > TELEPORT_RADIUS * TELEPORT_RADIUS) {
            return false;
        }
        for (int by = MathUtils.floor(ty); by <= MathUtils.floor(ty + getHeight()); by++) {
            if (Block.fromId(world.getBlock(bx, by, bz)).isLiquid()) {
                return false;
            }
        }
        if (world.hasLivingOverlap(tx, ty, tz, getHalfWidth(), getHeight(), this)) {
            return false;
        }
        if (world.isRainingAt(tx, ty + getHeight(), tz)) {
            if (Float.isNaN(wetFallback.y)) {
                wetFallback.set(tx, ty, tz);
            }
            return false;
        }
        placement.set(tx, ty, tz);
        return true;
    }

    private void finishTeleport(World world, Vector3 landing) {
        setPosition(landing.x, landing.y, landing.z);
        velocity.setZero();
        stopMoving();
        playSound(world, MobSoundEvent.ENDERMAN_TELEPORT);
    }

    private void moveNaturalBlock(World world) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (heldBlock == Block.AIR) {
            if (random.nextInt(PICKUP_CHANCE_DIVISOR) != 0) {
                return;
            }
        } else if (random.nextInt(PLACE_CHANCE_DIVISOR) != 0) {
            return;
        }
        int bx = MathUtils.floor(x());
        int by = MathUtils.floor(y());
        int bz = MathUtils.floor(z());
        int tx = bx + random.nextInt(-2, 3);
        int ty = by + random.nextInt(-1, 2);
        int tz = bz + random.nextInt(-2, 3);
        if ((tx == bx && tz == bz) || !world.isInsideWorld(tx, ty, tz)) {
            return;
        }
        Block block = Block.fromId(world.getBlock(tx, ty, tz));
        if (heldBlock == Block.AIR) {
            if (canCarry(block)) {
                heldBlock = block;
                mobVisualState().setHeldBlock(heldBlock);
                world.setBlock(tx, ty, tz, Block.AIR.getId());
            }
        } else if (block == Block.AIR && world.isSolidBlock(tx, ty - 1, tz)
                && !intersectsBlock(tx, ty, tz) && world.tryPlaceBlock(tx, ty, tz, heldBlock, world.getPlayer())) {
            heldBlock = Block.AIR;
            mobVisualState().setHeldBlock(null);
        }
    }

    public Block heldBlock() {
        return heldBlock;
    }

    public Block takeHeldBlockForLoot() {
        Block carried = heldBlock;
        heldBlock = Block.AIR;
        mobVisualState().setHeldBlock(null);
        return carried;
    }

    private static boolean canCarry(Block block) {
        return block == Block.DIRT || block == Block.GRASS || block == Block.SAND || block == Block.GRAVEL
                || block == Block.DANDELION || block == Block.POPPY || block == Block.CORNFLOWER
                || block == Block.OXEYE_DAISY;
    }
}
