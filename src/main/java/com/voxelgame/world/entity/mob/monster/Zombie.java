package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.HostileMob;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public class Zombie extends HostileMob {

    private static final float WALK_SPEED = 2.3f;
    private static final float BABY_SPEED_MULTIPLIER = 1.5f;
    private static final float BABY_DIMENSIONS_SCALE = 0.5f;
    private static final float TARGET_RANGE = 35f;
    private static final float HELP_RANGE_SQUARED = 16f * 16f;
    private static final int BABY_CHANCE_DIVISOR = 20;

    private final Vector3 candidateCenter = new Vector3();

    public Zombie(float x, float y, float z) {
        this(x, y, z, rollsBaby());
    }

    public Zombie(float x, float y, float z, boolean baby) {
        this(MobType.ZOMBIE, x, y, z, baby);
    }

    protected Zombie(MobType type, float x, float y, float z, boolean baby) {
        super(type, x, y, z, 2f, 0, false, baby ? BABY_DIMENSIONS_SCALE : 1f);
        setBaby(baby);
        setMoveSpeed(baby ? WALK_SPEED * BABY_SPEED_MULTIPLIER : WALK_SPEED);
        MobGoals.addDefaults(goals(), type, false);
        goals().add(new MobGoals.MeleeAttackGoal(4, 1f, 3f, 0.95f, 1f, TARGET_RANGE));
    }

    protected static boolean rollsBaby() {
        return ThreadLocalRandom.current().nextInt(BABY_CHANCE_DIVISOR) == 0;
    }

    @Override
    protected void updateGoals(World world, float dt) {
        if (!inTargetRange(target())) {
            Player player = world.getPlayer();
            setTarget(inTargetRange(player) ? player : null);
        }
        super.updateGoals(world, dt);
    }

    private boolean inTargetRange(LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive()) {
            return false;
        }
        candidate.copyCenterPosition(candidateCenter);
        return candidateCenter.dst2(x(), y() + getHeight() * 0.5f, z()) <= TARGET_RANGE * TARGET_RANGE;
    }

    @Override
    public boolean damage(World world, float amount, DamageSource source, Entity attacker,
                          float knockbackX, float knockbackZ) {
        if (!super.damage(world, amount, source, attacker, knockbackX, knockbackZ)) {
            return false;
        }
        if (world != null && attacker instanceof LivingEntity living && living != this && living.isAlive()) {
            for (int i = 0; i < world.entityCount(); i++) {
                if (world.entityAt(i) instanceof Zombie ally && ally != this && ally != living
                        && ally.type() == MobType.ZOMBIE && ally.isAlive()
                        && (ally.target() == null || !ally.target().isAlive()) && isNearbyAlly(ally)) {
                    ally.setTarget(living);
                }
            }
        }
        return true;
    }

    private boolean isNearbyAlly(Zombie ally) {
        float dx = ally.x() - x();
        float dy = ally.y() - y();
        float dz = ally.z() - z();
        return dx * dx + dy * dy + dz * dz <= HELP_RANGE_SQUARED;
    }
}
