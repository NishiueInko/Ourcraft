package com.voxelgame.world.item;

import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.block.WoolBlock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CreativeCatalog {

    public enum Tab {

        ALL("ALL"),

        BLOCKS("BLOCKS"),

        COMBAT("COMBAT"),

        FOOD("FOOD"),

        ITEMS("ITEMS");

        private final String label;

        Tab(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private static final Map<Tab, Item[]> BY_TAB = buildCatalog();

    private CreativeCatalog() {
    }

    public static Item[] getItems(Tab tab) {
        if (tab == null) {
            return BY_TAB.get(Tab.ALL);
        }
        return BY_TAB.get(tab);
    }

    public static int getItemCount(Tab tab) {
        return getItems(tab).length;
    }

    public static Item getItem(Tab tab, int index) {
        Item[] items = getItems(tab);
        if (index < 0 || index >= items.length) {
            return Item.NONE;
        }
        return items[index];
    }

    private static Map<Tab, Item[]> buildCatalog() {
        List<Item> all = new ArrayList<>(96);
        List<Item> blocks = new ArrayList<>(36);
        List<Item> combat = new ArrayList<>(20);
        List<Item> food = new ArrayList<>(24);
        List<Item> misc = new ArrayList<>(32);

        for (int id = 1; id < 256; id++) {
            Block block = Block.fromId((byte) id);
            if (block == null || block == Block.AIR || block.isLiquid() || block instanceof WoolBlock) {
                continue;
            }
            Item blockItem = Item.of(block);
            if (blockItem != null && !blockItem.isNone()) {
                all.add(blockItem);
                blocks.add(blockItem);
            }
        }

        List<Item> standalone = Item.allStandaloneItems();
        for (int i = 0; i < standalone.size(); i++) {
            Item item = standalone.get(i);
            if (item == null || item.isNone()) {
                continue;
            }
            all.add(item);
            if (item.isBlock()) {
                blocks.add(item);
            } else if (item instanceof FoodItem) {
                food.add(item);
            } else if (isCombatOrTool(item)) {
                combat.add(item);
            } else {
                misc.add(item);
            }
        }

        EnumMap<Tab, Item[]> map = new EnumMap<>(Tab.class);
        map.put(Tab.ALL, all.toArray(new Item[0]));
        map.put(Tab.BLOCKS, blocks.toArray(new Item[0]));
        map.put(Tab.COMBAT, combat.toArray(new Item[0]));
        map.put(Tab.FOOD, food.toArray(new Item[0]));
        map.put(Tab.ITEMS, misc.toArray(new Item[0]));
        return map;
    }

    private static boolean isCombatOrTool(Item item) {
        return item instanceof BowItem
                || item instanceof SpearItem
                || item instanceof ToolItem
                || item instanceof PotionItem
                || item == Item.ARROW
                || item == Item.TIPPED_ARROW_SLOWNESS
                || item == Item.TIPPED_ARROW_WEAKNESS;
    }
}
