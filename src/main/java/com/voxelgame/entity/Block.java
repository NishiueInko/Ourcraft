package com.voxelgame.entity;

import com.voxelgame.engine.ShaderProgram;
import com.voxelgame.engine.Texture;
import com.voxelgame.engine.World;

public abstract class Block extends Entity {

    private static final Block[] BY_ID = new Block[256];

    public static final Block AIR = new AirBlock();
    public static final Block DIRT = new DirtBlock();
    public static final Block GRASS = new GrassBlock();
    public static final Block STONE = new StoneBlock();
    public static final Block BEDROCK = new BedrockBlock();
    public static final Block OAK_LOG = new OakLogBlock();
    public static final Block OAK_LEAVES = new OakLeavesBlock();
    public static final Block WATER = new WaterBlock();
    public static final Block LAVA = new LavaBlock();

    // Các ID mới nối tiếp bảng cũ để giữ cách diễn giải dữ liệu voxel
    public static final Block SAND = new SandBlock();
    public static final Block GRAVEL = new GravelBlock();
    public static final Block SANDSTONE = new SandstoneBlock();
    public static final Block CACTUS = new CactusBlock();
    public static final Block DEAD_BUSH = new DeadBushBlock();
    public static final Block SHORT_GRASS = new ShortGrassBlock();
    public static final Block TALL_GRASS = new TallGrassBlock();
    public static final Block DANDELION = new FlowerBlock(16, "Dandelion", Texture.TILE_DANDELION);
    public static final Block POPPY = new FlowerBlock(17, "Poppy", Texture.TILE_POPPY);
    public static final Block CORNFLOWER = new FlowerBlock(18, "Cornflower", Texture.TILE_CORNFLOWER);
    public static final Block OXEYE_DAISY = new FlowerBlock(19, "Oxeye Daisy", Texture.TILE_OXEYE_DAISY);
    public static final Block SUGAR_CANE = new SugarCaneBlock();
    public static final Block SNOW_LAYER = new SnowLayerBlock();
    public static final Block SNOW_BLOCK = new SnowBlock();
    public static final Block ICE = new IceBlock();
    public static final Block SPRUCE_LOG = new SpruceLogBlock();
    public static final Block SPRUCE_LEAVES = new SpruceLeavesBlock();

    public static final Block CHEST = new DecorativeChestBlock();

    public static final Block WHITE_WOOL = new WoolBlock(27, "White Wool",
            Texture.TILE_WHITE_WOOL, new float[]{0.93f, 0.93f, 0.93f});
    public static final Block LIGHT_GRAY_WOOL = new WoolBlock(28, "Light Gray Wool",
            Texture.TILE_LIGHT_GRAY_WOOL, new float[]{0.62f, 0.62f, 0.59f});
    public static final Block GRAY_WOOL = new WoolBlock(29, "Gray Wool",
            Texture.TILE_GRAY_WOOL, new float[]{0.29f, 0.31f, 0.32f});
    public static final Block BLACK_WOOL = new WoolBlock(30, "Black Wool",
            Texture.TILE_BLACK_WOOL, new float[]{0.11f, 0.12f, 0.14f});
    public static final Block BROWN_WOOL = new WoolBlock(31, "Brown Wool",
            Texture.TILE_BROWN_WOOL, new float[]{0.48f, 0.29f, 0.18f});
    public static final Block PINK_WOOL = new WoolBlock(32, "Pink Wool",
            Texture.TILE_PINK_WOOL, new float[]{0.93f, 0.56f, 0.67f});

    public enum RenderLayer { OPAQUE, CUTOUT, TRANSLUCENT }

    public enum GeometryType { FULL_CUBE, LIQUID, CACTUS, SNOW_LAYER, CROSS_PLANT }

    public record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {

        public boolean intersects(int x, int y, int z, float left, float bottom, float back,
                                  float right, float top, float front) {
            return left < x + maxX && right > x + minX
                    && bottom < y + maxY && top > y + minY
                    && back < z + maxZ && front > z + minZ;
        }
    }

    public static final Bounds FULL_BOUNDS = new Bounds(0, 0, 0, 1, 1, 1);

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
        Block block = BY_ID[Byte.toUnsignedInt(id)];
        return block == null ? AIR : block;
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

    public int getTileIndex(Face face, int state, Block above) {
        return getTileIndex(face);
    }

    public boolean isSelectable() {
        return this != AIR && !liquid;
    }

    public boolean isReplaceable(int state) {
        return this == AIR || liquid;
    }

    public boolean isGravityBlock() {
        return false;
    }

    public float getFriction() {
        return 0.6f;
    }

    public GeometryType getGeometryType() {
        return liquid ? GeometryType.LIQUID : GeometryType.FULL_CUBE;
    }

    public RenderLayer getRenderLayer() {
        return this == WATER ? RenderLayer.TRANSLUCENT : RenderLayer.OPAQUE;
    }

    public Bounds getCollisionBounds(int state) {
        return solid ? FULL_BOUNDS : null;
    }

    public Bounds getSelectionBounds(int state) {
        return isSelectable() ? FULL_BOUNDS : null;
    }

    public int normalizeState(int state) {
        return 0;
    }

    public boolean canPlaceAt(World world, int x, int y, int z) {
        return true;
    }

    public void onNeighborChange(World world, int x, int y, int z) {
        if (!canPlaceAt(world, x, y, z)) {
            world.breakBlockAndSpawnDrop(x, y, z);
        }
    }

    public Block getBreakReplacement(World world, int x, int y, int z) {
        return AIR;
    }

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
        boolean cactusCap = tileIndex == Texture.TILE_CACTUS_TOP || tileIndex == Texture.TILE_CACTUS_BOTTOM;
        float insetU = cactusCap || tileIndex == Texture.TILE_CACTUS_SIDE ? 1.0f / Texture.ATLAS_WIDTH : 0f;
        float insetV = cactusCap ? 1.0f / Texture.ATLAS_HEIGHT : 0f;

        float eps = 0.0008f;

        float u0 = col * tileWidth + insetU + eps;
        float v0 = row * tileHeight + insetV + eps;
        float u1 = (col + 1) * tileWidth - insetU - eps;
        float v1 = (row + 1) * tileHeight - insetV - eps;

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
        return isSelectable() && hardness > 0.0f;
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
