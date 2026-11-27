package com.voxelgame.core;

import com.voxelgame.world.level.World;

public interface Tickable {

    void tick(World world, float deltaTime);
}
