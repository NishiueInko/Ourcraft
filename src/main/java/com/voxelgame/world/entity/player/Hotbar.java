package com.voxelgame.world.entity.player;

import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;

public class Hotbar {

    public static final int SLOT_COUNT = 9;

    public static final int MAX_STACK_SIZE = 64;

    private final Item[] slotItems = new Item[SLOT_COUNT];
    private final int[] slotCounts = new int[SLOT_COUNT];

    private PlayerInventory owner;

    private int selectedSlot = 0;

    public Hotbar() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotItems[i] = Item.NONE;
            slotCounts[i] = 0;
        }

        // Trang bị sẵn 5 loại Block cơ bản ở 5 ô đầu (giữ nguyên hành vi cũ)
        setSlot(0, Block.DIRT, 16);
        setSlot(1, Block.GRASS, 16);
        setSlot(2, Block.STONE, 16);
        setSlot(3, Block.OAK_LOG, 12);
        setSlot(4, Block.OAK_LEAVES, 16);
        // Ô 6 (chỉ số 5) để trống; các ô 7–9 trang bị công cụ tương tác mob
        setSlot(6, Item.SHEARS, 1);
        setSlot(7, Item.FLINT_AND_STEEL, 1);
        setSlot(8, Item.BUCKET, 1);
    }

    public void setSlot(int slotIndex, Block type, int count) {
        setSlot(slotIndex, Item.of(type), count);
    }

    public void setSlot(int slotIndex, Item item, int count) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return;
        }
        if (item == null || item.isNone() || count <= 0) {
            slotItems[slotIndex] = Item.NONE;
            slotCounts[slotIndex] = 0;
        } else {
            slotItems[slotIndex] = item;
            slotCounts[slotIndex] = Math.min(item.getMaxStackSize(), count);
        }
    }

    public void selectSlot(int slotIndex) {
        if (slotIndex >= 0 && slotIndex < SLOT_COUNT) {
            this.selectedSlot = slotIndex;
        }
    }

    public void scroll(double scrollYOffset) {
        if (Math.abs(scrollYOffset) < 0.01) {
            return;
        }
        int step = (scrollYOffset > 0) ? -1 : 1;
        this.selectedSlot = (this.selectedSlot + step + SLOT_COUNT) % SLOT_COUNT;
    }

    public boolean addItem(Block type, int amount) {
        return addItem(Item.of(type), amount);
    }

    void attachOwner(PlayerInventory owner) {
        this.owner = owner;
    }

    public boolean addItem(Item item, int amount) {
        return addItemUpTo(item, amount) > 0;
    }

    public int addItemUpTo(Item item, int amount) {
        if (owner != null) {
            return owner.addItemUpTo(item, amount);
        }
        return addLocalItemUpTo(item, amount);
    }

    private int addLocalItemUpTo(Item item, int amount) {
        if (item == null || item.isNone() || amount <= 0) {
            return 0;
        }

        int maxStack = item.getMaxStackSize();
        if (maxStack <= 0) {
            return 0;
        }
        int remaining = amount;

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slotItems[i] == item && slotCounts[i] < maxStack) {
                int spaceLeft = maxStack - slotCounts[i];
                int toAdd = Math.min(spaceLeft, remaining);
                slotCounts[i] += toAdd;
                remaining -= toAdd;
                if (remaining == 0) {
                    return amount;
                }
            }
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slotItems[i].isNone() || slotCounts[i] <= 0) {
                slotItems[i] = item;
                int toAdd = Math.min(maxStack, remaining);
                slotCounts[i] = toAdd;
                remaining -= toAdd;
                if (remaining == 0) {
                    return amount;
                }
            }
        }

        return amount - remaining;
    }

    public Block consumeSelectedItem() {
        Item selected = slotItems[selectedSlot];
        if (!selected.isBlock() || slotCounts[selectedSlot] <= 0) {
            return Block.AIR;
        }
        consumeSelectedItemStack();
        return selected.getBlock();
    }

    public Item consumeSelectedItemStack() {
        Item current = slotItems[selectedSlot];
        int currentCount = slotCounts[selectedSlot];

        if (current.isNone() || currentCount <= 0) {
            return Item.NONE;
        }

        slotCounts[selectedSlot] = currentCount - 1;
        if (slotCounts[selectedSlot] <= 0) {
            slotCounts[selectedSlot] = 0;
            slotItems[selectedSlot] = Item.NONE;
        }

        return current;
    }

    public int getSelectedSlot() {
        return selectedSlot;
    }

    public Item getSelectedItem() {
        return slotItems[selectedSlot];
    }

    public Block getSelectedBlock() {
        return slotItems[selectedSlot].getBlock();
    }

    public Block getSelectedBlockType() {
        return getSelectedBlock();
    }

    public int getSelectedCount() {
        return slotCounts[selectedSlot];
    }

    public Item getSlotItem(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return Item.NONE;
        }
        return slotItems[slotIndex];
    }

    public Block getSlotBlock(int slotIndex) {
        return getSlotItem(slotIndex).getBlock();
    }

    public Block getSlotType(int slotIndex) {
        return getSlotBlock(slotIndex);
    }

    public int getSlotCount(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return 0;
        }
        return slotCounts[slotIndex];
    }
}
