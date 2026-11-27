package com.voxelgame.world.level.biome;

import com.voxelgame.world.entity.mob.MobCategory;
import com.voxelgame.world.entity.mob.MobSpawnTable;
import com.voxelgame.world.level.weather.Weather;

public abstract class Biome {

    private static final Biome[] BY_TYPE = new Biome[BiomeType.values().length];

    static {
        register(SnowyPlainsBiome.INSTANCE);
        register(ForestBiome.INSTANCE);
        register(PlainsBiome.INSTANCE);
        register(FlowerForestBiome.INSTANCE);
        register(DesertBiome.INSTANCE);
    }

    protected Biome() {
    }

    private static void register(Biome biome) {
        BY_TYPE[biome.getType().ordinal()] = biome;
    }

    public static Biome of(BiomeType type) {
        return BY_TYPE[type.ordinal()];
    }

    public abstract BiomeType getType();

    public abstract String getDisplayName();

    public abstract int getGrassColorRgb();

    public abstract int getFoliageColorRgb();

    public abstract boolean hasRain();

    public abstract boolean hasSnow();

    public abstract boolean isDry();

    public abstract Weather resolvePrecipitationWeather();

    public abstract MobSpawnTable getSpawnTable(MobCategory category, SnowSubZone zone);
}
