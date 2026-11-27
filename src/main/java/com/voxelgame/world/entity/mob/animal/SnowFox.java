package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.mob.ai.MobGoal;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.NeutralMob;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.math.Vector3;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public final class SnowFox extends NeutralMob {

    private static final float PLAYER_RANGE = 12f;
    private static final float PREY_RANGE = 16f;
    private static final float SIGHT_INTERVAL = 0.12f;
    private static final float PICKUP_INTERVAL = 0.3f;
    private static final float PICKUP_RANGE = 1.2f;

    private static final float BABY_PROBABILITY = 0.05f;

    private final Vector3 sightOrigin = new Vector3();
    private final Vector3 sightDirection = new Vector3();
    private final Vector3 playerCenter = new Vector3();
    private final Raycast.HitResult occluder = Raycast.HitResult.miss();
    private Player seenPlayer;
    private Player sightCandidate;
    private double nextSight;
    private double nextPickup;
    private boolean sleeping;

    public SnowFox(float x, float y, float z) {
        super(MobType.SNOW_FOX, x, y, z, 0f, 0, false);
        setMoveSpeed(3.5f);
        setBaby(ThreadLocalRandom.current().nextFloat() < BABY_PROBABILITY);
        goals().add(new MobGoals.FloatInWaterGoal(0));
        goals().add(new MobGoals.FleeEntityGoal(1, PLAYER_RANGE, 1.55f, entity -> entity == seenPlayer));
        goals().add(new MobGoals.MeleeAttackGoal(2, 1.1f, 2f, 0.75f, 1f, 16f));
        goals().add(new FoxPounceGoal());
        goals().add(new SleepGoal());
        goals().add(new MobGoals.WanderGoal(6, 9, 0.7f));
        goals().add(new MobGoals.LookAtPlayerGoal(7, 8f));
        goals().add(new MobGoals.RandomLookAroundGoal(8));
    }

    public boolean isSleeping() {
        return sleeping;
    }

    @Override
    protected void updateGoals(World world, float dt) {
        updatePlayerSight(world);
        super.updateGoals(world, dt);
        if (!sleeping && seenPlayer == null && mobVisualState().heldBlock() == null && ageSeconds() >= nextPickup) {
            nextPickup = ageSeconds() + PICKUP_INTERVAL;
            Block carried = world.takeNearbyDroppedBlock(x(), y() + getHeight() * 0.5f, z(), PICKUP_RANGE);
            if (carried != null) {
                mobVisualState().setHeldBlock(carried);
            }
        }
    }

    @Override
    protected void finishLivingUpdate(World world) {
        if (!isAlive()) {
            setSleeping(false);
            Block carried = mobVisualState().heldBlock();
            if (carried != null) {
                mobVisualState().setHeldBlock(null);
                world.spawnDroppedItem(new ItemEntity(x(), y() + 0.25f, z(), carried));
            }
        }
        super.finishLivingUpdate(world);
    }

    private void updatePlayerSight(World world) {
        Player player = world.getPlayer();
        if (player == null || !player.isAlive() || player.isSneaking()) {
            sightCandidate = null;
            seenPlayer = null;
            return;
        }
        player.copyCenterPosition(playerCenter);
        float dx = playerCenter.x - x();
        float dy = playerCenter.y - (y() + getHeight() * 0.5f);
        float dz = playerCenter.z - z();
        if (dx * dx + dy * dy + dz * dz > PLAYER_RANGE * PLAYER_RANGE) {
            sightCandidate = null;
            seenPlayer = null;
            return;
        }
        if (player != sightCandidate || ageSeconds() >= nextSight) {
            sightCandidate = player;
            nextSight = ageSeconds() + SIGHT_INTERVAL;
            seenPlayer = canSee(world, playerCenter.x, playerCenter.y, playerCenter.z) ? player : null;
        }
    }

    private boolean canSee(World world, float x, float y, float z) {
        sightOrigin.set(x(), y() + getHeight() * 0.75f, z());
        sightDirection.set(x, y, z).sub(sightOrigin);
        float distance = sightDirection.len();
        return distance < 0.0001f
                || !Raycast.castOccluder(world, sightOrigin, sightDirection, distance, occluder).isHit();
    }

    private static boolean daylight(World world) {
        return world.worldTime().sunY() > 0.05f;
    }

    private void setSleeping(boolean sleeping) {
        if (this.sleeping == sleeping) {
            return;
        }
        this.sleeping = sleeping;
        mobVisualState().setAppearance(sleeping ? MobAppearance.SNOW_FOX_SLEEP : MobAppearance.SNOW_FOX);
        mobVisualState().setPose(sleeping ? MobVisualState.Pose.SLEEP : MobVisualState.Pose.IDLE, sleeping ? 1f : 0f);
    }

    private static boolean shelteredBySnowOrSpruce(World world, int x, float feetY, int z) {
        int feet = (int) Math.floor(feetY + 0.08f);
        int ground = (int) Math.floor(feetY - 0.08f);
        byte surface = world.getBlock(x, ground, z);
        if (surface == Block.SNOW_BLOCK.getId() || surface == Block.SNOW_LAYER.getId()
                || world.getBlock(x, feet, z) == Block.SNOW_LAYER.getId()) {
            return true;
        }
        for (int y = feet + 1; y <= feet + 7; y++) {
            if (world.getBlock(x, y, z) == Block.SPRUCE_LEAVES.getId()) {
                return true;
            }
        }
        return false;
    }

    private final class SleepGoal implements MobGoal {

        private static final int RADIUS = 6;
        private static final int SEARCH_BUDGET = 20;
        private static final int[] OFFSETS = nearbyOffsets();
        private int searchX = Integer.MIN_VALUE;
        private int searchY;
        private int searchZ;
        private int cursor;
        private float restX;
        private float restY;
        private float restZ;
        private double arriveBefore;

        private static int[] nearbyOffsets() {
            int diameter = 2 * RADIUS + 1;
            int[] pairs = new int[diameter * diameter * 2];
            int length = 0;
            for (int distance = 1; distance <= RADIUS * RADIUS; distance++) {
                for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                    for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                        if (dx * dx + dz * dz == distance) {
                            pairs[length++] = dx;
                            pairs[length++] = dz;
                        }
                    }
                }
            }
            return Arrays.copyOf(pairs, length);
        }

        @Override
        public int priority() { return 4; }

        @Override
        public int controls() { return MOVE | LOOK; }

        @Override
        public float retrySeconds() { return 0.16f + ThreadLocalRandom.current().nextFloat() * 0.07f; }

        private boolean safeToRest(World world) {
            return daylight(world) && seenPlayer == null && target() == null && !inWater()
                    && getHurtFlashTimer() <= 0f && getFireTimer() <= 0f;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            if (!safeToRest(world)) {
                searchX = Integer.MIN_VALUE;
                return false;
            }
            int x = (int) Math.floor(x());
            int y = (int) Math.floor(y());
            int z = (int) Math.floor(z());
            if (shelteredBySnowOrSpruce(world, x, y(), z)) {
                restX = x();
                restY = y();
                restZ = z();
                return true;
            }
            if (searchX != x || searchY != y || searchZ != z || cursor >= OFFSETS.length) {
                searchX = x;
                searchY = y;
                searchZ = z;
                cursor = 0;
            }
            for (int i = 0; i < SEARCH_BUDGET && cursor < OFFSETS.length; i++) {
                int candidateX = searchX + OFFSETS[cursor++];
                int candidateZ = searchZ + OFFSETS[cursor++];
                if (!shelteredBySnowOrSpruce(world, candidateX, searchY, candidateZ)) {
                    continue;
                }
                float feet = navigator().findStandableY(world, candidateX, searchY, candidateZ);
                if (Float.isFinite(feet) && shelteredBySnowOrSpruce(world, candidateX, feet, candidateZ)) {
                    restX = candidateX + 0.5f;
                    restY = feet;
                    restZ = candidateZ + 0.5f;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return safeToRest(world) && (sleeping
                    ? isOnGround() && shelteredBySnowOrSpruce(world, (int) Math.floor(x()), y(), (int) Math.floor(z()))
                    : ageSeconds() < arriveBefore);
        }

        @Override
        public void start(World world, MobEntity mob) {
            arriveBefore = ageSeconds() + 5;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            if (isOnGround() && shelteredBySnowOrSpruce(world, (int) Math.floor(x()), y(), (int) Math.floor(z()))) {
                stopMoving();
                setSleeping(true);
            } else {
                moveToward(world, restX, restY, restZ, 0.8f);
            }
        }

        @Override
        public void stop(World world, MobEntity mob) {
            setSleeping(false);
            stopMoving();
        }
    }

    private enum PouncePhase { APPROACH, CROUCH, AIRBORNE, FACEPLANT, DONE }

    private final class FoxPounceGoal implements MobGoal {

        private static final float LAUNCH_Y = 10.6f;
        private static final float GRAVITY = 26f;
        private static final float LAUNCH_RANGE_SQUARED = 5.6f * 5.6f;

        private static final float APPROACH_SECONDS = 6f;
        private static final float CROUCH_SECONDS = 0.35f;
        private static final float FACEPLANT_SECONDS = 0.6f;
        private static final float RECOVERY_SECONDS = 1.35f;
        private MobEntity prey;
        private PouncePhase phase = PouncePhase.DONE;
        private double phaseUntil;
        private double nextPounce;
        private boolean struck;

        @Override
        public int priority() { return 3; }

        @Override
        public int controls() { return MOVE | LOOK | JUMP; }

        @Override
        public float retrySeconds() { return 0.28f + ThreadLocalRandom.current().nextFloat() * 0.12f; }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            if (ageSeconds() < nextPounce || daylight(world) || seenPlayer != null || target() != null || inWater()) {
                return false;
            }
            prey = null;
            float best = PREY_RANGE * PREY_RANGE;
            for (int i = 0, count = world.entityCount(); i < count; i++) {
                if (!(world.entityAt(i) instanceof MobEntity candidate) || !isPrey(candidate) || !candidate.isAlive()) {
                    continue;
                }
                float dx = candidate.x() - x();
                float dy = candidate.y() - y();
                float dz = candidate.z() - z();
                float distance = dx * dx + dy * dy + dz * dz;
                if (distance <= best && canSee(world, candidate.x(),
                        candidate.y() + candidate.getHeight() * 0.5f, candidate.z())) {
                    best = distance;
                    prey = candidate;
                }
            }
            return prey != null;
        }

        private boolean isPrey(MobEntity candidate) {
            MobType type = candidate.type();
            return type == MobType.RABBIT || type == MobType.SNOW_RABBIT || type == MobType.CHICKEN;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            if (phase == PouncePhase.AIRBORNE) {
                return ageSeconds() < phaseUntil;
            }
            if (phase == PouncePhase.FACEPLANT) {
                return true;
            }
            if (phase == PouncePhase.DONE || prey == null || !prey.isAlive() || daylight(world) || inWater()) {
                return false;
            }
            if (phase == PouncePhase.APPROACH && ageSeconds() >= phaseUntil) {
                return false;
            }
            float dx = prey.x() - x();
            float dz = prey.z() - z();
            return dx * dx + dz * dz <= (PREY_RANGE + 2f) * (PREY_RANGE + 2f);
        }

        @Override
        public void start(World world, MobEntity mob) {
            phase = PouncePhase.APPROACH;
            phaseUntil = ageSeconds() + APPROACH_SECONDS;
            struck = false;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            switch (phase) {
                case APPROACH -> approach(world);
                case CROUCH -> aimAndLaunch(world);
                case AIRBORNE -> finishLeap(world);
                case FACEPLANT -> {
                    stopMoving();
                    if (ageSeconds() >= phaseUntil) {
                        phase = PouncePhase.DONE;
                    }
                }
                case DONE -> stopMoving();
            }
        }

        private void approach(World world) {
            float dx = prey.x() - x();
            float dz = prey.z() - z();
            if (isOnGround() && dx * dx + dz * dz <= LAUNCH_RANGE_SQUARED && Math.abs(prey.y() - y()) <= 1.6f
                    && canSee(world, prey.x(), prey.y() + prey.getHeight() * 0.5f, prey.z())) {
                phase = PouncePhase.CROUCH;
                phaseUntil = ageSeconds() + CROUCH_SECONDS;
                stopMoving();
                mobVisualState().setPose(MobVisualState.Pose.CROUCH, 0f);
            } else {
                moveToward(world, prey.x(), prey.y(), prey.z(), 0.85f);
            }
        }

        private void aimAndLaunch(World world) {
            stopMoving();
            lookAt(prey.x(), prey.y() + prey.getHeight() * 0.5f, prey.z());
            faceBody(prey.x(), prey.z());
            float remaining = (float) (phaseUntil - ageSeconds());
            if (remaining > 0f) {
                mobVisualState().setPose(MobVisualState.Pose.CROUCH, 1f - remaining / CROUCH_SECONDS);
                return;
            }
            float dx = prey.x() - x();
            float dz = prey.z() - z();
            float landing = navigator().findStandableY(world, (int) Math.floor(prey.x()),
                    (int) Math.floor(y()), (int) Math.floor(prey.z()));
            float discriminant = LAUNCH_Y * LAUNCH_Y - 2f * GRAVITY * (landing - y());
            if (!isOnGround() || !(discriminant > 0f) || dx * dx + dz * dz > LAUNCH_RANGE_SQUARED
                    || !canSee(world, prey.x(), prey.y() + prey.getHeight() * 0.5f, prey.z())) {
                phase = PouncePhase.DONE;
                return;
            }
            float flight = (LAUNCH_Y + (float) Math.sqrt(discriminant)) / GRAVITY;
            float horizontalTime = flight - 0.025f;
            queueLeap(dx / horizontalTime, LAUNCH_Y, dz / horizontalTime, flight);
            phase = PouncePhase.AIRBORNE;
            phaseUntil = ageSeconds() + flight + 0.65f;
            mobVisualState().setPose(MobVisualState.Pose.POUNCE, 1f);
        }

        private void finishLeap(World world) {
            boolean landed = isOnGround();
            if (!struck && prey != null && prey.isAlive() && velocity.y <= 0f) {
                float dx = prey.x() - x();
                float dz = prey.z() - z();
                float reach = getHalfWidth() + prey.getHalfWidth() + 0.18f;
                if (dx * dx + dz * dz <= reach * reach && y() <= prey.y() + prey.getHeight() + 0.2f
                        && y() + getHeight() >= prey.y()
                        && canSee(world, prey.x(), prey.y() + prey.getHeight() * 0.5f, prey.z())) {
                    struck = strikeMelee(world, prey, 2f, dx * 3f, dz * 3f);
                }
            }
            if (landed || inWater()) {
                int blockX = (int) Math.floor(x());
                int blockY = (int) Math.floor(y() + 0.08f);
                int blockZ = (int) Math.floor(z());
                if (landed && !struck && world.getBlock(blockX, blockY, blockZ) == Block.SNOW_LAYER.getId()
                        && world.getBlockState(blockX, blockY, blockZ) < 3) {
                    phase = PouncePhase.FACEPLANT;
                    phaseUntil = ageSeconds() + FACEPLANT_SECONDS;
                    mobVisualState().setPose(MobVisualState.Pose.FACEPLANT, 1f);
                } else {
                    phase = PouncePhase.DONE;
                }
            }
        }

        @Override
        public void stop(World world, MobEntity mob) {
            prey = null;
            phase = PouncePhase.DONE;
            nextPounce = ageSeconds() + RECOVERY_SECONDS;
            stopMoving();
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }
    }
}
