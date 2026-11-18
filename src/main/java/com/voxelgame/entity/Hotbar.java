package com.voxelgame.entity;

public class Hotbar {

    // Tổng số ô trên thanh Hotbar
    public static final int SLOT_COUNT = 9;
    // Số lượng cộng dồn tối đa trong 1 ô (64 blocks/stack chuẩn Minecraft)
    public static final int MAX_STACK_SIZE = 64;

    private final Block[] slotTypes = new Block[SLOT_COUNT];
    private final int[] slotCounts = new int[SLOT_COUNT];

    // Chỉ số ô đang được người chơi chọn hiện tại (0..8, tương ứng phím 1..9)
    private int selectedSlot = 0;

    public Hotbar() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotTypes[i] = Block.AIR;
            slotCounts[i] = 0;
        }

        setSlot(0, Block.DIRT, 16);
        setSlot(1, Block.GRASS, 16);
        setSlot(2, Block.STONE, 16);
        setSlot(3, Block.OAK_LOG, 12);
        setSlot(4, Block.OAK_LEAVES, 16);
    }

    public void setSlot(int slotIndex, Block type, int count) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return;
        }
        if (type == null || type == Block.AIR || count <= 0) {
            slotTypes[slotIndex] = Block.AIR;
            slotCounts[slotIndex] = 0;
        } else {
            slotTypes[slotIndex] = type;
            slotCounts[slotIndex] = Math.min(MAX_STACK_SIZE, count);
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
        if (type == null || type == Block.AIR || amount <= 0) {
            return false;
        }

        int remaining = amount;

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slotTypes[i] == type && slotCounts[i] < MAX_STACK_SIZE) {
                int spaceLeft = MAX_STACK_SIZE - slotCounts[i];
                int toAdd = Math.min(spaceLeft, remaining);
                slotCounts[i] += toAdd;
                remaining -= toAdd;
                if (remaining == 0) {
                    return true;
                }
            }
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slotTypes[i] == Block.AIR || slotCounts[i] <= 0) {
                slotTypes[i] = type;
                int toAdd = Math.min(MAX_STACK_SIZE, remaining);
                slotCounts[i] = toAdd;
                remaining -= toAdd;
                if (remaining == 0) {
                    return true;
                }
            }
        }

        return remaining < amount;
    }

    public Block consumeSelectedItem() {
        Block currentType = slotTypes[selectedSlot];
        int currentCount = slotCounts[selectedSlot];

        if (currentType == Block.AIR || currentCount <= 0) {
            return Block.AIR;
        }

        slotCounts[selectedSlot] = currentCount - 1;
        if (slotCounts[selectedSlot] <= 0) {
            slotCounts[selectedSlot] = 0;
            slotTypes[selectedSlot] = Block.AIR;
        }

        return currentType;
    }

    public int getSelectedSlot() {
        return selectedSlot;
    }

    public Block getSelectedBlock() {
        return slotTypes[selectedSlot];
    }

    public Block getSelectedBlockType() {
        return slotTypes[selectedSlot];
    }

    public int getSelectedCount() {
        return slotCounts[selectedSlot];
    }

    public Block getSlotBlock(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return Block.AIR;
        }
        return slotTypes[slotIndex];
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
