package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.entity.mob.ai.MobGoals;
import com.voxelgame.world.entity.mob.MobAttitude;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.PassiveMob;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import java.util.concurrent.ThreadLocalRandom;

public final class Rabbit extends PassiveMob {

    private static final float SNOW_WHITE_PROBABILITY = 0.8f;

    private static final float HOP_UP_SPEED = 10.3f;

    private static final float HOP_FLIGHT_SECONDS = 0.80f;
    private static final float HOP_INTERVAL_SECONDS = 0.87f;
    private double nextHop;
    private double hoppingUntil;

    public Rabbit(float x, float y, float z) {
        this(MobType.RABBIT, x, y, z);
    }

    public static Rabbit snow(float x, float y, float z) {
        return new Rabbit(MobType.SNOW_RABBIT, x, y, z);
    }

    public static MobAppearance appearanceFor(MobType type, float roll) {
        if (type == MobType.RABBIT) {
            return MobAppearance.RABBIT_GOLD;
        }
        if (type != MobType.SNOW_RABBIT) {
            throw new IllegalArgumentException("Cấu hình màu phải thuộc loài thỏ");
        }
        return roll < SNOW_WHITE_PROBABILITY ? MobAppearance.RABBIT_WHITE : MobAppearance.RABBIT_WHITE_SPLOTCHED;
    }

    private Rabbit(MobType type, float x, float y, float z) {
        super(type, x, y, z, 0f, 0, false);
        mobVisualState().setAppearance(appearanceFor(type, ThreadLocalRandom.current().nextFloat()));
        setMoveSpeed(2.7f);
        goals().add(new MobGoals.FloatInWaterGoal(0));
        goals().add(new MobGoals.PanicGoal(1));
        goals().add(new MobGoals.FleeEntityGoal(2, 10f, 1.85f,
                entity -> entity instanceof MobEntity animal && animal.type() == MobType.WOLF));
        goals().add(new MobGoals.FleeEntityGoal(3, 8f, 1.65f,
                entity -> entity instanceof Player player && !holdsTemptItem(player)));
        goals().add(new MobGoals.FleeEntityGoal(4, 4f, 1.65f,
                entity -> entity instanceof MobEntity monster && monster.attitude() == MobAttitude.HOSTILE));
        goals().add(new MobGoals.TemptFollowGoal(5, Rabbit::isTemptItem, 10f, 0.8f));
        goals().add(new MobGoals.WanderGoal(6, 9, 0.65f));
        goals().add(new MobGoals.LookAtPlayerGoal(7, 8f));
        goals().add(new MobGoals.RandomLookAroundGoal(8));
    }

    private static boolean holdsTemptItem(Player player) {
        return player.getHotbar().getSelectedCount() > 0 && isTemptItem(player.getHotbar().getSelectedItem());
    }

    private static boolean isTemptItem(Item item) {
        return item == Item.CARROT || item == Item.of(Block.DANDELION);
    }

    @Override
    public void steer(float dx, float dz, float speed) {
        if (inWater()) {
            super.steer(dx, dz, speed);
        } else if (speed > 0f && isOnGround() && ageSeconds() >= nextHop) {
            double now = ageSeconds();
            queueLeap(dx * speed, HOP_UP_SPEED, dz * speed, HOP_FLIGHT_SECONDS);
            hoppingUntil = now + HOP_FLIGHT_SECONDS;
            nextHop = now + HOP_INTERVAL_SECONDS;
        }
    }

    @Override
    protected void updateLiving(World world, float dt) {
        super.updateLiving(world, dt);
        if (!isOnGround() && !inWater() && ageSeconds() < hoppingUntil) {
            float tuck = 1f - Math.min(1f, Math.abs(velocity.y) / HOP_UP_SPEED) * 0.6f;
            mobVisualState().setPose(MobVisualState.Pose.HOP, tuck);
        } else {
            mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }
    }
}
