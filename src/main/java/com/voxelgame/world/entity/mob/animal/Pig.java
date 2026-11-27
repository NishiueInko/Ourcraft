package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.PassiveMob;
import com.voxelgame.world.item.Item;

public final class Pig extends PassiveMob {

    private static final float TEMPT_RANGE = 10f;
    private static final float TEMPT_SPEED = 1.0f;

    public Pig(float x, float y, float z) {
        super(MobType.PIG, x, y, z);
        setMoveSpeed(2.5f);
        goals().add(new MobGoals.TemptFollowGoal(5, Pig::isTemptItem, TEMPT_RANGE, TEMPT_SPEED));
    }

    private static boolean isTemptItem(Item item) {
        return item == Item.CARROT || item == Item.POTATO;
    }
}
