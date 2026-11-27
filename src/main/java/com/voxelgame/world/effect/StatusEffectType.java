package com.voxelgame.world.effect;

public enum StatusEffectType {
    HUNGER, WEAKNESS, SLOWNESS, POISON, FIRE_RESISTANCE, WATER_BREATHING, SWIFTNESS;

    public static final int COUNT = values().length;

    public static StatusEffectType at(int index) {
        return switch (index) {
            case 0 -> HUNGER;
            case 1 -> WEAKNESS;
            case 2 -> SLOWNESS;
            case 3 -> POISON;
            case 4 -> FIRE_RESISTANCE;
            case 5 -> WATER_BREATHING;
            case 6 -> SWIFTNESS;
            default -> throw new IndexOutOfBoundsException(index);
        };
    }
}
