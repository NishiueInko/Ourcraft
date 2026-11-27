package com.voxelgame.world.item;

import com.voxelgame.world.effect.StatusEffectType;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

public final class FoodRegistry {

    public record FoodSpec(
            int nutrition,
            float saturation,
            StatusEffectType effect,
            float durationSeconds,
            int amplifier,
            float effectChance
    ) {
    }

    private static final Map<Item, FoodSpec> FOODS;

    static {
        IdentityHashMap<Item, FoodSpec> map = new IdentityHashMap<>(24);
        for (Item item : Item.allStandaloneItems()) {
            if (item instanceof FoodItem foodItem) {
                map.put(foodItem, foodItem.getFoodSpec());
            }
        }
        FOODS = Collections.unmodifiableMap(map);
    }

    private FoodRegistry() {
    }

    public static FoodSpec of(Item item) {
        if (item == null) {
            return null;
        }
        if (item instanceof FoodItem foodItem) {
            return foodItem.getFoodSpec();
        }
        return FOODS.get(item);
    }

    public static boolean isFood(Item item) {
        return item instanceof FoodItem;
    }

    public static int count() {
        return FOODS.size();
    }
}
