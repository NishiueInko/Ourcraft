package com.voxelgame.engine;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.NumberUtils;

public final class BiomeTint {

    public static final float WHITE_PACKED_COLOR = Color.WHITE_FLOAT_BITS;

    private static final int PLAINS_GRASS_TINT = 0x91BD59;

    private static final int PLAINS_FOLIAGE_TINT = 0x77AB2F;

    private static final float PLAINS_GRASS_R = ((PLAINS_GRASS_TINT >>> 16) & 0xFF);
    private static final float PLAINS_GRASS_G = ((PLAINS_GRASS_TINT >>> 8) & 0xFF);
    private static final float PLAINS_GRASS_B = (PLAINS_GRASS_TINT & 0xFF);

    private static final float PLAINS_FOLIAGE_R = ((PLAINS_FOLIAGE_TINT >>> 16) & 0xFF);
    private static final float PLAINS_FOLIAGE_G = ((PLAINS_FOLIAGE_TINT >>> 8) & 0xFF);
    private static final float PLAINS_FOLIAGE_B = (PLAINS_FOLIAGE_TINT & 0xFF);

    private static final int[] GRASS_COLORS = new int[BiomeType.values().length];

    private static final int[] FOLIAGE_COLORS = new int[BiomeType.values().length];

    static {
        registerBiomeColors(BiomeType.SNOWY_PLAINS, 0x80B497, 0x60A17B);
        registerBiomeColors(BiomeType.FOREST, 0x79C05A, 0x59AE30);
        registerBiomeColors(BiomeType.PLAINS, 0x91BD59, 0x77AB2F);
        registerBiomeColors(BiomeType.FLOWER_FOREST, 0x88BB67, 0x6BA941);
        registerBiomeColors(BiomeType.DESERT, 0xBFB755, 0xAEA42A);
    }

    private BiomeTint() {
    }

    private static void registerBiomeColors(BiomeType biome, int grassRgb, int foliageRgb) {
        int index = biome.ordinal();
        GRASS_COLORS[index] = grassRgb;
        FOLIAGE_COLORS[index] = foliageRgb;
    }

    public static void grassMultiplier(World world, int x, int z, float[] outRgb) {
        sampleBlendedMultiplier(world, x, z, GRASS_COLORS,
                PLAINS_GRASS_R, PLAINS_GRASS_G, PLAINS_GRASS_B, outRgb);
    }

    public static void foliageMultiplier(World world, int x, int z, float[] outRgb) {
        sampleBlendedMultiplier(world, x, z, FOLIAGE_COLORS,
                PLAINS_FOLIAGE_R, PLAINS_FOLIAGE_G, PLAINS_FOLIAGE_B, outRgb);
    }

    private static void sampleBlendedMultiplier(World world, int x, int z, int[] palette,
                                                float baseR, float baseG, float baseB, float[] outRgb) {
        if (world == null) {
            outRgb[0] = 1.0f;
            outRgb[1] = 1.0f;
            outRgb[2] = 1.0f;
            return;
        }
        int sumR = 0;
        int sumG = 0;
        int sumB = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int rgb = palette[world.getBiome(x + dx, z + dz).ordinal()];
                sumR += (rgb >>> 16) & 0xFF;
                sumG += (rgb >>> 8) & 0xFF;
                sumB += rgb & 0xFF;
            }
        }
        outRgb[0] = sumR / (9.0f * baseR);
        outRgb[1] = sumG / (9.0f * baseG);
        outRgb[2] = sumB / (9.0f * baseB);
    }

    public static float packMultiplier(float[] rgb) {
        return packMultiplier(rgb[0], rgb[1], rgb[2]);
    }

    public static float packMultiplier(float r, float g, float b) {
        float cr = Math.max(0.0f, r);
        float cg = Math.max(0.0f, g);
        float cb = Math.max(0.0f, b);
        float maxChannel = Math.max(cr, Math.max(cg, cb));

        if (maxChannel <= 1.0f) {
            int rByte = Math.round(cr * 255.0f);
            int gByte = Math.round(cg * 255.0f);
            int bByte = Math.round(cb * 255.0f);
            if (rByte >= 255 && gByte >= 255 && bByte >= 255) {
                return WHITE_PACKED_COLOR;
            }
            int packed = (255 << 24) | (bByte << 16) | (gByte << 8) | rByte;
            return NumberUtils.intToFloatColor(packed);
        }

        // Dùng kênh alpha <= 252 để mã hóa hệ số phóng đại (scale = 255 / aByte >= maxChannel)
        int aByte = Math.min(252, Math.max(1, (int) Math.floor(255.0f / maxChannel)));
        int rByte = Math.min(255, Math.round(cr * aByte));
        int gByte = Math.min(255, Math.round(cg * aByte));
        int bByte = Math.min(255, Math.round(cb * aByte));
        int packed = (aByte << 24) | (bByte << 16) | (gByte << 8) | rByte;
        return NumberUtils.intToFloatColor(packed);
    }
}
