package com.voxelgame.client.gui;

import com.voxelgame.core.SlotAccess;
import com.voxelgame.world.item.Item;

public final class SlotTransactions {

    private SlotTransactions() {
    }

    public static boolean leftClick(AbstractContainerScreen screen, SlotAccess inv, int slot,
                                    boolean clampPlacement, boolean noOpConsumesClick) {
        if (screen == null || inv == null || slot < 0) {
            return false;
        }

        Item slotItem = inv.getItem(slot);
        int slotCount = inv.getCount(slot);
        boolean slotEmpty = AbstractContainerScreen.isEmpty(slotItem, slotCount);
        boolean cursorEmpty = !screen.hasCursor();

        // Click vào hai ô trống: không có gì để làm
        if (cursorEmpty && slotEmpty) {
            return false;
        }

        // Con trỏ trống: nhặt toàn bộ stack trong ô
        if (cursorEmpty) {
            screen.setCursor(slotItem, slotCount);
            inv.setSlot(slot, Item.NONE, 0);
            screen.markDirty();
            return true;
        }

        Item cursor = screen.getCursorItem();
        int cursorCount = screen.getCursorCount();

        // Ô trống: đặt vật phẩm đang cầm xuống
        if (slotEmpty) {
            int maxStack = maxStackOf(cursor);
            int placed = clampPlacement ? Math.min(maxStack, cursorCount) : cursorCount;
            inv.setSlot(slot, cursor, placed);
            screen.setCursorCount(cursorCount - placed);
            screen.markDirty();
            return true;
        }

        // Cùng loại: gộp thêm cho tới khi đầy stack
        if (cursor == slotItem) {
            int maxStack = maxStackOf(slotItem);
            if (slotCount >= maxStack) {
                if (!noOpConsumesClick) {
                    return false;
                }
                screen.markDirty();
                return true;
            }
            int add = Math.min(maxStack - slotCount, cursorCount);
            inv.setSlot(slot, slotItem, slotCount + add);
            screen.setCursorCount(cursorCount - add);
            screen.markDirty();
            return true;
        }

        // Khác loại: hoán đổi hai stack
        screen.setCursor(slotItem, slotCount);
        inv.setSlot(slot, cursor, cursorCount);
        screen.markDirty();
        return true;
    }

    public static boolean rightClick(AbstractContainerScreen screen, SlotAccess inv, int slot,
                                     boolean swapOnRightClick) {
        if (screen == null || inv == null || slot < 0) {
            return false;
        }

        Item slotItem = inv.getItem(slot);
        int slotCount = inv.getCount(slot);
        boolean slotEmpty = AbstractContainerScreen.isEmpty(slotItem, slotCount);
        boolean cursorEmpty = !screen.hasCursor();

        if (cursorEmpty && slotEmpty) {
            return false;
        }

        // Con trỏ trống: nhặt nửa trên của stack (làm tròn lên)
        if (cursorEmpty) {
            int pick = (slotCount + 1) / 2;
            int remain = slotCount - pick;
            screen.setCursor(slotItem, pick);
            inv.setSlot(slot, remain > 0 ? slotItem : Item.NONE, remain);
            screen.markDirty();
            return true;
        }

        Item cursor = screen.getCursorItem();
        int cursorCount = screen.getCursorCount();

        // Ô trống: thả đúng một đơn vị
        if (slotEmpty) {
            inv.setSlot(slot, cursor, 1);
            screen.setCursorCount(cursorCount - 1);
            screen.markDirty();
            return true;
        }

        // Cùng loại: thêm một đơn vị nếu còn chỗ
        if (cursor == slotItem) {
            int maxStack = maxStackOf(slotItem);
            if (slotCount >= maxStack) {
                return false;
            }
            inv.setSlot(slot, slotItem, slotCount + 1);
            screen.setCursorCount(cursorCount - 1);
            screen.markDirty();
            return true;
        }

        if (!swapOnRightClick) {
            return false;
        }

        // Khác loại: hoán đổi hai stack
        screen.setCursor(slotItem, slotCount);
        inv.setSlot(slot, cursor, cursorCount);
        screen.markDirty();
        return true;
    }

    public static int moveIntoRange(SlotAccess inv, Item item, int amount, int start, int end) {
        if (inv == null || item == null || item.isNone() || amount <= 0) {
            return amount;
        }
        int rawMaxStack = item.getMaxStackSize();
        if (rawMaxStack <= 0) {
            return amount;
        }
        int maxStack = Math.max(1, rawMaxStack);
        int remaining = amount;

        // Lượt 1: gộp vào các stack cùng loại còn chỗ
        for (int i = start; i <= end && remaining > 0; i++) {
            if (inv.getItem(i) == item) {
                int current = inv.getCount(i);
                if (current < maxStack) {
                    int add = Math.min(maxStack - current, remaining);
                    inv.setSlot(i, item, current + add);
                    remaining -= add;
                }
            }
        }

        // Lượt 2: đặt vào các ô trống
        for (int i = start; i <= end && remaining > 0; i++) {
            if (AbstractContainerScreen.isEmpty(inv.getItem(i), inv.getCount(i))) {
                int add = Math.min(maxStack, remaining);
                inv.setSlot(i, item, add);
                remaining -= add;
            }
        }

        return remaining;
    }

    private static int maxStackOf(Item item) {
        return Math.max(1, item.getMaxStackSize());
    }
}
