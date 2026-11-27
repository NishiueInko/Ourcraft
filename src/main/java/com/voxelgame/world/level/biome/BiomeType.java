package com.voxelgame.world.level.biome;

public enum BiomeType {

    SNOWY_PLAINS,

    FOREST,

    PLAINS,

    FLOWER_FOREST,

    DESERT;

    public Biome toBiome() {
        return Biome.of(this);
    }

    public boolean hasRain() {
        return toBiome().hasRain();
    }

    public boolean hasSnow() {
        return toBiome().hasSnow();
    }

    public boolean isDry() {
        return toBiome().isDry();
    }
}
