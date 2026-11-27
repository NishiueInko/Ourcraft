package com.voxelgame.world.entity.mob.ai;

import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.level.World;

public interface MobGoal {

    int MOVE = 1;

    int LOOK = 1 << 1;

    int JUMP = 1 << 2;

    int priority();

    int controls();

    default float retrySeconds() {
        return 0f;
    }

    boolean canStart(World world, MobEntity mob);

    boolean shouldContinue(World world, MobEntity mob);

    void start(World world, MobEntity mob);

    void tick(World world, MobEntity mob, float dt);

    void stop(World world, MobEntity mob);
}
