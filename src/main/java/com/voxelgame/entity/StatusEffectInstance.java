package com.voxelgame.entity;

public final class StatusEffectInstance {
    private int amplifier;
    private float duration;

    void set(int amplifier, float duration) {
        this.amplifier = amplifier;
        this.duration = duration;
    }

    float advance(float deltaTime) {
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
