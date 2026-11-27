package com.voxelgame.world.level;

import com.voxelgame.core.Tickable;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.block.WoolBlock;

import com.badlogic.gdx.utils.IntSet;
import java.util.Arrays;
import java.util.Random;

public final class LeafDecaySystem implements Tickable {

    public static final int PERSISTENT_LEAF_STATE = 1;

    public static final int MAX_LOG_DISTANCE = 6;

    public static final float SHEARS_MINING_MULTIPLIER = 5.0f;

    private static final int GRID_SPAN = MAX_LOG_DISTANCE * 2 + 1;
    private static final int GRID_VOLUME = GRID_SPAN * GRID_SPAN * GRID_SPAN;

    private static final float STICK_DROP_CHANCE = 0.02f;

    private static final float DECAY_STEP_SECONDS = 0.15f;
    private static final int MAX_CHECKS_PER_STEP = 16;
    private static final int PENDING_CAPACITY = 2048;

    private static final int[] DX = {1, -1, 0, 0, 0, 0};
    private static final int[] DY = {0, 0, 1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 0, 0, 1, -1};

    private static final int[] BFS_QUEUE = new int[GRID_VOLUME];

    private static final int[] VISITED_STAMP = new int[GRID_VOLUME];
    private static int currentVisitStamp = 1;

    private static final Random DROP_RANDOM = new Random(World.WORLD_SEED ^ 0x4C454146L);

    private final int[] pendingQueue = new int[PENDING_CAPACITY];
    private final IntSet pendingSet = new IntSet(PENDING_CAPACITY * 2);
    private int head;
    private int tail;
    private int count;
    private float elapsed;

    public static boolean isLeaf(Block block) {
        return block == Block.OAK_LEAVES || block == Block.SPRUCE_LEAVES;
    }

    public static boolean isLeafId(byte blockId) {
        return blockId == Block.OAK_LEAVES.getId() || blockId == Block.SPRUCE_LEAVES.getId();
    }

    public static boolean isLogId(byte blockId) {
        return blockId == Block.OAK_LOG.getId() || blockId == Block.SPRUCE_LOG.getId();
    }

    public static boolean isDecayableLeaf(World world, int x, int y, int z) {
        if (world == null || !world.isInsideWorld(x, y, z)) {
            return false;
        }
        return isLeafId(world.getBlock(x, y, z))
                && (world.getBlockState(x, y, z) & PERSISTENT_LEAF_STATE) == 0;
    }

    public static float miningSpeedMultiplier(Item heldItem, Block target) {
        return heldItem != null ? heldItem.getMiningSpeedMultiplier(target) : 1.0f;
    }

    public static boolean isConnectedToLog(World world, int startX, int startY, int startZ) {
        if (world == null || !world.isInsideWorld(startX, startY, startZ)) {
            return false;
        }
        if (!isLeafId(world.getBlock(startX, startY, startZ))) {
            return false;
        }

        // Tăng nhãn lượt duyệt để đánh dấu đã thăm mà không cấp phát mảng boolean mới
        currentVisitStamp++;
        if (currentVisitStamp <= 0) {
            Arrays.fill(VISITED_STAMP, 0);
            currentVisitStamp = 1;
        }
        int stamp = currentVisitStamp;

        int centerIdx = (MAX_LOG_DISTANCE * GRID_SPAN + MAX_LOG_DISTANCE) * GRID_SPAN + MAX_LOG_DISTANCE;
        VISITED_STAMP[centerIdx] = stamp;

        int qHead = 0;
        int qTail = 0;
        BFS_QUEUE[qTail++] = centerIdx << 4;

        while (qHead < qTail) {
            int entry = BFS_QUEUE[qHead++];
            int idx = entry >>> 4;
            int dist = entry & 0xF;

            // Giải mã tọa độ cục bộ trong hộp 13×13×13
            int lz = idx % GRID_SPAN;
            int tmp = idx / GRID_SPAN;
            int ly = tmp % GRID_SPAN;
            int lx = tmp / GRID_SPAN;

            int wx = startX + (lx - MAX_LOG_DISTANCE);
            int wy = startY + (ly - MAX_LOG_DISTANCE);
            int wz = startZ + (lz - MAX_LOG_DISTANCE);
            int nextDist = dist + 1;

            for (int dir = 0; dir < 6; dir++) {
                int nlx = lx + DX[dir];
                int nly = ly + DY[dir];
                int nlz = lz + DZ[dir];
                if (nlx < 0 || nlx >= GRID_SPAN || nly < 0 || nly >= GRID_SPAN || nlz < 0 || nlz >= GRID_SPAN) {
                    continue;
                }

                int nIdx = (nlx * GRID_SPAN + nly) * GRID_SPAN + nlz;
                if (VISITED_STAMP[nIdx] == stamp) {
                    continue;
                }

                int nwx = wx + DX[dir];
                int nwy = wy + DY[dir];
                int nwz = wz + DZ[dir];
                if (!world.isInsideWorld(nwx, nwy, nwz)) {
                    continue;
                }

                byte neighborId = world.getBlock(nwx, nwy, nwz);
                if (isLogId(neighborId)) {
                    return true;
                }

                VISITED_STAMP[nIdx] = stamp;
                // Chỉ mở rộng tiếp qua lá khi bước kế tiếp vẫn còn khả năng chạm gỗ trong <= 6 bước
                if (isLeafId(neighborId) && nextDist < MAX_LOG_DISTANCE) {
                    BFS_QUEUE[qTail++] = (nIdx << 4) | nextDist;
                }
            }
        }
        return false;
    }

