package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.core.Interactable;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoal;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.NeutralMob;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.FoodRegistry;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public final class Wolf extends NeutralMob implements Interactable {

    private static final float PACK_RANGE_SQUARED = 16f * 16f;

    private static final float PLAYER_PURSUIT_RANGE = 32f;
    private static final float PREY_PURSUIT_RANGE = 20f;

    private static final int MIN_ANGER_SECONDS = 20;
    private static final int MAX_ANGER_SECONDS = 39;

    private static final float TAME_CHANCE = 1f / 3f;
    private static final float TAMED_MAX_HEALTH = 20f;
    private static final float FOLLOW_START_DISTANCE_SQUARED = 10f * 10f;
    private static final float FOLLOW_STOP_DISTANCE_SQUARED = 3f * 3f;
    private static final float TELEPORT_DISTANCE_SQUARED = 24f * 24f;
    private static final float FOLLOW_SPEED_MULTIPLIER = 1.15f;

    private final Vector3 nearby = new Vector3();
    private float huntDelay;
    private float shakeRemaining;
    private boolean wasWet;

    private boolean tamed;
    private boolean sitting;
    private Player owner;

    public Wolf(float x, float y, float z) {
        super(MobType.WOLF, x, y, z, 0f, 0, false);
        setMoveSpeed(3f);
        MobGoals.addDefaults(goals(), type(), false);
        goals().add(new SitGoal());
        goals().add(new MobGoals.MeleeAttackGoal(4, 1.35f, 4f, 1.55f, 1f, PLAYER_PURSUIT_RANGE));
        goals().add(new FollowOwnerGoal());
    }

    @Override
    protected void updateGoals(World world, float dt) {
        if (tamed) {
            // Bảo vệ tuyệt đối: không bao giờ giữ chủ hoặc đồng đội cùng chủ làm mục tiêu
            LivingEntity currentTarget = target();
            if (currentTarget == owner || (currentTarget instanceof Wolf otherWolf
                    && otherWolf.isTamed() && otherWolf.owner == owner)) {
                setTarget(null);
            }
            if (sitting) {
                setTarget(null);
                stopMoving();
            } else {
                LivingEntity prey = target();
                float range = prey instanceof Player ? PLAYER_PURSUIT_RANGE : PREY_PURSUIT_RANGE;
                if (prey != null && distanceSquared(prey) > range * range) {
                    setTarget(null);
                }
                if (owner != null && owner.isAlive() && distanceSquared(owner) > TELEPORT_DISTANCE_SQUARED) {
                    teleportNearOwner(world);
                }
            }
        } else {
            huntDelay -= dt;
            LivingEntity prey = target();
            float range = prey instanceof Player ? PLAYER_PURSUIT_RANGE : PREY_PURSUIT_RANGE;
            if (prey != null && distanceSquared(prey) > range * range) {
                setTarget(null);
            }
            if (target() == null && huntDelay <= 0f) {
                huntDelay = 0.5f;
                setTarget(findPrey(world));
            }
        }
        super.updateGoals(world, dt);

        if (inWater()) {
            wasWet = true;
            shakeRemaining = 0f;
        } else if (wasWet && onGround) {
            wasWet = false;
            shakeRemaining = 0.85f;
        }
        updateAppearance();
        Player player = world.getPlayer();
        if (tamed && sitting) {
            shakeRemaining = 0f;
            mobVisualState().setPose(MobVisualState.Pose.SIT, 1f);
        } else if (target() instanceof Player) {
            shakeRemaining = 0f;
            mobVisualState().setPose(MobVisualState.Pose.ANGRY, 1f);
        } else if (shakeRemaining > 0f) {
            stopMoving();
            shakeRemaining = Math.max(0f, shakeRemaining - dt);
            mobVisualState().setPose(MobVisualState.Pose.SHAKE, shakeRemaining / 0.85f);
        } else if (target() == null && player != null && player.isAlive() && distanceSquared(player) <= 25f) {
            lookAt(nearby.x, nearby.y, nearby.z);
            mobVisualState().setPose(MobVisualState.Pose.TILT_HEAD, 1f);
        } else {
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }
    }

    @Override
    public boolean onInteract(World world, Player player, Item heldItem) {
        if (!isAlive() || player == null || !player.isAlive()) {
            return false;
        }
        boolean handled = interactWithPlayer(player, heldItem == null ? Item.NONE : heldItem);
        if (handled && world != null && world.getAudio() != null) {
            world.getAudio().playEffect(AudioManager.Effect.CLICK, 0.35f);
        }
        return handled;
    }

    public boolean interactWithPlayer(Player player, Item heldItem) {
        return interactWithPlayer(player, heldItem, ThreadLocalRandom.current().nextFloat());
    }

    public boolean interactWithPlayer(Player player, Item heldItem, float rollForTest) {
        if (!isAlive() || player == null || !player.isAlive()) {
            return false;
        }
        Hotbar hotbar = player.getHotbar();
        if (!tamed) {
            // Sói hoang đang tấn công chính người chơi này thì không cho phép thuần hóa
            if (heldItem != Item.BONE || target() == player) {
                return false;
            }
            if (hotbar != null && hotbar.getSelectedItem() == Item.BONE && hotbar.getSelectedCount() > 0) {
                hotbar.consumeSelectedItemStack();
            }
            if (rollForTest < TAME_CHANCE) {
                tamed = true;
                owner = player;
                sitting = false;
                setPersistent(true);
                setTarget(null);
                stopMoving();
                setMaxHealth(TAMED_MAX_HEALTH, true);
                updateAppearance();
                mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
            }
            return true;
        }

        // Sau khi thuần hóa, chỉ chủ sở hữu mới có quyền ra lệnh ngồi/đứng hoặc cho ăn hồi máu
        if (owner != null && player != owner) {
            return false;
        }
        if (heldItem == Item.FLINT_AND_STEEL) {
            return false;
        }
        if (getHealth() < getMaxHealth() && isWolfFood(heldItem)) {
            FoodRegistry.FoodSpec spec = FoodRegistry.of(heldItem);
            if (spec != null) {
                if (hotbar != null && hotbar.getSelectedItem() == heldItem && hotbar.getSelectedCount() > 0) {
                    hotbar.consumeSelectedItemStack();
                }
                heal(spec.nutrition());
                return true;
            }
        }
        sitting = !sitting;
        if (sitting) {
            setTarget(null);
            stopMoving();
            mobVisualState().setPose(MobVisualState.Pose.SIT, 1f);
        } else {
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }
        return true;
    }

    public void onOwnerAttackOrHurt(LivingEntity threat) {
        if (!tamed || !isAlive() || sitting || threat == null || !threat.isAlive()
                || threat == this || threat == owner) {
            return;
        }
        if (threat instanceof Wolf otherWolf && otherWolf.isTamed() && otherWolf.owner == owner) {
            return;
        }
        enrage(threat, MAX_ANGER_SECONDS);
    }

    public boolean isTamed() {
        return tamed;
    }

    public boolean isSitting() {
        return sitting;
    }

    public Player getOwner() {
        return owner;
    }

    private MobEntity findPrey(World world) {
        MobEntity nearest = null;
        float best = PACK_RANGE_SQUARED;
        for (int index = 0, count = world.entityCount(); index < count; index++) {
            if (!(world.entityAt(index) instanceof MobEntity mob) || !mob.isAlive()) {
                continue;
            }
            boolean prey = switch (mob.type()) {
                case RABBIT, SNOW_RABBIT, SNOW_FOX, SHEEP, SKELETON, STRAY -> true;
                default -> false;
            };
            if (prey) {
                float distance = distanceSquared(mob);
                if (distance <= best) {
                    nearest = mob;
                    best = distance;
                }
            }
        }
        return nearest;
    }

    @Override
    public boolean damage(World world, float amount, DamageSource source, Entity attacker,
                          float knockbackX, float knockbackZ) {
        boolean applied = super.damage(world, amount, source, attacker, knockbackX, knockbackZ);
        if (!applied) {
            return false;
        }
        if (tamed) {
            if (attacker == owner || (attacker instanceof Wolf otherWolf
                    && otherWolf.isTamed() && otherWolf.owner == owner)) {
                if (target() == attacker) {
                    setTarget(null);
                }
                updateAppearance();
                return true;
            }
            if (isAlive() && attacker instanceof LivingEntity living && living.isAlive()) {
                if (sitting) {
                    sitting = false;
                    mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
                }
                enrage(living, ThreadLocalRandom.current().nextInt(MIN_ANGER_SECONDS, MAX_ANGER_SECONDS + 1));
            }
            updateAppearance();
            return true;
        }
        if (world != null && attacker instanceof Player player && player.isAlive()) {
            if (isAlive()) {
                defendPack(world, player);
            }
            for (int index = 0, count = world.entityCount(); index < count; index++) {
                if (world.entityAt(index) instanceof Wolf wolf && wolf != this && !wolf.isTamed()
                        && wolf.isAlive() && distanceSquared(wolf) <= PACK_RANGE_SQUARED) {
                    wolf.defendPack(world, player);
                }
            }
        }
        return true;
    }

    private void defendPack(World world, Player player) {
        if (mobVisualState().appearance() != MobAppearance.WOLF_SNOWY_ANGRY) {
            playSound(world, MobSoundEvent.WOLF_GROWL);
        }
        enrage(player, ThreadLocalRandom.current().nextInt(MIN_ANGER_SECONDS, MAX_ANGER_SECONDS + 1));
        mobVisualState().setPose(MobVisualState.Pose.ANGRY, 1f);
        updateAppearance();
    }

    private void updateAppearance() {
        boolean angryAtPlayer = target() instanceof Player && (!tamed || target() != owner);
        mobVisualState().setAppearance(angryAtPlayer
                ? MobAppearance.WOLF_SNOWY_ANGRY : MobAppearance.WOLF_SNOWY);
    }

    private void teleportNearOwner(World world) {
        if (world == null || owner == null || !owner.isAlive()) {
            return;
        }
        owner.copyPosition(nearby);
        int baseX = (int) Math.floor(nearby.x);
        int baseY = (int) Math.floor(nearby.y);
        int baseZ = (int) Math.floor(nearby.z);

        for (int radius = 1; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    if (tryTeleportToColumn(world, baseX + dx, baseY, baseZ + dz)) {
                        return;
                    }
                }
            }
        }
        tryTeleportToColumn(world, baseX, baseY, baseZ);
    }

    private boolean tryTeleportToColumn(World world, int tx, int baseY, int tz) {
        if (!world.isInsideWorld(tx, 0, tz)) {
            return false;
        }
        float feetY = navigator().findStandableY(world, tx, baseY, tz);
        if (!Float.isFinite(feetY)) {
            return false;
        }
        int belowY = (int) Math.floor(feetY - 0.05f);
        int footBlockY = (int) Math.floor(feetY + 0.1f);
        if (world.getBlock(tx, belowY, tz) == Block.WATER.getId()
                || world.getBlock(tx, footBlockY, tz) == Block.WATER.getId()) {
            return false;
        }
        setPosition(tx + 0.5f, feetY, tz + 0.5f);
        stopMotion();
        stopMoving();
        LivingEntity prey = target();
        if (prey != null && distanceSquared(prey) > PREY_PURSUIT_RANGE * PREY_PURSUIT_RANGE) {
            setTarget(null);
        }
        return true;
    }

    private static boolean isWolfFood(Item item) {
        return item == Item.BEEF || item == Item.COOKED_BEEF
                || item == Item.PORKCHOP || item == Item.COOKED_PORKCHOP
                || item == Item.MUTTON || item == Item.COOKED_MUTTON
                || item == Item.CHICKEN || item == Item.COOKED_CHICKEN
                || item == Item.RABBIT || item == Item.COOKED_RABBIT
                || item == Item.ROTTEN_FLESH;
    }

    private float distanceSquared(LivingEntity other) {
        return other.copyCenterPosition(nearby).dst2(x(), y() + height * 0.5f, z());
    }

    private final class SitGoal implements MobGoal {
        @Override
        public int priority() {
            return 1;
        }

        @Override
        public int controls() {
            return MOVE;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return tamed && sitting;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return tamed && sitting;
        }

        @Override
        public void start(World world, MobEntity mob) {
            mob.stopMoving();
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            mob.stopMoving();
        }

        @Override
        public void stop(World world, MobEntity mob) {
        }
    }

    private final class FollowOwnerGoal implements MobGoal {
        private final Vector3 ownerCenter = new Vector3();

        @Override
        public int priority() {
            return 5;
        }

        @Override
        public int controls() {
            return MOVE | LOOK;
        }

        @Override
        public boolean canStart(World world, MobEntity mob) {
            return tamed && !sitting && owner != null && owner.isAlive()
                    && target() == null && distanceSquared(owner) > FOLLOW_START_DISTANCE_SQUARED;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity mob) {
            return tamed && !sitting && owner != null && owner.isAlive()
                    && target() == null && distanceSquared(owner) > FOLLOW_STOP_DISTANCE_SQUARED;
        }

        @Override
        public void start(World world, MobEntity mob) {
        }

        @Override
        public void tick(World world, MobEntity mob, float dt) {
            if (owner == null || !owner.isAlive()) {
                return;
            }
            owner.copyCenterPosition(ownerCenter);
            float feetY = ownerCenter.y - owner.getHeight() * 0.5f;
            mob.lookAt(ownerCenter.x, feetY + owner.getHeight() * 0.8f, ownerCenter.z);
            mob.moveToward(world, ownerCenter.x, feetY, ownerCenter.z, FOLLOW_SPEED_MULTIPLIER);
        }

        @Override
        public void stop(World world, MobEntity mob) {
            mob.stopMoving();
        }
    }
}
