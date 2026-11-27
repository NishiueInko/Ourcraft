package com.voxelgame.world.level;

import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.IntSet;

final class BlockUpdateQueue {
    private final IntArray entries = new IntArray(64);
    private final IntSet pending = new IntSet(64);
    private int head;

    void add(int x, int y, int z) {
        if (x >= 0 && x < World.WORLD_SIZE_X && y >= 0 && y < World.WORLD_SIZE_Y
                && z >= 0 && z < World.WORLD_SIZE_Z) {
            int packed = (x << 19) | (z << 8) | y;
            if (pending.add(packed)) {
                entries.add(packed);
            }
        }
    }

    boolean hasNext() {
        return head < entries.size;
    }

    int next() {
        int packed = entries.get(head++);
        pending.remove(packed);
        return packed;
    }

    void clear() {
        head = 0;
        entries.clear();
        pending.clear();
    }
}
