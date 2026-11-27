package com.voxelgame.client.render.entity;

import com.voxelgame.world.level.block.Block;

import com.badlogic.gdx.math.MathUtils;
import java.util.Objects;

public final class MobVisualState {

    public enum Pose {
        IDLE, UNDEAD, AIM_BOW, THRUST, GRAZE, RAM, REAR, FLAP, HOP, TILT_HEAD, POUNCE, SLEEP, SIT, ANGRY, DRINK,
        SHAKE, CROUCH, FACEPLANT
    }

    private MobAppearance appearance;
    private MobAppearance.HorseMarkings horseMarkings;
    private Pose pose = Pose.IDLE;
    private float poseAmount;

    private float bowAim;
    private float bodyYaw;
    private float bodyPitch;
    private float headYaw;
    private float headPitch;
    private float limbSwing;
    private float limbSwingAmount;
    private float ageInTicks;
    private float scale = 1f;
    private float fuseProgress;
    private int sheepWoolColor = 0xffffff;
    private boolean sheepSheared;
    private Block heldBlock;

    public MobVisualState(MobAppearance appearance) {
        setAppearance(appearance);
    }

    public void setAppearance(MobAppearance appearance) {
        this.appearance = Objects.requireNonNull(appearance);
    }

    public void setHorseMarkings(MobAppearance.HorseMarkings markings) {
        horseMarkings = markings;
    }

    public void setPose(Pose pose, float amount) {
        this.pose = Objects.requireNonNull(pose);
        poseAmount = MathUtils.clamp(amount, 0f, 1f);
    }

    public void setAnimation(float bodyYaw, float headYaw, float headPitch,
                             float limbSwing, float swingAmount, float ageInTicks) {
        this.bodyYaw = bodyYaw;
        this.headYaw = headYaw;
        this.headPitch = headPitch;
        this.limbSwing = limbSwing;
        limbSwingAmount = MathUtils.clamp(swingAmount, 0f, 1f);
        this.ageInTicks = ageInTicks;
    }

    public void setScale(float scale) {
        if (!(scale > 0f) || !Float.isFinite(scale)) {
            throw new IllegalArgumentException("Hệ số vẽ mob phải dương và hữu hạn");
        }
        this.scale = scale;
    }

    public void setBodyPitch(float pitch) {
        bodyPitch = pitch;
    }

    public void setFuseProgress(float progress) {
        fuseProgress = MathUtils.clamp(progress, 0f, 1f);
    }

    public void setSheepWoolColor(int rgb) {
        sheepWoolColor = rgb & 0xffffff;
    }

    public void setHeldBlock(Block block) {
        heldBlock = block;
    }

    public int sheepWoolColor() { return sheepWoolColor; }

    public void setSheepSheared(boolean sheared) { sheepSheared = sheared; }

    public boolean isSheepSheared() { return sheepSheared; }

    public Block heldBlock() { return heldBlock; }

    public MobAppearance appearance() { return appearance; }

    public MobAppearance.HorseMarkings horseMarkings() { return horseMarkings; }

    public Pose pose() { return pose; }

    public float poseAmount() { return poseAmount; }

    public void updateBowAim(float dt) {
        float target = pose == Pose.AIM_BOW ? 1f : 0f;
        bowAim += MathUtils.clamp(target - bowAim, -dt / 0.15f, dt / 0.15f);
    }

    public float bowAim() { return bowAim; }

    public float bodyYaw() { return bodyYaw; }

    public float bodyPitch() { return bodyPitch; }

    public float headYaw() { return headYaw; }

    public float headPitch() { return headPitch; }

    public float limbSwing() { return limbSwing; }

    public float limbSwingAmount() { return limbSwingAmount; }

    public float ageInTicks() { return ageInTicks; }

    public float scale() { return scale; }

    public float fuseProgress() { return fuseProgress; }
}
