package com.voxelgame.world.entity.mob.ai;

import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.MobAttitude;
import com.voxelgame.world.entity.mob.MobCategory;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.monster.Zombie;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.math.Vector3;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

public final class MobGoals {

    private static final int DESTINATION_ATTEMPTS = 12;

    private MobGoals() {
    }

    public static void addDefaults(MobGoalSelector selector, MobType type) {
        addDefaults(selector, type, true);
    }

    public static void addDefaults(MobGoalSelector selector, MobType type, boolean includeMelee) {
        selector.add(new FloatInWaterGoal(0));
        if (type.burnsInSunlight()) {
            selector.add(new SunlightShelterGoal(1));
        }
        if (type.attitude() == MobAttitude.PASSIVE) {
            selector.add(new PanicGoal(2));
        } else if (includeMelee) {
            selector.add(new MeleeAttackGoal(4, 1.2f, 2f, 0.95f, 1f, 20f));
        }
        switch (type) {
            case SKELETON, STRAY -> selector.add(new FleeEntityGoal(3, 6f, 1.25f,
                    entity -> entity instanceof MobEntity animal && animal.type() == MobType.WOLF));
            case RABBIT, SNOW_RABBIT -> {
                selector.add(new FleeEntityGoal(3, 8f, 1.25f, entity ->
                        (entity instanceof Player player && !holdsItem(player, MobGoals::isRabbitLure))
                        || (entity instanceof MobEntity animal
                        && (animal.type() == MobType.WOLF || animal.type().category() == MobCategory.MONSTER))));
                selector.add(new TemptFollowGoal(5, MobGoals::isRabbitLure, 10f, 0.8f));
            }
            case SNOW_FOX -> selector.add(new FleeEntityGoal(3, 8f, 1.25f,
                    entity -> entity instanceof Player player && !player.isSneaking()));
            case CAMEL -> selector.add(new TemptFollowGoal(5, Block.CACTUS, 10f, 0.85f));
            default -> {
                // Các loài còn lại dùng nhóm mục tiêu chung ở trên
            }
        }
        selector.add(new WanderGoal(6, 9, 0.7f));
        selector.add(new LookAtPlayerGoal(7, 8f));
        selector.add(new RandomLookAroundGoal(8));
    }

    private static float distanceSquared(MobEntity mob, Vector3 center) {
        float dx = center.x - mob.x();
        float dy = center.y - (mob.y() + mob.getHeight() * 0.5f);
        float dz = center.z - mob.z();
        return dx * dx + dy * dy + dz * dz;
    }

    private static boolean isRabbitLure(Item item) {
        return item == Item.CARROT || item == Item.of(Block.DANDELION);
    }

    private static boolean holdsItem(Player player, Predicate<Item> matches) {
        return player.getHotbar().getSelectedCount() > 0 && matches.test(player.getHotbar().getSelectedItem());
    }

    private static int floor(float value) {
        return (int) Math.floor(value);
    }

    private abstract static class Goal implements MobGoal {
        private final int priority;
        private final int controls;

        private Goal(int priority, int controls) {
            this.priority = priority;
            this.controls = controls;
        }

        @Override
        public final int priority() {
            return priority;
        }

        @Override
        public final int controls() {
            return controls;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return canStart(world, mob);
        }

        @Override
        public void start(World world, MobEntity mob) {
        }

        @Override
        public void stop(World world, MobEntity mob) {
        }
    }

    private abstract static class MovementGoal extends Goal {

        private MovementGoal(int priority, int extraControls) {
            super(priority, MOVE | extraControls);
        }

        @Override
        public void stop(World world, MobEntity mob) {
            mob.stopMoving();
        }
    }

    private static final class Destination {
        private float x;
        private float y;
        private float z;

        private void set(int x, float y, int z) {
            this.x = x + 0.5f;
            this.y = y;
            this.z = z + 0.5f;
        }

