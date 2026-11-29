package com.voxelgame.core;

import com.voxelgame.world.item.Item;

/**
 * Hợp đồng truy cập tối thiểu vào một dãy ô chứa vật phẩm (container).
 *
 * <p>Giao diện này tách logic giao dịch ô (nhặt, đặt, gộp, hoán đổi) khỏi cấu trúc
 * lưu trữ cụ thể. {@link com.voxelgame.world.entity.player.PlayerInventory} (36 ô),
 * rương, lò nung hay bất kỳ container tương lai nào chỉ cần triển khai ba phương thức
 * dưới đây là dùng lại được toàn bộ {@code SlotTransactions}.</p>
 *
 * <p>THỂ HIỆN TÍNH TRỪU TƯỢNG (Abstraction): lớp giao diện UI chỉ làm việc với hợp đồng
 * {@code getItem/getCount/setSlot}, không phụ thuộc vào mảng vật phẩm bên trong.
 * THỂ HIỆN TÍNH ĐA HÌNH (Polymorphism): cùng một đoạn xử lý click phục vụ nhiều kiểu
 * container khác nhau thông qua tham chiếu {@code SlotAccess}.</p>
 */
public interface SlotAccess {

    /**
     * Đọc loại vật phẩm tại một ô.
     *
     * @param slot chỉ số ô trong container
     * @return vật phẩm tại ô, hoặc {@link Item#NONE} nếu ô trống
     */
    Item getItem(int slot);

    /**
     * Đọc số lượng vật phẩm tại một ô.
     *
     * @param slot chỉ số ô trong container
     * @return số lượng (0 nếu ô trống hoặc ngoài phạm vi)
     */
    int getCount(int slot);

    /**
     * Ghi đè vật phẩm và số lượng vào một ô.
     *
     * @param slot  chỉ số ô trong container
     * @param item  vật phẩm cần đặt (dùng {@link Item#NONE} để làm trống ô)
     * @param count số lượng cần đặt
     */
    void setSlot(int slot, Item item, int count);
}