    public static void tickLeaf(World world, int x, int y, int z) {
        if (world == null || !world.isInsideWorld(x, y, z)) {
            return;
        }
        byte blockId = world.getBlock(x, y, z);
        if (!isLeafId(blockId)) {
            return;
        }
        if ((world.getBlockState(x, y, z) & PERSISTENT_LEAF_STATE) != 0) {
            return;
        }
        if (isConnectedToLog(world, x, y, z)) {
            return;
        }

        // Xóa lá qua đường cập nhật gameplay để đánh dấu dirty mesh và lan truyền hàng xóm
        world.setBlock(x, y, z, Block.AIR.getId());
        if (DROP_RANDOM.nextFloat() < STICK_DROP_CHANCE) {
            world.spawnDroppedItem(new ItemEntity(x + 0.5f, y + 0.5f, z + 0.5f, Item.STICK));
        }
    }

    public static void notifyNeighbors(World world, int x, int y, int z) {
        if (world == null) {
            return;
        }
        for (int dir = 0; dir < 6; dir++) {
            int nx = x + DX[dir];
            int ny = y + DY[dir];
            int nz = z + DZ[dir];
            if (isDecayableLeaf(world, nx, ny, nz)) {
                world.scheduleLeafDecayCheck(nx, ny, nz);
            }
        }
    }

    void schedule(int x, int y, int z) {
        if (x < 0 || x >= World.WORLD_SIZE_X || y < 0 || y >= World.WORLD_SIZE_Y
                || z < 0 || z >= World.WORLD_SIZE_Z) {
            return;
        }
        int packed = (x << 19) | (z << 8) | y;
        if (count < pendingQueue.length && pendingSet.add(packed)) {
            pendingQueue[tail] = packed;
            tail = (tail + 1) % pendingQueue.length;
            count++;
        }
    }

    @Override
    public void tick(World world, float deltaTime) {
        update(world, deltaTime);
    }

    void update(World world, float deltaTime) {
        if (world == null || count == 0) {
            elapsed = 0.0f;
            return;
        }
        elapsed += deltaTime;
        while (elapsed >= DECAY_STEP_SECONDS && count > 0) {
            elapsed -= DECAY_STEP_SECONDS;
            int processed = 0;
            while (count > 0 && processed < MAX_CHECKS_PER_STEP) {
                int packed = pendingQueue[head];
                head = (head + 1) % pendingQueue.length;
                count--;
                pendingSet.remove(packed);

                int x = packed >>> 19;
                int y = packed & 0xFF;
                int z = (packed >>> 8) & 0x7FF;
                tickLeaf(world, x, y, z);
                processed++;
            }
        }
        if (count == 0) {
            elapsed = 0.0f;
        }
    }
}
