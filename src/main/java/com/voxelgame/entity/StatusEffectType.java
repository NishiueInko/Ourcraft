package com.voxelgame.entity;

public enum StatusEffectType {
    HUNGER, WEAKNESS, SLOWNESS, POISON;

    public static final int COUNT = values().length;

    public static StatusEffectType at(int index) {
        return switch (index) {
            case 0 -> HUNGER;
            case 1 -> WEAKNESS;
            case 2 -> SLOWNESS;
            case 3 -> POISON;
            default -> throw new IndexOutOfBoundsException(index);
        };
    }
}
