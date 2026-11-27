package com.voxelgame.world.entity.projectile;

import com.voxelgame.world.effect.StatusEffectType;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.item.Item;

public enum ArrowType {
    NORMAL(null), SLOWNESS(StatusEffectType.SLOWNESS), WEAKNESS(StatusEffectType.WEAKNESS);

    private static final float EFFECT_SECONDS = 30f;
    private final StatusEffectType effect;

    ArrowType(StatusEffectType effect) {
        this.effect = effect;
    }

    void apply(LivingEntity target) {
        if (effect != null) {
            target.applyEffect(effect, 0, EFFECT_SECONDS);
        }
    }

    public Item toItem() {
        return switch (this) {
            case NORMAL -> Item.ARROW;
            case SLOWNESS -> Item.TIPPED_ARROW_SLOWNESS;
            case WEAKNESS -> Item.TIPPED_ARROW_WEAKNESS;
        };
    }
}
