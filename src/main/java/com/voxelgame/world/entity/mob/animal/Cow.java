package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.core.Interactable;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.mob.ai.MobGoal;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.PassiveMob;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.World;

public final class Cow extends PassiveMob implements Interactable {

    public Cow(float x, float y, float z) {
        super(MobType.COW, x, y, z);
        setMoveSpeed(2f);
        goals().add(new HerdGoal());
    }

    @Override
    public boolean onInteract(World world, Player player, Item heldItem) {
        if (!isAlive() || isBaby() || player == null || !player.isAlive()) {
            return false;
        }
        Hotbar hotbar = player.getHotbar();
        if (heldItem == Item.BUCKET && hotbar != null && hotbar.getSelectedCount() > 0) {
            hotbar.consumeSelectedItemStack();
            if (!hotbar.addItem(Item.MILK_BUCKET, 1) && world != null) {
                world.spawnDroppedItem(new ItemEntity(x(), y() + 0.6f, z(), Item.MILK_BUCKET));
            }
            AudioManager audio = world == null ? null : world.getAudio();
            if (audio != null) {
                audio.playEffect(AudioManager.Effect.PICKUP, 0.35f);
            }
            return true;
        }
        return false;
    }

    private static final class HerdGoal implements MobGoal {

        private static final float SEPARATED_SQUARED = 4.5f * 4.5f;
        private static final float REJOINED_SQUARED = 2.5f * 2.5f;
        private static final float SEARCH_SQUARED = 12f * 12f;
        private MobEntity companion;

        @Override public int priority() { return 5; }

        @Override public int controls() { return MOVE; }

        @Override public float retrySeconds() { return 0.5f; }

        @Override
        public boolean canStart(World world, MobEntity self) {
            if (!self.isOnGround() || self.panicTime() > 0f) {
                return false;
            }
            float closest = SEARCH_SQUARED;
            MobEntity nearest = null;
            for (int i = 0, count = world.entityCount(); i < count; i++) {
                Entity entity = world.entityAt(i);
                if (!(entity instanceof MobEntity cow) || cow == self || cow.type() != MobType.COW
                        || !cow.isAlive() || !cow.isOnGround()) {
                    continue;
                }
                float distance = distanceSquared(self, cow);
                if (distance < closest) {
                    closest = distance;
                    nearest = cow;
                }
            }
            companion = closest > SEPARATED_SQUARED ? nearest : null;
            return companion != null;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity self) {
            if (companion == null || !companion.isAlive() || self.panicTime() > 0f) {
                return false;
            }
            float distance = distanceSquared(self, companion);
            return distance > REJOINED_SQUARED && distance < SEARCH_SQUARED;
        }

        @Override public void start(World world, MobEntity self) { }

        @Override
        public void tick(World world, MobEntity self, float dt) {
            self.moveToward(world, companion.x(), companion.y(), companion.z(), 0.85f);
        }

        @Override
        public void stop(World world, MobEntity self) {
            self.stopMoving();
            companion = null;
        }

        private static float distanceSquared(MobEntity a, MobEntity b) {
            float dx = a.x() - b.x();
            float dy = a.y() - b.y();
            float dz = a.z() - b.z();
            return dx * dx + dy * dy + dz * dz;
        }
    }
}
