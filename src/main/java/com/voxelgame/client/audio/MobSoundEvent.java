package com.voxelgame.client.audio;

import java.util.Locale;

public enum MobSoundEvent {
    AMBIENT, HURT, DEATH, STEP,
    CREEPER_PRIMED, EXPLODE(32f), BOW_SHOOT,
    ENDERMAN_STARE, ENDERMAN_TELEPORT, ENDERMAN_SCREAM(32f),
    WITCH_THROW, WITCH_DRINK, GOAT_RAM, GOAT_SCREAM(28f),
    WOLF_GROWL, CAMEL_DASH, HUSK_CONVERT, SPEAR_CHARGE;

    private static final float NORMAL_RANGE = 16f;

    private final String assetName;
    private final float defaultRange;

    MobSoundEvent() {
        this(NORMAL_RANGE);
    }

    MobSoundEvent(float defaultRange) {
        this.defaultRange = defaultRange;
        assetName = name().toLowerCase(Locale.ROOT);
    }

    public String assetName() {
        return assetName;
    }

    public static boolean usesBlockSteps(String mobId) {
        return switch (mobId) {
            case "creeper", "enderman", "fox", "witch" -> true;
            default -> false;
        };
    }

    public float defaultRange() {
        return defaultRange;
    }
}
