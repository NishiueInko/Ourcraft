package com.voxelgame.entity.projectile;

import com.voxelgame.engine.MobAppearance;
import com.voxelgame.engine.World;
import com.voxelgame.entity.Entity;
import com.voxelgame.entity.LivingEntity;
import com.voxelgame.entity.mob.Chicken;

import java.util.concurrent.ThreadLocalRandom;

public final class ThrownEggEntity extends ProjectileEntity {

    public static final float GRAVITY = 14f;

    public static final int ROLL_RANGE = 256;

    private static final float RADIUS = 0.125f;
    private static final float LIFETIME = 10f;

    private int forcedRollForTest = -1;

    public ThrownEggEntity(World world, LivingEntity owner, float x, float y, float z,
                           float vx, float vy, float vz) {
        this((Entity) owner, x, y, z, vx, vy, vz);
    }

    public ThrownEggEntity(Entity owner, float x, float y, float z, float vx, float vy, float vz) {
        super(owner, x, y, z, vx, vy, vz, RADIUS, GRAVITY, LIFETIME, MobAppearance.POTION);
    }

    public static int rollChickCount(int roll) {
        int normalized = Math.floorMod(roll, ROLL_RANGE);
        if (normalized % 8 != 0) {
            return 0;
        }
        return normalized == 0 ? 4 : 1;
    }

    public void setHatchRollForTest(int roll) {
        forcedRollForTest = roll;
    }

    @Override
    protected void onImpact(World world, LivingEntity target) {
        if (world == null) {
            return;
        }
        int roll = forcedRollForTest >= 0 ? forcedRollForTest : ThreadLocalRandom.current().nextInt(ROLL_RANGE);
        int chickCount = rollChickCount(roll);
        for (int i = 0; i < chickCount; i++) {
            Chicken chick = new Chicken(position.x, position.y, position.z);
            chick.setBaby(true);
            world.addEntity(chick);
        }
    }
}
