package com.voxelgame.world.level.weather;

public final class ClearWeather extends Weather {

    public static final ClearWeather INSTANCE = new ClearWeather();

    private ClearWeather() {
    }

    @Override
    public String getLabel() {
        return "CLEAR";
    }

    @Override
    public float targetSkyStrength(float globalStrength) {
        return 0f;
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
        return false;
    }
}
