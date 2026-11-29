package com.voxelgame.client.gui;

import com.voxelgame.core.SlotAccess;
import com.voxelgame.world.item.Item;

/**
 * Tập luật giao dịch ô dùng chung cho mọi màn hình container: nhặt, đặt, gộp stack,
 * hoán đổi hai stack khác loại, chia đôi stack và chuyển nhanh giữa hai khoảng ô.
 *
 * <p>Trước đây mỗi màn hình tự viết lại các nhánh if/else này nên hành vi dễ lệch nhau.
 * Nay chỉ còn một bản duy nhất; khác biệt giữa các chế độ được biểu diễn bằng tham số
 * tường minh ({@code clampPlacement}, {@code noOpConsumesClick}, {@code swapOnRightClick})
 * thay vì bằng bản sao mã nguồn.</p>
 *
 * <p>Mọi phương thức đều zero-GC: chỉ đọc/ghi số và tham chiếu có sẵn, không cấp phát
 * đối tượng mới trong Game Loop.</p>
 */
public final class SlotTransactions {

    /** Ngăn khởi tạo: lớp tiện ích chỉ chứa hàm tĩnh. */
    private SlotTransactions() {
    }

    /**
     * Xử lý click chuột trái trên một ô: nhặt cả stack, đặt vật phẩm, gộp cùng loại
     * hoặc hoán đổi hai stack khác loại.
     *
     * @param screen             màn hình đang giữ vật phẩm trên con trỏ
     * @param inv                container nhận thao tác
     * @param slot               chỉ số ô được click
     * @param clampPlacement     {@code true} để chỉ đặt tối đa một stack chuẩn (Survival),
     *                           {@code false} để đặt toàn bộ lượng đang cầm (Creative)
     * @param noOpConsumesClick  {@code true} nếu click vào stack đã đầy vẫn được coi là
     *                           đã xử lý (Creative), {@code false} để trả về thất bại (Survival)
     * @return {@code true} nếu có thay đổi hoặc thao tác được tiêu thụ
     */
    public static boolean leftClick(AbstractContainerScreen screen, SlotAccess inv, int slot,
                                    boolean clampPlacement, boolean noOpConsumesClick) {
        if (screen == null || inv == null || slot < 0) {
            return false;
        }

        Item slotItem = inv.getItem(slot);
        int slotCount = inv.getCount(slot);
        boolean slotEmpty = AbstractContainerScreen.isEmpty(slotItem, slotCount);
        boolean cursorEmpty = !screen.hasCursor();

        // Click vào hai ô trống: không có gì để làm.
        if (cursorEmpty && slotEmpty) {
            return false;
        }

        // Con trỏ trống: nhặt toàn bộ stack trong ô.
        if (cursorEmpty) {
            screen.setCursor(slotItem, slotCount);
            inv.setSlot(slot, Item.NONE, 0);
            screen.markDirty();
            return true;
        }

        Item cursor = screen.getCursorItem();
        int cursorCount = screen.getCursorCount();

        // Ô trống: đặt vật phẩm đang cầm xuống.
        if (slotEmpty) {
            int maxStack = maxStackOf(cursor);
            int placed = clampPlacement ? Math.min(maxStack, cursorCount) : cursorCount;
            inv.setSlot(slot, cursor, placed);
            screen.setCursorCount(cursorCount - placed);
            screen.markDirty();
            return true;
        }

        // Cùng loại: gộp thêm cho tới khi đầy stack.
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

        // Khác loại: hoán đổi hai stack.
        screen.setCursor(slotItem, slotCount);
        inv.setSlot(slot, cursor, cursorCount);
        screen.markDirty();
        return true;
    }

    /**
     * Xử lý click chuột phải trên một ô: chia đôi stack khi con trỏ trống, thả từng
     * đơn vị khi đang cầm vật phẩm, hoặc gộp thêm một đơn vị.
     *
     * @param screen           màn hình đang giữ vật phẩm trên con trỏ
     * @param inv              container nhận thao tác
     * @param slot             chỉ số ô được click
     * @param swapOnRightClick {@code true} để hoán đổi hai stack khác loại (Survival),
     *                         {@code false} để bỏ qua thao tác đó (Creative)
     * @return {@code true} nếu có thay đổi được thực hiện
     */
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

        // Con trỏ trống: nhặt nửa trên của stack (làm tròn lên).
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

        // Ô trống: thả đúng một đơn vị.
        if (slotEmpty) {
            inv.setSlot(slot, cursor, 1);
            screen.setCursorCount(cursorCount - 1);
            screen.markDirty();
            return true;
        }

        // Cùng loại: thêm một đơn vị nếu còn chỗ.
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

        // Khác loại: hoán đổi hai stack.
        screen.setCursor(slotItem, slotCount);
        inv.setSlot(slot, cursor, cursorCount);
        screen.markDirty();
        return true;
    }

    /**
     * Chuyển nhanh một lượng vật phẩm vào khoảng ô đích {@code [start..end]}:
     * ưu tiên gộp vào các stack cùng loại chưa đầy rồi mới đặt vào ô trống.
     *
     * @param inv    container đích
     * @param item   vật phẩm cần chuyển
     * @param amount số lượng cần chuyển
     * @param start  chỉ số ô bắt đầu (bao gồm)
     * @param end    chỉ số ô kết thúc (bao gồm)
     * @return số lượng còn dư chưa chuyển được (0 nếu chuyển hết)
     */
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

        // Lượt 1: gộp vào các stack cùng loại còn chỗ.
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

        // Lượt 2: đặt vào các ô trống.
        for (int i = start; i <= end && remaining > 0; i++) {
            if (AbstractContainerScreen.isEmpty(inv.getItem(i), inv.getCount(i))) {
                int add = Math.min(maxStack, remaining);
                inv.setSlot(i, item, add);
                remaining -= add;
            }
        }

        return remaining;
    }

    /**
     * Lấy kích thước stack tối đa hợp lệ của một vật phẩm, luôn tối thiểu 1 để tránh
     * vòng lặp đặt 0 vật phẩm.
     *
     * @param item vật phẩm cần đọc
     * @return kích thước stack tối đa, tối thiểu 1
     */
    private static int maxStackOf(Item item) {
        return Math.max(1, item.getMaxStackSize());
    }
}
