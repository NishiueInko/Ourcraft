package com.voxelgame.world.level.weather;

import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.biome.BiomeType;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.Random;

public final class WeatherManager {

    private static final float FADE_SECONDS = 5f;

    public static final int CLEAR_MIN_SECONDS = 600;
    public static final int CLEAR_MAX_SECONDS = 9_000;

    public static final int PRECIP_MIN_SECONDS = 600;
    public static final int PRECIP_MAX_SECONDS = 1_200;

    private final Random cycleRandom;
    private boolean precipitation;
    private float remaining;
    private float strength;
    private float skyStrength;
    private float rainGain;
    private float shelter = 1f;
    private BiomeType biome = BiomeType.PLAINS;

    private Weather currentWeather = ClearWeather.INSTANCE;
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

    public void update(float seconds) {
        animationSeconds += seconds;
        while (seconds >= remaining) {
            fade(remaining);
            seconds -= remaining;
            toggle();
        }
        remaining -= seconds;
        fade(seconds);
        currentWeather = strength > 0f ? biome.toBiome().resolvePrecipitationWeather() : ClearWeather.INSTANCE;
    }

    private void fade(float seconds) {
        strength = approach(strength, precipitation ? 1f : 0f, seconds / FADE_SECONDS);
    }

    public void update(float seconds, World world, Vector3 eye, Player player) {
        update(seconds);
        int x = MathUtils.floor(eye.x);
        int z = MathUtils.floor(eye.z);
        biome = world.getBiome(x, z);
        currentWeather = strength > 0f ? biome.toBiome().resolvePrecipitationWeather() : ClearWeather.INSTANCE;
        skyStrength = approach(skyStrength, currentWeather.targetSkyStrength(strength), seconds * 0.6f);
        rainGain = approach(rainGain, currentWeather.targetRainGain(strength), seconds * 0.65f);
        shelter = approach(shelter, world.hasWeatherRoof(x, eye.y, z) ? 0.4f : 1f, seconds * 1.5f);
    }

    private static float approach(float current, float target, float step) {
        return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
    }

    public float remainingSeconds() {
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

    public Weather currentWeather() {
        return currentWeather;
    }

    public String label() {
        return currentWeather.getLabel();
    }

    public double animationSeconds() {
        return animationSeconds;
    }
}
