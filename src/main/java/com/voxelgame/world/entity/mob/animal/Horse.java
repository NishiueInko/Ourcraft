package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.world.entity.mob.EquineMob;
import com.voxelgame.world.entity.mob.MobType;

import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

public final class Horse extends EquineMob {

    private static final MobAppearance[] COATS = {
            MobAppearance.HORSE_WHITE, MobAppearance.HORSE_CREAMY, MobAppearance.HORSE_CHESTNUT,
            MobAppearance.HORSE_BROWN, MobAppearance.HORSE_BLACK, MobAppearance.HORSE_GRAY,
            MobAppearance.HORSE_DARKBROWN
    };

    private static final MobAppearance.HorseMarkings[] MARKINGS = MobAppearance.HorseMarkings.values();

    public Horse(float x, float y, float z) {
        this(x, y, z, randomCoat(ThreadLocalRandom.current()));
    }

    public Horse(float x, float y, float z, MobAppearance coat) {
        this(x, y, z, coat, ThreadLocalRandom.current());
    }

    private Horse(float x, float y, float z, MobAppearance coat, RandomGenerator random) {
        super(MobType.HORSE, x, y, z, 4.8f + 9.7f * meanOfThree(random),
                1.25f + 4f * meanOfThree(random), randomHealth(random));
        mobVisualState().setAppearance(coat);
        mobVisualState().setHorseMarkings(MARKINGS[random.nextInt(MARKINGS.length)]);
    }

    public static MobAppearance randomCoat(RandomGenerator random) {
        return COATS[random.nextInt(COATS.length)];
    }

    private static float meanOfThree(RandomGenerator random) {
        return (random.nextFloat() + random.nextFloat() + random.nextFloat()) / 3f;
    }
}
