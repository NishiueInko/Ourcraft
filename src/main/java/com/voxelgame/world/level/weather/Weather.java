package com.voxelgame.world.level.weather;

public abstract class Weather {

    protected Weather() {
    }

    public abstract String getLabel();

    public abstract float targetSkyStrength(float globalStrength);

    public abstract float targetRainGain(float globalStrength);

    public abstract boolean extinguishesFire();

    public abstract boolean accumulatesSnow();
}
