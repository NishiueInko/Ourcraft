package com.voxelgame.engine;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.voxelgame.entity.Player;

import java.util.Random;

public final class WeatherManager {

    private static final float FADE_SECONDS = 5f;

    private static final int ACCUMULATION_RADIUS = 12;
    private final Random cycleRandom;
    private final Random snowRandom;
    private boolean precipitation;
    private float remaining;
    private float strength;
    private float accumulationTime;
    private float skyStrength;
    private float rainGain;
    private float shelter = 1f;
    private BiomeType biome = BiomeType.PLAINS;
    private double animationSeconds;

    public WeatherManager(long seed) {
        cycleRandom = new Random(seed);
        snowRandom = new Random(seed ^ 0x5F24E6A9L);
        scheduleNext();
    }

    private void scheduleNext() {
        remaining = precipitation ? 60 + cycleRandom.nextInt(121) : 180 + cycleRandom.nextInt(241);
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
        skyStrength = approach(skyStrength, biome == BiomeType.DESERT ? 0f : strength, seconds * 0.6f);
        rainGain = approach(rainGain, biome == BiomeType.PLAINS ? strength : 0f, seconds * 0.65f);
        shelter = approach(shelter, world.hasWeatherRoof(x, eye.y, z) ? 0.4f : 1f, seconds * 1.5f);

        accumulationTime += seconds;
        if (accumulationTime >= 0.35f) {
            accumulationTime = 0f;
            if (strength > 0.5f) {
                int span = ACCUMULATION_RADIUS * 2 + 1;
                int sampleX = x + snowRandom.nextInt(span) - ACCUMULATION_RADIUS;
                int sampleZ = z + snowRandom.nextInt(span) - ACCUMULATION_RADIUS;
                world.accumulateSnow(sampleX, sampleZ, player, snowRandom.nextInt(12) == 0);
            }
        }
    }

    private static float approach(float current, float target, float step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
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
        if (strength <= 0f || biome == BiomeType.DESERT) {
            return "CLEAR";
        }
        return biome == BiomeType.PLAINS ? "RAIN" : "SNOW";
    }

    public double animationSeconds() {
        return animationSeconds;
    }
}
