package com.voxelgame.engine;

final class TerrainNoise {

    private static final float OCTAVE_WEIGHT = 1.75f;

    private TerrainNoise() {
    }

    static long hash(long seed, int x, int z) {
        long value = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    static float unit(long seed, int x, int z) {
        return (hash(seed, x, z) >>> 40) * 0x1.0p-24f;
    }

    static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    static float mix(float start, float end, float t) {
        return start + (end - start) * t;
    }

    static float fractal(long seed, float x, float z) {
        return (value(seed, x, z)
                + 0.5f * value(seed + 1, x * 2f, z * 2f)
                + 0.25f * value(seed + 2, x * 4f, z * 4f)) / OCTAVE_WEIGHT;
    }

    private static float value(long seed, float x, float z) {
        int cellX = (int) Math.floor(x);
        int cellZ = (int) Math.floor(z);
        float amountX = smooth(x - cellX);
        float amountZ = smooth(z - cellZ);
        float near = mix(unit(seed, cellX, cellZ), unit(seed, cellX + 1, cellZ), amountX);
        float far = mix(unit(seed, cellX, cellZ + 1), unit(seed, cellX + 1, cellZ + 1), amountX);
        return mix(near, far, amountZ) * 2f - 1f;
    }
}
