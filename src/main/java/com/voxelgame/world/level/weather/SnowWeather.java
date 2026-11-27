package com.voxelgame.world.level.weather;

public final class SnowWeather extends Weather {

    public static final SnowWeather INSTANCE = new SnowWeather();

    private SnowWeather() {
    }

    @Override
    public String getLabel() {
        return "SNOW";
    }

    @Override
    public float targetSkyStrength(float globalStrength) {
        return globalStrength;
    }

    @Override
    public float targetRainGain(float globalStrength) {
        return 0f;
    }

    @Override
    public boolean extinguishesFire() {
        return false;
    }

    @Override
    public boolean accumulatesSnow() {
        return true;
    }
}