        private boolean sample(World world, MobEntity mob, int radius, float awayX, float awayZ) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            int baseX = floor(mob.x());
            int baseY = floor(mob.y());
            int baseZ = floor(mob.z());
            boolean directional = Math.abs(awayX) + Math.abs(awayZ) > 0.001f;
            float bestAlignment = 0f;
            boolean found = false;
            for (int i = 0; i < DESTINATION_ATTEMPTS; i++) {
                int dx = random.nextInt(-radius, radius + 1);
                int dz = random.nextInt(-radius, radius + 1);
                int distance = dx * dx + dz * dz;
                if (distance < 4 || distance > radius * radius) {
                    continue;
                }
                float alignment = dx * awayX + dz * awayZ;
                if (directional && alignment <= bestAlignment) {
                    continue;
                }
                float feetY = mob.navigator().findStandableY(world, baseX + dx, baseY, baseZ + dz);
                if (Float.isFinite(feetY)) {
                    set(baseX + dx, feetY, baseZ + dz);
                    if (!directional) {
                        return true;
                    }
                    bestAlignment = alignment;
                    found = true;
                }
            }
            return found;
        }

        private boolean reached(MobEntity mob) {
            float dx = x - mob.x();
            float dz = z - mob.z();
            return dx * dx + dz * dz <= 0.16f && Math.abs(y - mob.y()) <= 1f;
        }

