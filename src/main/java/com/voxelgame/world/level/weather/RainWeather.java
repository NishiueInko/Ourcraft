package com.voxelgame.world.level.weather;

public final class RainWeather extends Weather {

    public static final RainWeather INSTANCE = new RainWeather();

    private RainWeather() {
    }

    @Override
    public String getLabel() {
        return "RAIN";
    }

    @Override
    public float targetSkyStrength(float globalStrength) {
        return globalStrength;
    }

    @Override
    public float targetRainGain(float globalStrength) {
        return globalStrength;
    }

    @Override
    public boolean extinguishesFire() {
        return true;
    }

    @Override
    public boolean accumulatesSnow() {
        return false;
    }
}
