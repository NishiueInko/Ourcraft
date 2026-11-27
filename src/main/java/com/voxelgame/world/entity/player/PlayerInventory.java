package com.voxelgame.world.entity.player;

import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;

public class PlayerInventory {

    public static final int HOTBAR_SLOTS = Hotbar.SLOT_COUNT;

    public static final int BACKPACK_SLOTS = 27;

    public static final int TOTAL_SLOTS = HOTBAR_SLOTS + BACKPACK_SLOTS;

    private final Hotbar hotbar;
    private final Item[] backpackItems = new Item[BACKPACK_SLOTS];
    private final int[] backpackCounts = new int[BACKPACK_SLOTS];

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
