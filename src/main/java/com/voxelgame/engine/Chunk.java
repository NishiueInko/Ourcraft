package com.voxelgame.engine;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.Frustum;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;
import com.voxelgame.entity.Block;

public class Chunk implements Disposable {

    public static final int SIZE = 16;
    // Bán kích thước hộp bao của chunk theo từng trục
    private static final float HALF_SIZE = SIZE / 2.0f;
    private static final int FLOATS_PER_VERTEX = 6; // [x, y, z, u, v, shade]
    // Tọa độ UV dùng chung cho tất cả chunk, tính một lần theo từng ô Atlas
    private static final float[][] TILE_UVS = createTileUvs();

    // Định nghĩa cấu trúc thuộc tính đỉnh của libGDX
    private static final VertexAttributes VERTEX_ATTRIBUTES = new VertexAttributes(
            new VertexAttribute(Usage.Position, 3, "aPos"),
            new VertexAttribute(Usage.TextureCoordinates, 2, "aTexCoord"),
            new VertexAttribute(Usage.Generic, 1, "aShade")
    );

    // Tọa độ góc nhỏ nhất của chunk trong thế giới
    private final int baseWorldX;
    private final int baseWorldY;
    private final int baseWorldZ;

    // Mảng liên tục lưu một byte mỗi block. Số ô có block dùng để nhận diện chunk rỗng
    private final byte[] blocks = new byte[SIZE * SIZE * SIZE];
    private int blockCount;

    private Mesh mesh;
    private int vertexCount = 0;
    private boolean dirty = true;
    // Khung hình gần nhất mà hộp bao chunk giao khung nhìn
    long lastVisibleFrame;

    // Hệ số độ sáng theo hướng mặt (Directional Face Shading)
    private static final float SHADE_TOP = 1.00f;
    private static final float SHADE_BOTTOM = 0.55f;
    private static final float SHADE_NORTH_SOUTH = 0.85f;
    private static final float SHADE_EAST_WEST = 0.72f;

    public Chunk(int chunkX, int chunkY, int chunkZ) {
        baseWorldX = chunkX * SIZE;
        baseWorldY = chunkY * SIZE;
        baseWorldZ = chunkZ * SIZE;
    }

    private static int blockIndex(int x, int y, int z) {
        return (x * SIZE + y) * SIZE + z;
    }

    private static float[][] createTileUvs() {
        float[][] tileUvs = new float[Texture.ATLAS_COLS * Texture.ATLAS_ROWS][];
        for (int tile = 0; tile < tileUvs.length; tile++) {
            tileUvs[tile] = Block.getTileUV(tile);
        }
        return tileUvs;
    }