        private void move(World world, MobEntity mob, float speed) {
            mob.moveToward(world, x, y, z, speed);
        }
    }

    public static final class FloatInWaterGoal extends Goal {

        public FloatInWaterGoal(int priority) {
            super(priority, JUMP);
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return mob.inWater();
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            mob.requestFloat();
        }
    }

    public static final class SunlightShelterGoal extends MovementGoal {

        private static final int SEARCH_RADIUS = 7;
        private static final int CELLS_PER_SEARCH = 20;
        private static final float MAX_ROUTE_SECONDS = 5f;
        private static final float CLOSE_COMBAT_RANGE_SQUARED = 8f * 8f;
        private static final int[] OFFSETS = sortedOffsets();

        private final Destination destination = new Destination();
        private int originX;
        private int originY;
        private int originZ;
        private int nextOffset;
        private float remaining;
        private boolean searching;
        private final Vector3 combatTarget = new Vector3();

        public SunlightShelterGoal(int priority) {
            super(priority, 0);
        }

        private static int[] sortedOffsets() {
            int limit = SEARCH_RADIUS * SEARCH_RADIUS;
            int[] pairs = new int[2 * ((2 * SEARCH_RADIUS + 1) * (2 * SEARCH_RADIUS + 1) - 1)];
            int size = 0;
            for (int distance = 1; distance <= limit; distance++) {
                for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
                    for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                        if (dx * dx + dz * dz == distance) {
                            pairs[size++] = dx;
                            pairs[size++] = dz;
                        }
                    }
                }
            }
            return Arrays.copyOf(pairs, size);
        }

        @Override
        public float retrySeconds() {
            return 0.10f + ThreadLocalRandom.current().nextFloat() * 0.04f;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            if (!needsShelter(world, mob)) {
                searching = false;
                return false;
            }
            int mobX = floor(mob.x());
            int mobY = floor(mob.y());
            int mobZ = floor(mob.z());
            if (!searching || Math.abs(mobX - originX) > 2 || Math.abs(mobY - originY) > 1
                    || Math.abs(mobZ - originZ) > 2) {
                originX = mobX;
                originY = mobY;
                originZ = mobZ;
                nextOffset = 0;
                searching = true;
            }
            for (int i = 0; i < CELLS_PER_SEARCH && nextOffset < OFFSETS.length; i++) {
                int x = originX + OFFSETS[nextOffset++];
                int z = originZ + OFFSETS[nextOffset++];
                float feetY = findShelter(world, mob, x, z);
                if (Float.isFinite(feetY)) {
                    destination.set(x, feetY, z);
                    return true;
                }
            }
            searching = nextOffset < OFFSETS.length;
            return false;
        }

        private float findShelter(World world, MobEntity mob, int x, int z) {
            boolean water = false;
            for (int y = originY; y >= originY - 3 && !water; y--) {
                water = world.getBlock(x, y, z) == Block.WATER.getId();
            }
            float headOffset = mob.getHeight();
            if (!water && !world.hasWeatherRoof(x, originY - 3 + headOffset, z)) {
                return Float.NaN;
            }
            float feetY = mob.navigator().findStandableY(world, x, originY, z);
            if (!Float.isFinite(feetY)) {
                return Float.NaN;
            }
            return world.getBlock(x, floor(feetY + 0.1f), z) == Block.WATER.getId()
                    || world.hasWeatherRoof(x, feetY + headOffset, z) ? feetY : Float.NaN;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return remaining > 0f && !destination.reached(mob) && needsShelter(world, mob);
        }

        private boolean needsShelter(World world, MobEntity mob) {
            if (!mob.burnsInSunlight() || mob.getFireTimer() <= 0f || !mob.isSunExposed(world)) {
                return false;
            }
            LivingEntity target = mob.target();
            return !(mob instanceof Zombie) || target == null || !target.isAlive()
                    || distanceSquared(mob, target.copyCenterPosition(combatTarget)) > CLOSE_COMBAT_RANGE_SQUARED;
        }

        @Override
        public void start(World world, MobEntity mob) {
            remaining = MAX_ROUTE_SECONDS;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            remaining -= dt;
            destination.move(world, mob, 1.1f);
        }
    }

    public static final class PanicGoal extends MovementGoal {

        private static final int RADIUS = 7;
        private final Destination destination = new Destination();
        private final Vector3 attackerCenter = new Vector3();

        public PanicGoal(int priority) {
            super(priority, 0);
        }

        @Override
        public float retrySeconds() {
            return 0.15f;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return mob.panicTime() > 0f && findEscape(world, mob);
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return mob.panicTime() > 0f;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            if (!destination.reached(mob) || findEscape(world, mob)) {
                destination.move(world, mob, 1.25f);
            } else {
                mob.stopMoving();
            }
        }

        private boolean findEscape(World world, MobEntity mob) {
            Entity attacker = mob.lastAttacker();
            if (attacker != null) {
                attacker.copyCenterPosition(attackerCenter);
                if (destination.sample(world, mob, RADIUS, mob.x() - attackerCenter.x, mob.z() - attackerCenter.z)) {
                    return true;
                }
            }
            return destination.sample(world, mob, RADIUS, 0f, 0f);
        }
    }

    public static final class FleeEntityGoal extends MovementGoal {
        private final float rangeSquared;
        private final int escapeRadius;
        private final float speed;
        private final Predicate<LivingEntity> matches;
        private final Vector3 center = new Vector3();
        private final Destination destination = new Destination();
        private LivingEntity threat;
        private float repathDelay;

        public FleeEntityGoal(int priority, float range, float speedMultiplier, Predicate<LivingEntity> matches) {
            super(priority, 0);
            rangeSquared = range * range;
            escapeRadius = Math.max(3, Math.min(10, (int) Math.ceil(range)));
            speed = speedMultiplier;
            this.matches = Objects.requireNonNull(matches);
        }

        @Override
        public float retrySeconds() {
            return 0.20f + ThreadLocalRandom.current().nextFloat() * 0.10f;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            LivingEntity closest = null;
            float bestDistance = rangeSquared;
            Player player = world.getPlayer();
            if (player != null && player.isAlive() && matches.test(player)) {
                player.copyCenterPosition(center);
                float distance = distanceSquared(mob, center);
                if (distance <= bestDistance) {
                    bestDistance = distance;
                    closest = player;
                }
            }
            for (int i = 0, count = world.entityCount(); i < count; i++) {
                if (!(world.entityAt(i) instanceof LivingEntity other) || other == mob || other == player
                        || !other.isAlive() || !matches.test(other)) {
                    continue;
                }
                other.copyCenterPosition(center);
                float distance = distanceSquared(mob, center);
                if (distance <= bestDistance) {
                    bestDistance = distance;
                    closest = other;
                }
            }
            if (closest == null) {
                return false;
            }
            closest.copyCenterPosition(center);
            if (!destination.sample(world, mob, escapeRadius, mob.x() - center.x, mob.z() - center.z)) {
                return false;
            }
            threat = closest;
            return true;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            if (threat == null || !threat.isAlive() || !matches.test(threat)) {
                return false;
            }
            threat.copyCenterPosition(center);
            return distanceSquared(mob, center) <= rangeSquared;
        }

        @Override
        public void start(World world, MobEntity mob) {
            repathDelay = 0.45f;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            repathDelay -= dt;
            if (repathDelay <= 0f) {
                threat.copyCenterPosition(center);
                destination.sample(world, mob, escapeRadius, mob.x() - center.x, mob.z() - center.z);
                repathDelay = 0.45f;
            }
            if (destination.reached(mob)) {
                mob.stopMoving();
            } else {
                destination.move(world, mob, speed);
            }
        }

        @Override
        public void stop(World world, MobEntity mob) {
            threat = null;
            super.stop(world, mob);
        }
    }

    public static final class MeleeAttackGoal extends MovementGoal {
        private final float speed;
        private final float damage;
        private final float reach;
        private final float cooldownSeconds;
        private final float rangeSquared;
        private final Vector3 targetCenter = new Vector3();
        private final Vector3 origin = new Vector3();
        private final Vector3 direction = new Vector3();
        private final Raycast.HitResult occluder = Raycast.HitResult.miss();
        private double nextAttack;

        public MeleeAttackGoal(int priority, float speedMultiplier, float damage, float reach,
                               float cooldownSeconds, float maxPursuitRange) {
            super(priority, LOOK);
            speed = speedMultiplier;
            this.damage = damage;
            this.reach = reach;
            this.cooldownSeconds = cooldownSeconds;
            rangeSquared = maxPursuitRange * maxPursuitRange;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            LivingEntity target = mob.target();
            if (target == null || target == mob || !target.isAlive()) {
                return false;
            }
            target.copyCenterPosition(targetCenter);
            return distanceSquared(mob, targetCenter) <= rangeSquared;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            LivingEntity target = mob.target();
            if (target == null || !target.isAlive()) {
                return;
            }
            target.copyCenterPosition(targetCenter);
            float targetY = targetCenter.y - target.getHeight() * 0.5f;
            mob.lookAt(targetCenter.x, targetY + target.getHeight() * 0.8f, targetCenter.z);
            float dx = targetCenter.x - mob.x();
            float dz = targetCenter.z - mob.z();
            float horizontalSquared = dx * dx + dz * dz;
            float allowed = reach + mob.getHalfWidth() + target.getHalfWidth();
            if (horizontalSquared > allowed * allowed || !inVerticalReach(mob, target, targetY)
                    || !canHit(world, mob)) {
                mob.moveToward(world, targetCenter.x, targetY, targetCenter.z, speed);
                return;
            }
            mob.stopMoving();
            double now = mob.ageSeconds();
            if (now >= nextAttack) {
                nextAttack = now + cooldownSeconds;
                float push = horizontalSquared > 0.000001f ? 2f / (float) Math.sqrt(horizontalSquared) : 0f;
                mob.strikeMelee(world, target, damage, dx * push, dz * push);
            }
        }

        private boolean inVerticalReach(MobEntity mob, LivingEntity target, float targetY) {
            return targetY - (mob.y() + mob.getHeight()) <= reach
                    && mob.y() - (targetY + target.getHeight()) <= reach;
        }

        private boolean canHit(World world, MobEntity mob) {
            origin.set(mob.x(), mob.y() + mob.getHeight() * 0.62f, mob.z());
            direction.set(targetCenter).sub(origin);
            float length = direction.len();
            return length <= 0.0001f || !Raycast.castOccluder(world, origin, direction, length, occluder).isHit();
        }
    }

    public static final class TemptFollowGoal extends MovementGoal {

        private static final float STOP_DISTANCE_SQUARED = 2.25f;
        private final Predicate<Item> lureMatches;
        private final float rangeSquared;
        private final float speed;
        private final Vector3 center = new Vector3();

        public TemptFollowGoal(int priority, Block lure, float range, float speedMultiplier) {
            this(priority, item -> item == Item.of(Objects.requireNonNull(lure)), range, speedMultiplier);
        }

        public TemptFollowGoal(int priority, Item lure, float range, float speedMultiplier) {
            this(priority, item -> item == Objects.requireNonNull(lure), range, speedMultiplier);
        }

        public TemptFollowGoal(int priority, Predicate<Item> lureMatches, float range, float speedMultiplier) {
            super(priority, LOOK);
            this.lureMatches = Objects.requireNonNull(lureMatches);
            rangeSquared = range * range;
            speed = speedMultiplier;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            Player player = world.getPlayer();
            if (player == null || !player.isAlive() || !holdsItem(player, lureMatches)) {
                return false;
            }
            player.copyCenterPosition(center);
            return distanceSquared(mob, center) <= rangeSquared;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            Player player = world.getPlayer();
            player.copyCenterPosition(center);
            float feetY = center.y - player.getHeight() * 0.5f;
            mob.lookAt(center.x, feetY + player.getHeight() * 0.8f, center.z);
            float dx = center.x - mob.x();
            float dz = center.z - mob.z();
            if (dx * dx + dz * dz <= STOP_DISTANCE_SQUARED && Math.abs(feetY - mob.y()) <= 1f) {
                mob.stopMoving();
            } else {
                mob.moveToward(world, center.x, feetY, center.z, speed);
            }
        }
    }

    public static final class WanderGoal extends MovementGoal {

        private static final float MIN_INITIAL_WAIT = 0.75f;
        private final Destination destination = new Destination();
        private final int radius;
        private final float speed;
        private double nextMove = MIN_INITIAL_WAIT + ThreadLocalRandom.current().nextFloat() * 2f;
        private double deadline;

        public WanderGoal(int priority, int radius, float speedMultiplier) {
            super(priority, 0);
            this.radius = Math.max(2, radius);
            speed = speedMultiplier;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            double now = mob.ageSeconds();
            if (now < nextMove) {
                return false;
            }
            if (!destination.sample(world, mob, radius, 0f, 0f)) {
                nextMove = now + 2f;
                return false;
            }
            return true;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return mob.ageSeconds() < deadline && !destination.reached(mob);
        }

        @Override
        public void start(World world, MobEntity mob) {
            deadline = mob.ageSeconds() + radius / Math.max(0.5f, mob.moveSpeed() * speed) + 2f;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            destination.move(world, mob, speed);
        }

        @Override
        public void stop(World world, MobEntity mob) {
            nextMove = mob.ageSeconds() + 2f + ThreadLocalRandom.current().nextFloat() * 3f;
            super.stop(world, mob);
        }
    }

    public static final class LookAtPlayerGoal extends Goal {
        private final float rangeSquared;
        private final Vector3 center = new Vector3();
        private float eyeY;
        private double lookUntil;
        private double nextLook;

        public LookAtPlayerGoal(int priority, float range) {
            super(priority, LOOK);
            rangeSquared = range * range;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return mob.ageSeconds() >= nextLook && playerInRange(world, mob);
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return mob.ageSeconds() < lookUntil && playerInRange(world, mob);
        }

        private boolean playerInRange(World world, MobEntity mob) {
            Player player = world.getPlayer();
            if (player == null || !player.isAlive()) {
                return false;
            }
            player.copyCenterPosition(center);
            eyeY = center.y + player.getHeight() * 0.3f;
            return distanceSquared(mob, center) <= rangeSquared;
        }

        @Override
        public void start(World world, MobEntity mob) {
            lookUntil = mob.ageSeconds() + 2f + ThreadLocalRandom.current().nextFloat() * 3f;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            mob.lookAt(center.x, eyeY, center.z);
        }

        @Override
        public void stop(World world, MobEntity mob) {
            nextLook = mob.ageSeconds() + 1f + ThreadLocalRandom.current().nextFloat() * 2f;
        }
    }

    public static final class RandomLookAroundGoal extends Goal {
        private float lookX;
        private float lookY;
        private float lookZ;
        private double lookUntil;
        private double nextLook = 0.5f + ThreadLocalRandom.current().nextFloat() * 2f;

        public RandomLookAroundGoal(int priority) {
            super(priority, LOOK);
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return mob.ageSeconds() >= nextLook;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return mob.ageSeconds() < lookUntil;
        }

        @Override
        public void start(World world, MobEntity mob) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            double angle = random.nextDouble(2 * Math.PI);
            lookX = (float) Math.cos(angle) * 5f;
            lookY = mob.getHeight() * 0.8f + random.nextFloat() * 0.8f - 0.4f;
            lookZ = (float) Math.sin(angle) * 5f;
            lookUntil = mob.ageSeconds() + 0.75f + random.nextFloat() * 1.5f;
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            mob.lookAt(mob.x() + lookX, mob.y() + lookY, mob.z() + lookZ);
        }

        @Override
        public void stop(World world, MobEntity mob) {
            nextLook = mob.ageSeconds() + 1f + ThreadLocalRandom.current().nextFloat() * 3f;
        }
    }
}
