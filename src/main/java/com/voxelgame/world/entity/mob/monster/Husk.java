package com.voxelgame.world.entity.mob.monster;

import com.voxelgame.client.audio.MobSoundEvent;
import com.voxelgame.client.render.entity.MobVisualState;
import com.voxelgame.world.effect.StatusEffectType;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.concurrent.ThreadLocalRandom;

public final class Husk extends Zombie {

    private static final float ADULT_VISUAL_SCALE = 1.06f;

    private static final double SUBMERGE_SECONDS = 30d;
    private static final double CONVERSION_SECONDS = 15d;
    private static final float HUNGER_MIN_SECONDS = 7f;
    private static final float HUNGER_MAX_SECONDS = 14f;

    private final boolean ironSpear;
    private final Vector3 spearTarget;

    private double submergedSeconds;
    private double convertingSeconds;
    private boolean converting;
    private boolean converted;

    public Husk(float x, float y, float z) {
        this(x, y, z, false, rollsBaby());
    }

    public Husk(float x, float y, float z, boolean ironSpear) {
        this(x, y, z, ironSpear, false);
    }

    public Husk(float x, float y, float z, boolean ironSpear, boolean baby) {
        super(MobType.HUSK, x, y, z, baby);
        this.ironSpear = ironSpear;
        spearTarget = ironSpear ? new Vector3() : null;
        if (ironSpear) {
            mobVisualState().setPose(MobVisualState.Pose.THRUST, 0f);
        }
    }

    @Override
    protected float adultVisualScale() {
        return ADULT_VISUAL_SCALE;
    }

    public boolean hasIronSpear() {
        return ironSpear;
    }

    @Override
    protected void updateMounted(World world, float dt) {
        if (ironSpear && getMount() instanceof CamelHusk camel && camel.activeDriver() == this) {
            LivingEntity target = camel.target();
            if (target != null) {
                target.copyCenterPosition(spearTarget);
                lookAt(spearTarget.x, spearTarget.y, spearTarget.z);
                faceBody(spearTarget.x, spearTarget.z);
            }
            mobVisualState().setPose(MobVisualState.Pose.THRUST, camel.spearExtension());
        }
    }

    boolean thrustSpear(World world, LivingEntity target, float damage, float knockbackX, float knockbackZ) {
        return ironSpear && strikeMelee(world, target, damage, knockbackX, knockbackZ);
    }

    @Override
    public boolean strikeMelee(World world, LivingEntity target, float baseDamage, float knockbackX, float knockbackZ) {
        if (!super.strikeMelee(world, target, baseDamage, knockbackX, knockbackZ)) {
            return false;
        }
        target.applyEffect(StatusEffectType.HUNGER, 0,
                ThreadLocalRandom.current().nextFloat(HUNGER_MIN_SECONDS, HUNGER_MAX_SECONDS));
        return true;
    }

    @Override
    protected void updateLiving(World world, float dt) {
        if (ironSpear && !(getMount() instanceof CamelHusk)) {
            mobVisualState().setPose(MobVisualState.Pose.THRUST, 0f);
        }
        super.updateLiving(world, dt);
        if (converted) {
            return;
        }
        if (!converting) {
            submergedSeconds = headUnderwater(world) ? submergedSeconds + dt : 0d;
            if (submergedSeconds < SUBMERGE_SECONDS) {
                return;
            }
            converting = true;
            // Dồn phần dư của nhịp vượt ngưỡng vào pha rung để giữ đủ 45 giây tổng cộng
            convertingSeconds = submergedSeconds - SUBMERGE_SECONDS;
        } else {
            convertingSeconds += dt;
        }
        if (convertingSeconds < CONVERSION_SECONDS) {
            shake();
            return;
        }
        converted = true;
        playSound(world, MobSoundEvent.HUSK_CONVERT);
        world.replaceLivingEntity(this, new Zombie(x(), y(), z(), isBaby()));
    }

    private boolean headUnderwater(World world) {
        float headY = y() + getHeight() * 0.9f;
        int blockX = MathUtils.floor(x());
        int blockY = MathUtils.floor(headY);
        int blockZ = MathUtils.floor(z());
        return world.getBlock(blockX, blockY, blockZ) == Block.WATER.getId()
                && headY < blockY + Block.WATER.getTopHeight(world, blockX, blockY, blockZ);
    }

    private void shake() {
        MobVisualState visual = mobVisualState();
        float shake = MathUtils.sin((float) (convertingSeconds * 33d)) * 8f;
        visual.setAnimation(visual.bodyYaw() + shake * 0.4f, visual.headYaw() + shake, visual.headPitch(),
                visual.limbSwing(), visual.limbSwingAmount(), visual.ageInTicks());
    }
}