    byte getBlockLocal(int x, int y, int z) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE) {
            return 0;
        }
        return blocks[blockIndex(x, y, z)];
    }

    boolean setBlockLocal(int x, int y, int z, byte blockId) {
        int index = blockIndex(x, y, z);
        byte previous = blocks[index];
        if (previous == blockId) {
            return false;
        }
        if (previous == 0) {
            blockCount++;
        } else if (blockId == 0) {
            blockCount--;
        }
        blocks[index] = blockId;
        dirty = true;
        return true;
    }

    boolean isEmpty() {
        return blockCount == 0;
    }

    boolean intersectsFrustum(Frustum frustum) {
        return frustum.boundsInFrustum(baseWorldX + HALF_SIZE, baseWorldY + HALF_SIZE, baseWorldZ + HALF_SIZE,
                HALF_SIZE, HALF_SIZE, HALF_SIZE);
    }

    float distanceSquaredTo(Vector3 point) {
        float dx = Math.max(0, Math.max(baseWorldX - point.x, point.x - (baseWorldX + SIZE)));
        float dy = Math.max(0, Math.max(baseWorldY - point.y, point.y - (baseWorldY + SIZE)));
        float dz = Math.max(0, Math.max(baseWorldZ - point.z, point.z - (baseWorldZ + SIZE)));
        return dx * dx + dy * dy + dz * dz;
    }

    boolean hasMesh() {
        return mesh != null;
    }

    void releaseCachedMesh() {
        dispose();
        markDirty();
    }

    boolean isDirty() {
        return dirty;
    }

    void markDirty() {
        this.dirty = true;
    }

    void rebuildMesh(World world, FloatArray vertices) {
        vertices.clear();

        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    byte blockId = blocks[blockIndex(x, y, z)];
                    if (blockId == 0) {
                        continue;
                    }

                    Block block = Block.fromId(blockId);
                    if (block == Block.AIR) {
                        continue;
                    }

                    int wx = baseWorldX + x;
                    int wy = baseWorldY + y;
                    int wz = baseWorldZ + z;

                    // Gọi đa hình chiều cao bề mặt khối (1.0f cho khối rắn, 0.88f cho mặt thoáng Nước/Lava)
                    float topHeight = block.getTopHeight(world, wx, wy, wz);

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx, wy + 1, wz)))) {
                        addTopFace(vertices, wx, wy, wz, topHeight, TILE_UVS[block.getTileIndex(Block.Face.TOP)]);
                    }

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx, wy - 1, wz)))) {
                        addBottomFace(vertices, wx, wy, wz, TILE_UVS[block.getTileIndex(Block.Face.BOTTOM)]);
                    }

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx, wy, wz + 1)))) {
                        addFrontFace(vertices, wx, wy, wz, topHeight, TILE_UVS[block.getTileIndex(Block.Face.SOUTH)]);
                    }

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx, wy, wz - 1)))) {
                        addBackFace(vertices, wx, wy, wz, topHeight, TILE_UVS[block.getTileIndex(Block.Face.NORTH)]);
                    }

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx + 1, wy, wz)))) {
                        addRightFace(vertices, wx, wy, wz, topHeight, TILE_UVS[block.getTileIndex(Block.Face.EAST)]);
                    }

                    if (shouldRenderFace(block, Block.fromId(world.getBlock(wx - 1, wy, wz)))) {
                        addLeftFace(vertices, wx, wy, wz, topHeight, TILE_UVS[block.getTileIndex(Block.Face.WEST)]);
                    }
                }
            }
        }

        this.vertexCount = vertices.size / FLOATS_PER_VERTEX;

        if (vertexCount > 0) {
            if (mesh == null || mesh.getMaxVertices() < vertexCount) {
                dispose();
                mesh = new Mesh(true, vertexCount, 0, VERTEX_ATTRIBUTES);
            }
            mesh.setVertices(vertices.items, 0, vertices.size);
        } else {
            dispose();
        }

        this.dirty = false;
    }

    private boolean shouldRenderFace(Block current, Block neighbor) {
        if (current.isLiquid()) {
            return neighbor == Block.AIR;
        }
        return !neighbor.isSolid();
    }

    void render(ShaderProgram shader) {
        if (mesh != null && vertexCount > 0) {
            mesh.render(shader.getGdxShader(), GL20.GL_TRIANGLES, 0, vertexCount);
        }
    }

    @Override
    public void dispose() {
        if (mesh != null) {
            mesh.dispose();
            mesh = null;
        }
    }

    private void putVertex(FloatArray vertices, float x, float y, float z, float u, float v, float shade) {
        vertices.add(x, y, z);
        vertices.add(u, v, shade);
    }

    private void addTopFace(FloatArray v, float x, float y, float z, float h, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x,     y + h, z + 1, u0, v1, SHADE_TOP);
        putVertex(v, x + 1, y + h, z + 1, u1, v1, SHADE_TOP);
        putVertex(v, x + 1, y + h, z,     u1, v0, SHADE_TOP);

        putVertex(v, x,     y + h, z + 1, u0, v1, SHADE_TOP);
        putVertex(v, x + 1, y + h, z,     u1, v0, SHADE_TOP);
        putVertex(v, x,     y + h, z,     u0, v0, SHADE_TOP);
    }

    private void addBottomFace(FloatArray v, float x, float y, float z, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x,     y, z,     u0, v1, SHADE_BOTTOM);
        putVertex(v, x + 1, y, z,     u1, v1, SHADE_BOTTOM);
        putVertex(v, x + 1, y, z + 1, u1, v0, SHADE_BOTTOM);

        putVertex(v, x,     y, z,     u0, v1, SHADE_BOTTOM);
        putVertex(v, x + 1, y, z + 1, u1, v0, SHADE_BOTTOM);
        putVertex(v, x,     y, z + 1, u0, v0, SHADE_BOTTOM);
    }

    private void addFrontFace(FloatArray v, float x, float y, float z, float h, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x,     y,     z + 1, u0, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x + 1, y,     z + 1, u1, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x + 1, y + h, z + 1, u1, v0, SHADE_NORTH_SOUTH);

        putVertex(v, x,     y,     z + 1, u0, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x + 1, y + h, z + 1, u1, v0, SHADE_NORTH_SOUTH);
        putVertex(v, x,     y + h, z + 1, u0, v0, SHADE_NORTH_SOUTH);
    }

    private void addBackFace(FloatArray v, float x, float y, float z, float h, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x + 1, y,     z, u0, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x,     y,     z, u1, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x,     y + h, z, u1, v0, SHADE_NORTH_SOUTH);

        putVertex(v, x + 1, y,     z, u0, v1, SHADE_NORTH_SOUTH);
        putVertex(v, x,     y + h, z, u1, v0, SHADE_NORTH_SOUTH);
        putVertex(v, x + 1, y + h, z, u0, v0, SHADE_NORTH_SOUTH);
    }

    private void addRightFace(FloatArray v, float x, float y, float z, float h, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x + 1, y,     z + 1, u0, v1, SHADE_EAST_WEST);
        putVertex(v, x + 1, y,     z,     u1, v1, SHADE_EAST_WEST);
        putVertex(v, x + 1, y + h, z,     u1, v0, SHADE_EAST_WEST);

        putVertex(v, x + 1, y,     z + 1, u0, v1, SHADE_EAST_WEST);
        putVertex(v, x + 1, y + h, z,     u1, v0, SHADE_EAST_WEST);
        putVertex(v, x + 1, y + h, z + 1, u0, v0, SHADE_EAST_WEST);
    }

    private void addLeftFace(FloatArray v, float x, float y, float z, float h, float[] uv) {
        float u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3];
        putVertex(v, x, y,     z,     u0, v1, SHADE_EAST_WEST);
        putVertex(v, x, y,     z + 1, u1, v1, SHADE_EAST_WEST);
        putVertex(v, x, y + h, z + 1, u1, v0, SHADE_EAST_WEST);

        putVertex(v, x, y,     z,     u0, v1, SHADE_EAST_WEST);
        putVertex(v, x, y + h, z + 1, u1, v0, SHADE_EAST_WEST);
        putVertex(v, x, y + h, z,     u0, v0, SHADE_EAST_WEST);
    }
}
