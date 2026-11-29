package com.voxelgame.world.entity.player;

import com.voxelgame.core.SlotAccess;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;

public class PlayerInventory implements SlotAccess {

    public static final int HOTBAR_SLOTS = Hotbar.SLOT_COUNT;

    public static final int BACKPACK_SLOTS = 27;

    public static final int TOTAL_SLOTS = HOTBAR_SLOTS + BACKPACK_SLOTS;

    public static final int ARMOR_SLOTS = 4;

    public static final int CRAFT_SLOTS = 4;

    private final Hotbar hotbar;
    private final Item[] backpackItems = new Item[BACKPACK_SLOTS];
    private final int[] backpackCounts = new int[BACKPACK_SLOTS];

    private final Item[] armorItems = new Item[ARMOR_SLOTS];
    private final int[] armorCounts = new int[ARMOR_SLOTS];
    private Item offhandItem = Item.NONE;
    private int offhandCount;

    private final Item[] craftItems = new Item[CRAFT_SLOTS];
    private final int[] craftCounts = new int[CRAFT_SLOTS];

    public PlayerInventory() {
        this(new Hotbar());
    }

    public PlayerInventory(Hotbar hotbar) {
        this.hotbar = (hotbar != null) ? hotbar : new Hotbar();
        for (int i = 0; i < BACKPACK_SLOTS; i++) {
            backpackItems[i] = Item.NONE;
            backpackCounts[i] = 0;
        }
        this.hotbar.attachOwner(this);
        for (int i = 0; i < ARMOR_SLOTS; i++) {
            armorItems[i] = Item.NONE;
            armorCounts[i] = 0;
        }
        for (int i = 0; i < CRAFT_SLOTS; i++) {
            craftItems[i] = Item.NONE;
            craftCounts[i] = 0;
        }
    }

    public Item getArmorItem(int index) {
        return (index < 0 || index >= ARMOR_SLOTS) ? Item.NONE : armorItems[index];
    }

    public int getArmorCount(int index) {
        return (index < 0 || index >= ARMOR_SLOTS) ? 0 : armorCounts[index];
    }

    public void setArmorSlot(int index, Item item, int count) {
        if (index < 0 || index >= ARMOR_SLOTS) {
            return;
        }
        if (item == null || item.isNone() || count <= 0) {
            armorItems[index] = Item.NONE;
            armorCounts[index] = 0;
        } else {
            armorItems[index] = item;
            armorCounts[index] = Math.min(item.getMaxStackSize(), count);
        }
    }

    public Item getOffhandItem() {
        return offhandItem;
    }

    public int getOffhandCount() {
        return offhandCount;
    }

    public void setOffhandSlot(Item item, int count) {
        if (item == null || item.isNone() || count <= 0) {
            offhandItem = Item.NONE;
            offhandCount = 0;
        } else {
            offhandItem = item;
            offhandCount = Math.min(item.getMaxStackSize(), count);
        }
    }

    public Item getCraftItem(int index) {
        return (index < 0 || index >= CRAFT_SLOTS) ? Item.NONE : craftItems[index];
    }

    public int getCraftCount(int index) {
        return (index < 0 || index >= CRAFT_SLOTS) ? 0 : craftCounts[index];
    }

    public void setCraftSlot(int index, Item item, int count) {
        if (index < 0 || index >= CRAFT_SLOTS) {
            return;
        }
        if (item == null || item.isNone() || count <= 0) {
            craftItems[index] = Item.NONE;
            craftCounts[index] = 0;
        } else {
            craftItems[index] = item;
            craftCounts[index] = Math.min(item.getMaxStackSize(), count);
        }
    }

    public Hotbar getHotbar() {
        return hotbar;
    }

    public Item getItem(int slot) {
        if (slot < 0 || slot >= TOTAL_SLOTS) {
            return Item.NONE;
        }
        if (slot < HOTBAR_SLOTS) {
            return hotbar.getSlotItem(slot);
        }
        return backpackItems[slot - HOTBAR_SLOTS];
    }

    public int getCount(int slot) {
        if (slot < 0 || slot >= TOTAL_SLOTS) {
            return 0;
        }
        if (slot < HOTBAR_SLOTS) {
            return hotbar.getSlotCount(slot);
        }
        return backpackCounts[slot - HOTBAR_SLOTS];
    }

    public void setSlot(int slot, Block block, int count) {
        setSlot(slot, Item.of(block), count);
    }

    public void setSlot(int slot, Item item, int count) {
        if (slot < 0 || slot >= TOTAL_SLOTS) {
            return;
        }
        if (slot < HOTBAR_SLOTS) {
            hotbar.setSlot(slot, item, count);
            return;
        }
        int backpackIndex = slot - HOTBAR_SLOTS;
        if (item == null || item.isNone() || count <= 0) {
            backpackItems[backpackIndex] = Item.NONE;
            backpackCounts[backpackIndex] = 0;
        } else {
            backpackItems[backpackIndex] = item;
            backpackCounts[backpackIndex] = Math.min(item.getMaxStackSize(), count);
        }
    }

    public boolean addItem(Block block, int amount) {
        return addItem(Item.of(block), amount);
    }

    public boolean addItem(Item item, int amount) {
        return addItemUpTo(item, amount) > 0;
    }

    public int addItemUpTo(Item item, int amount) {
        if (item == null || item.isNone() || amount <= 0) {
            return 0;
        }

        int maxStack = item.getMaxStackSize();
        if (maxStack <= 0) {
            return 0;
        }

        int remaining = amount;

        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (getItem(i) == item) {
                int current = getCount(i);
                if (current < maxStack) {
                    int spaceLeft = maxStack - current;
                    int toAdd = Math.min(spaceLeft, remaining);
                    setSlot(i, item, current + toAdd);
                    remaining -= toAdd;
                    if (remaining == 0) {
                        return amount;
                    }
                }
            }
        }

        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (getItem(i).isNone() || getCount(i) <= 0) {
                int toAdd = Math.min(maxStack, remaining);
                setSlot(i, item, toAdd);
                remaining -= toAdd;
                if (remaining == 0) {
                    return amount;
                }
            }
        }

        return amount - remaining;
    }

    public int consumeFromSlot(int slot, int amount) {
        if (slot < 0 || slot >= TOTAL_SLOTS || amount <= 0) {
            return 0;
        }
        Item current = getItem(slot);
        int currentCount = getCount(slot);
        if (current.isNone() || currentCount <= 0) {
            return 0;
        }
        int taken = Math.min(amount, currentCount);
        int remaining = currentCount - taken;
        setSlot(slot, remaining > 0 ? current : Item.NONE, remaining);
        return taken;
    }
}
