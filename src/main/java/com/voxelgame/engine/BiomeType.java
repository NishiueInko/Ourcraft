package com.voxelgame.engine;

public enum BiomeType {

    SNOWY_PLAINS,

    FOREST,

    PLAINS,

    FLOWER_FOREST,

    DESERT;

    public boolean hasRain() {
        return this == FOREST || this == PLAINS || this == FLOWER_FOREST;
    }

    public boolean hasSnow() {
        return this == SNOWY_PLAINS;
    }

    public boolean isDry() {
        return this == DESERT;
    }
}
