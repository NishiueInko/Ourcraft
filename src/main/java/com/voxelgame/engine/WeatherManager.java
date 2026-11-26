package com.voxelgame.engine;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.voxelgame.entity.Player;

import java.util.Random;

public final class WeatherManager {

    private static final float FADE_SECONDS = 5f;

    static final int CLEAR_MIN_SECONDS = 600;
    static final int CLEAR_MAX_SECONDS = 9_000;

    static final int PRECIP_MIN_SECONDS = 600;
    static final int PRECIP_MAX_SECONDS = 1_200;

    private final Random cycleRandom;
    private boolean precipitation;
    private float remaining;
    private float strength;
    private float skyStrength;
    private float rainGain;
    private float shelter = 1f;
    private BiomeType biome = BiomeType.PLAINS;
    private double animationSeconds;

    public WeatherManager(long seed) {
        cycleRandom = new Random(seed);
        scheduleNext();
    }

    private void scheduleNext() {
        remaining = precipitation
                ? PRECIP_MIN_SECONDS + cycleRandom.nextInt(PRECIP_MAX_SECONDS - PRECIP_MIN_SECONDS + 1)
                : CLEAR_MIN_SECONDS + cycleRandom.nextInt(CLEAR_MAX_SECONDS - CLEAR_MIN_SECONDS + 1);
    }

    public void toggle() {
        precipitation = !precipitation;
        scheduleNext();
    }

    void update(float seconds) {
        animationSeconds += seconds;
        while (seconds >= remaining) {
            fade(remaining);
            seconds -= remaining;
            toggle();
        }
        remaining -= seconds;
        fade(seconds);
    }

    private void fade(float seconds) {
        strength = approach(strength, precipitation ? 1f : 0f, seconds / FADE_SECONDS);
    }

    public void update(float seconds, World world, Vector3 eye, Player player) {
        update(seconds);
        int x = MathUtils.floor(eye.x);
        int z = MathUtils.floor(eye.z);
        biome = world.getBiome(x, z);
        skyStrength = approach(skyStrength, biome.isDry() ? 0f : strength, seconds * 0.6f);
        rainGain = approach(rainGain, biome.hasRain() ? strength : 0f, seconds * 0.65f);
        shelter = approach(shelter, world.hasWeatherRoof(x, eye.y, z) ? 0.4f : 1f, seconds * 1.5f);
    }

    private static float approach(float current, float target, float step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
    }

    float remainingSeconds() {
        return remaining;
    }

    public float strength() {
        return strength;
    }

    public float skyStrength() {
        return skyStrength;
    }

    public float rainVolume() {
        return rainGain * shelter;
    }

    public BiomeType biome() {
        return biome;
    }

    public String label() {
        if (strength <= 0f || biome.isDry()) {
            return "CLEAR";
        }
        return biome.hasRain() ? "RAIN" : "SNOW";
    }

    public double animationSeconds() {
        return animationSeconds;
    }
}
