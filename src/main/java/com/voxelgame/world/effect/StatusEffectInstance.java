package com.voxelgame.world.effect;

public final class StatusEffectInstance {
    private int amplifier;
    private float duration;

    public void set(int amplifier, float duration) {
        this.amplifier = amplifier;
        this.duration = duration;
    }

    public float advance(float deltaTime) {
        float activeTime = Math.min(deltaTime, duration);
        duration -= activeTime;
        return activeTime;
    }

    public int amplifier() {
        return amplifier;
    }

    public float duration() {
        return duration;
    }
}
