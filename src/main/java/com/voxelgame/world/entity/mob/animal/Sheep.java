package com.voxelgame.world.entity.mob.animal;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.core.Interactable;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.mob.ai.MobGoal;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.PassiveMob;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public final class Sheep extends PassiveMob implements Interactable {

    public enum WoolColor {
        WHITE(0xffffff, 81_836, Item.WHITE_WOOL),
        LIGHT_GRAY(0xb5b7ad, 86_836, Item.LIGHT_GRAY_WOOL),
        GRAY(0x575953, 91_836, Item.GRAY_WOOL),
        BLACK(0x26252a, 96_836, Item.BLACK_WOOL),
        BROWN(0x85543a, 99_836, Item.BROWN_WOOL),
        PINK(0xed96af, 100_000, Item.PINK_WOOL);

        private static final WoolColor[] COLORS = values();
        private static final int TOTAL_ROLLS = 100_000;
        private final int rgb;
        private final int upperBound;
        private final Item woolItem;

        WoolColor(int rgb, int upperBound, Item woolItem) {
            this.rgb = rgb;
            this.upperBound = upperBound;
            this.woolItem = woolItem;
        }

        public static WoolColor fromRoll(int roll) {
            if (roll < 0 || roll >= TOTAL_ROLLS) {
                throw new IllegalArgumentException("Giá trị chọn màu len ngoài miền");
            }
            for (WoolColor color : COLORS) {
                if (roll < color.upperBound) {
                    return color;
                }
            }
            throw new IllegalStateException("Bảng màu len thiếu khoảng cuối");
        }

        public int rgb() { return rgb; }

        public Item woolItem() { return woolItem; }
    }

    public static final int ADULT_GRAZE_CHANCE_DIVISOR = 1000;
    public static final int BABY_GRAZE_CHANCE_DIVISOR = 50;

    private final WoolColor woolColor;
    private boolean sheared;

    public Sheep(float x, float y, float z) {
        this(x, y, z, WoolColor.fromRoll(ThreadLocalRandom.current().nextInt(WoolColor.TOTAL_ROLLS)));
    }

    public Sheep(float x, float y, float z, WoolColor woolColor) {
        super(MobType.SHEEP, x, y, z);
        this.woolColor = Objects.requireNonNull(woolColor);
        setMoveSpeed(2.3f);
        mobVisualState().setSheepWoolColor(woolColor.rgb());
        goals().add(new GrazeGoal());
    }

    public WoolColor woolColor() { return woolColor; }

    public boolean isSheared() { return sheared; }

    @Override
    public boolean onInteract(World world, Player player, Item heldItem) {
        if (!isAlive() || isBaby() || sheared || player == null || !player.isAlive()) {
            return false;
        }
        if (heldItem == Item.SHEARS) {
            shear(world);
            return true;
        }
        return false;
    }

    public void shear(World world) {
        if (sheared) {
            return;
        }
        sheared = true;
        mobVisualState().setSheepSheared(true);
        if (world != null) {
            int count = ThreadLocalRandom.current().nextInt(1, 4);
            for (int i = 0; i < count; i++) {
                world.spawnDroppedItem(new ItemEntity(x(), y() + 0.5f, z(), woolColor.woolItem()));
            }
            AudioManager audio = world.getAudio();
            if (audio != null) {
                audio.playEffect(AudioManager.Effect.CLICK, 0.45f);
            }
            playSound(world, MobSoundEvent.AMBIENT);
        }
    }

    public void regrowWool() {
        if (sheared) {
            sheared = false;
            mobVisualState().setSheepSheared(false);
        }
    }

    private static final class GrazeGoal implements MobGoal {

        private static final float TICK_SECONDS = 0.05f;
        private static final float EASE_SECONDS = 0.35f;
        private static final float EAT_SECONDS = 0.9f;
        private static final float DURATION = 1.45f;

        private static final float GROUND_EPSILON = 0.001f;
        private float elapsed;
        private int foodX;
        private int foodY;
        private int foodZ;
        private Block food;

        @Override public int priority() { return 5; }

        @Override public int controls() { return MOVE | LOOK; }

        @Override public float retrySeconds() { return TICK_SECONDS; }

        @Override
        public boolean canStart(World world, MobEntity sheep) {
            if (!sheep.isOnGround() || sheep.inWater() || sheep.panicTime() > 0f) {
                return false;
            }
            int divisor = sheep.isBaby() ? BABY_GRAZE_CHANCE_DIVISOR : ADULT_GRAZE_CHANCE_DIVISOR;
            if (ThreadLocalRandom.current().nextInt(divisor) != 0) {
                return false;
            }
            foodX = floor(sheep.x());
            foodY = floor(sheep.y() + GROUND_EPSILON);
            foodZ = floor(sheep.z());
            if (world.getBlock(foodX, foodY, foodZ) == Block.SHORT_GRASS.getId()) {
                food = Block.SHORT_GRASS;
                return true;
            }
            foodY = floor(sheep.y() - GROUND_EPSILON);
            if (world.getBlock(foodX, foodY, foodZ) == Block.GRASS.getId()) {
                food = Block.GRASS;
                return true;
            }
            return false;
        }

        @Override
        public boolean shouldContinue(World world, MobEntity sheep) {
            return elapsed < DURATION && sheep.isOnGround() && !sheep.inWater() && sheep.panicTime() <= 0f
                    && floor(sheep.x()) == foodX && floor(sheep.z()) == foodZ;
        }

        @Override
        public void start(World world, MobEntity sheep) {
            elapsed = 0f;
            sheep.stopMoving();
        }

        @Override
        public void tick(World world, MobEntity sheep, float dt) {
            float previous = elapsed;
            elapsed = Math.min(DURATION, elapsed + dt);
            float lower = Math.min(1f, elapsed / EASE_SECONDS);
            float raise = Math.min(1f, (DURATION - elapsed) / EASE_SECONDS);
            sheep.mobVisualState().setPose(MobVisualState.Pose.GRAZE, lower * raise);
            if (previous < EAT_SECONDS && elapsed >= EAT_SECONDS
                    && world.getBlock(foodX, foodY, foodZ) == food.getId()) {
                Block replacement = food == Block.SHORT_GRASS ? Block.AIR : Block.DIRT;
                world.setBlock(foodX, foodY, foodZ, replacement.getId());
                if (sheep instanceof Sheep actualSheep) {
                    actualSheep.regrowWool();
                }
            }
        }

        @Override
        public void stop(World world, MobEntity sheep) {
            sheep.mobVisualState().setPose(MobVisualState.Pose.IDLE, 0f);
        }

        private static int floor(float coordinate) {
            return (int) Math.floor(coordinate);
        }
    }
}
