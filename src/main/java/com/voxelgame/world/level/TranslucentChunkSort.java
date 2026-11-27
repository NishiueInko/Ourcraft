package com.voxelgame.world.level;

public final class TranslucentChunkSort {

    private TranslucentChunkSort() {
    }

    public static void sort(Chunk[] chunks, float[] distances, int[] keys, int count) {
        // Gốc heap là phần tử cần được vẽ muộn nhất trong vùng còn lại
        for (int root = count / 2 - 1; root >= 0; root--) {
            siftDown(chunks, distances, keys, root, count);
        }
        for (int end = count - 1; end > 0; end--) {
            swap(chunks, distances, keys, 0, end);
            siftDown(chunks, distances, keys, 0, end);
        }
    }

    private static void siftDown(Chunk[] chunks, float[] distances, int[] keys, int root, int end) {
        int child = root * 2 + 1;
        while (child < end) {
            int right = child + 1;
            if (right < end && drawsLater(distances, keys, right, child)) {
                child = right;
            }
            if (!drawsLater(distances, keys, child, root)) {
                break;
            }
            swap(chunks, distances, keys, root, child);
            root = child;
            child = root * 2 + 1;
        }
    }

    private static boolean drawsLater(float[] distances, int[] keys, int first, int second) {
        return distances[first] < distances[second]
                || (distances[first] == distances[second] && keys[first] > keys[second]);
    }

    private static void swap(Chunk[] chunks, float[] distances, int[] keys, int first, int second) {
        Chunk chunk = chunks[first];
        chunks[first] = chunks[second];
        chunks[second] = chunk;

        float distance = distances[first];
        distances[first] = distances[second];
        distances[second] = distance;

        int key = keys[first];
        keys[first] = keys[second];
        keys[second] = key;
    }
}
