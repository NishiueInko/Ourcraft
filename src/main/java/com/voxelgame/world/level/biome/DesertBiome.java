package com.voxelgame.world.level.biome;

import com.voxelgame.world.entity.mob.MobCategory;
import com.voxelgame.world.entity.mob.MobSpawnTable;
import com.voxelgame.world.level.weather.ClearWeather;
import com.voxelgame.world.level.weather.Weather;

public final class DesertBiome extends Biome {

    public static final DesertBiome INSTANCE = new DesertBiome();

    private DesertBiome() {
    }

    @Override
    public BiomeType getType() {
        return BiomeType.DESERT;
    }

    @Override
    public String getDisplayName() {
        return "Desert";
    }

    @Override
    public int getGrassColorRgb() {
        return 0xBFB755;
    }

    @Override
    public int getFoliageColorRgb() {
        return 0xAEA42A;
    }

    @Override
    public boolean hasRain() {
        return false;
    }

    @Override
    public boolean hasSnow() {
        return false;
    }

    @Override
    public boolean isDry() {
        return true;
    }

    @Override
    public Weather resolvePrecipitationWeather() {
        return ClearWeather.INSTANCE;
    }

    @Override
    public MobSpawnTable getSpawnTable(MobCategory category, SnowSubZone zone) {
        return category == MobCategory.MONSTER
                ? MobSpawnTable.DESERT_MONSTERS
                : MobSpawnTable.DESERT_CREATURES;
    }
}
