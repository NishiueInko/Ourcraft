package com.voxelgame.core;

import com.voxelgame.world.item.Item;

public interface SlotAccess {

    Item getItem(int slot);

    int getCount(int slot);

    void setSlot(int slot, Item item, int count);
}
