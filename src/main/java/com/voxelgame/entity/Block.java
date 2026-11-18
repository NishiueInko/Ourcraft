package com.voxelgame.entity;

import com.voxelgame.engine.ShaderProgram;
import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

public abstract class Block extends Entity {

    private static final Block[] BY_ID = new Block[16];

    public static final Block AIR = new AirBlock();
    public static final Block DIRT = new DirtBlock();
    public static final Block GRASS = new GrassBlock();
    public static final Block STONE = new StoneBlock();
    public static final Block BEDROCK = new BedrockBlock();
    public static final Block OAK_LOG = new OakLogBlock();
    public static final Block OAK_LEAVES = new OakLeavesBlock();
    public static final Block WATER = new WaterBlock();
    public static final Block LAVA = new LavaBlock();

    public enum Face {
        TOP, // Mặt trên (+Y)
        BOTTOM, // Mặt dưới (-Y)
        NORTH, // Mặt Bắc (-Z)
        SOUTH, // Mặt Nam (+Z)
        EAST, // Mặt Đông (+X)
        WEST // Mặt Tây (-X)
    }

    // Các thuộc tính bất biến được đóng gói chặt chẽ (private final)
    private final byte id;
    private final String displayName;
    private final float hardness; // Thời gian đập vỡ bằng tay không (giây). Âm (-1) là không thể phá hủy
    private final boolean solid; // Có chặn va chạm vật lý AABB và tia Raycast không?
    private final boolean liquid; // Có phải khối chất lỏng (Water / Lava) không?
    private final boolean opaque; // Có che khuất hoàn toàn các mặt khối liền kề không?
    private final float[] iconColor; // Màu RGB đại diện

    protected Block(
            byte id,
            String displayName,
            float hardness,
            boolean solid,
            boolean liquid,
            boolean opaque,
            float[] iconColor
    ) {
        super(0.5f, 1.0f);
        this.id = id;
        this.displayName = displayName;
        this.hardness = hardness;
        this.solid = solid;
        this.liquid = liquid;
        this.opaque = opaque;
        this.iconColor = (iconColor != null) ? iconColor.clone() : new float[]{0.0f, 0.0f, 0.0f};

        BY_ID[id & 0xFF] = this;
    }

    public static Block fromId(byte id) {
        int index = id & 0xFF;
        if (index >= 0 && index < BY_ID.length && BY_ID[index] != null) {
            return BY_ID[index];
        }
        return AIR;
    }

    @Override
    public void update(World world, float deltaTime) {
        // Không thực hiện cập nhật đơn lẻ trên từng ô địa hình tĩnh
    }

    @Override
    public void render(ShaderProgram shader) {
        // Không vẽ rời rạc từng khối địa hình tĩnh
    }

    public abstract int getTileIndex(Face face);

    public void onBreak(World world, int x, int y, int z) {
        if (isBreakable() && world != null) {
            world.spawnDroppedItem(new ItemEntity(x + 0.5f, y + 0.5f, z + 0.5f, this));
        }
    }

    public float getTopHeight(World world, int wx, int wy, int wz) {
        return 1.0f;
    }

    public float[] getFaceUV(Face face) {
        return getTileUV(getTileIndex(face));
    }

    public static float[] getTileUV(int tileIndex) {
        int col = tileIndex % Texture.ATLAS_COLS;
        int row = tileIndex / Texture.ATLAS_COLS;

        float tileWidth = 1.0f / Texture.ATLAS_COLS;
        float tileHeight = 1.0f / Texture.ATLAS_ROWS;

        float eps = 0.0008f;

        float u0 = col * tileWidth + eps;
        float v0 = row * tileHeight + eps;
        float u1 = (col + 1) * tileWidth - eps;
        float v1 = (row + 1) * tileHeight - eps;

        return new float[]{u0, v0, u1, v1};
    }

    public byte getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getHardness() {
        return hardness;
    }

    public boolean isBreakable() {
        return solid && hardness > 0.0f;
    }

    public boolean isSolid() {
        return solid;
    }

    public boolean isLiquid() {
        return liquid;
    }

    public boolean isOpaque() {
        return opaque;
    }

    public float[] getIconColor() {
        return iconColor.clone();
    }
}
