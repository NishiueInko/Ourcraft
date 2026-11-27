package com.voxelgame.entity;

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
        // Nhóm thịt sống và thịt chín
        register(map, Item.BEEF, 3, 1.8f);
        register(map, Item.COOKED_BEEF, 8, 12.8f);
        register(map, Item.PORKCHOP, 3, 1.8f);
        register(map, Item.COOKED_PORKCHOP, 8, 12.8f);
        register(map, Item.MUTTON, 2, 1.2f);
        register(map, Item.COOKED_MUTTON, 6, 9.6f);
        register(map, Item.CHICKEN, 2, 1.2f, StatusEffectType.HUNGER, 30.0f, 0, 0.30f);
        register(map, Item.COOKED_CHICKEN, 6, 7.2f);
        register(map, Item.RABBIT, 3, 1.8f);
        register(map, Item.COOKED_RABBIT, 5, 6.0f);

        // Nhóm cá sống và cá chín
        register(map, Item.COD, 2, 0.4f);
        register(map, Item.COOKED_COD, 5, 6.0f);
        register(map, Item.SALMON, 2, 0.4f);
        register(map, Item.COOKED_SALMON, 6, 9.6f);

        // Nhóm nông sản và món gây hiệu ứng bất lợi
        register(map, Item.CARROT, 3, 3.6f);
        register(map, Item.POTATO, 1, 0.6f);
        register(map, Item.BAKED_POTATO, 5, 6.0f);
        register(map, Item.ROTTEN_FLESH, 4, 0.8f, StatusEffectType.HUNGER, 30.0f, 0, 0.80f);
        register(map, Item.SPIDER_EYE, 2, 3.2f, StatusEffectType.POISON, 4.0f, 0, 1.0f);

        FOODS = Collections.unmodifiableMap(map);
    }

    private FoodRegistry() {
    }

    private static void register(Map<Item, FoodSpec> map, Item item, int nutrition, float saturation) {
        map.put(item, new FoodSpec(nutrition, saturation, null, 0.0f, 0, 0.0f));
    }

    private static void register(Map<Item, FoodSpec> map, Item item, int nutrition, float saturation,
                                 StatusEffectType effect, float durationSeconds, int amplifier, float effectChance) {
        map.put(item, new FoodSpec(nutrition, saturation, effect, durationSeconds, amplifier, effectChance));
    }

    public static FoodSpec of(Item item) {
        if (item == null) {
            return null;
        }
        return FOODS.get(item);
    }

    public static boolean isFood(Item item) {
        return of(item) != null;
    }

    public static int count() {
        return FOODS.size();
    }
}
