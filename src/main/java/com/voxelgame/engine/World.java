package com.voxelgame.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Frustum;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.FloatArray;
import com.voxelgame.entity.Block;
import com.voxelgame.entity.Entity;
import com.voxelgame.entity.FallingBlockEntity;
import com.voxelgame.entity.Hotbar;
import com.voxelgame.entity.ItemEntity;
import com.voxelgame.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class World implements Disposable {

    // Ba biome rộng 1.000 block theo trục X; chunk cuối chỉ chứa tám cột hợp lệ
    static final int BIOME_WIDTH = 1_000;
    public static final int WORLD_SIZE_X = 3 * BIOME_WIDTH;
    public static final int WORLD_CHUNKS_X = (WORLD_SIZE_X + Chunk.SIZE - 1) / Chunk.SIZE;
    public static final int WORLD_CHUNKS_Y = 16;
    public static final int WORLD_CHUNKS_Z = 112;

    public static final int WORLD_SIZE_Y = WORLD_CHUNKS_Y * Chunk.SIZE;
    public static final int WORLD_SIZE_Z = WORLD_CHUNKS_Z * Chunk.SIZE;

    // Tâm hình học của bản đồ theo phương ngang, dùng chung cho spawn và hồi vị trí
    public static final int CENTER_X = WORLD_SIZE_X / 2;
    public static final int CENTER_Z = WORLD_SIZE_Z / 2;
    // Dựng sẵn khu vực 5 × 5 cột chunk quanh spawn
    private static final int SPAWN_MESH_RADIUS = 2;
    // Giới hạn công việc dựng mesh mỗi khung hình và thời gian giữ mesh ngoài khung nhìn
    private static final int MESH_BUILDS_PER_FRAME = 16;
    private static final int MESH_RETENTION_FRAMES = 120;

    // Giới hạn nghiêm ngặt
    public static final int MAX_TERRAIN_LAYERS = 20;
    public static final int MAX_TERRAIN_Y = MAX_TERRAIN_LAYERS - 1; // y = 19

    public static final long WORLD_SEED = 20261114L;

    // Một ô null biểu thị chunk chỉ chứa không khí, chưa cần mảng block hay mesh
    private final Chunk[][][] chunks = new Chunk[WORLD_CHUNKS_X][WORLD_CHUNKS_Y][WORLD_CHUNKS_Z];
    private final TerrainGenerator terrain = new TerrainGenerator(WORLD_SEED);

    private Player player;
    private final List<Entity> entities = new ArrayList<>();

    private AudioManager audio;
    private final Vector3 audioListener = new Vector3();
    // Các luật có thể ghi thêm ô trong lúc hàng đợi đang được xử lý
    private final BlockUpdateQueue blockUpdates = new BlockUpdateQueue();
    private boolean drainingBlockUpdates;

    private final Matrix4 identityMatrix = new Matrix4();
    // Khung nhìn và bộ đệm dựng mesh được tái sử dụng trên luồng kết xuất
    private final Matrix4 inverseViewProjection = new Matrix4();
    private final Frustum frustum = new Frustum();
    private final FloatArray meshVertices = new FloatArray(4096);
    private final FloatArray translucentVertices = new FloatArray(4096);
    private final Vector3 nearCenter = new Vector3();

    private static final int CHUNK_CAPACITY = WORLD_CHUNKS_X * WORLD_CHUNKS_Y * WORLD_CHUNKS_Z;
    private final Chunk[] visibleChunks = new Chunk[CHUNK_CAPACITY];
    private final Chunk[] translucentChunks = new Chunk[CHUNK_CAPACITY];
    private final float[] translucentDistances = new float[CHUNK_CAPACITY];
    private final int[] translucentKeys = new int[CHUNK_CAPACITY];
    private int visibleChunkCount;
    // Hàng đợi nhỏ tái sử dụng để ưu tiên các chunk gần camera
    private final Chunk[] pendingMeshes = new Chunk[MESH_BUILDS_PER_FRAME];
    private final float[] pendingDistances = new float[MESH_BUILDS_PER_FRAME];
    private int pendingMeshCount;
    // Theo dõi riêng các chunk có mesh để thu hồi tài nguyên mà không quét cả lưới lần nữa
    private final Array<Chunk> residentMeshes = new Array<>(false, WORLD_CHUNKS_X * WORLD_CHUNKS_Z);
    private long renderFrame;
    private final int spawnY;

    public World() {
        this(true);
    }

    static World empty() {
        return new World(false);
    }

    private World(boolean generate) {
        if (!generate) {
            spawnY = 1;
            return;
        }
        terrain.generate(this);
        // Tâm nằm trên giao điểm bốn cột block. Lấy cột cao nhất dưới chân người chơi
        int groundY = 0;
        for (int x = CENTER_X - 1; x <= CENTER_X; x++) {
            for (int z = CENTER_Z - 1; z <= CENTER_Z; z++) {
                groundY = Math.max(groundY, findHighestBlockY(x, z));
            }
        }
        spawnY = groundY + 1;

        int spawnChunkX = CENTER_X / Chunk.SIZE;
        int spawnChunkZ = CENTER_Z / Chunk.SIZE;
        for (int cx = spawnChunkX - SPAWN_MESH_RADIUS; cx <= spawnChunkX + SPAWN_MESH_RADIUS; cx++) {
            for (int cz = spawnChunkZ - SPAWN_MESH_RADIUS; cz <= spawnChunkZ + SPAWN_MESH_RADIUS; cz++) {
                for (int cy = 0; cy < WORLD_CHUNKS_Y; cy++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    if (chunk != null) {
                        rebuildChunkMesh(chunk);
                    }
                }
            }
        }
    }

    public Vector3 getSpawnPosition() {
        return new Vector3(CENTER_X, spawnY, CENTER_Z);
    }

    public BiomeType getBiome(int x, int z) {
        return terrain.getBiome(x, z);
    }

    public void registerPlayer(Player player) {
        this.player = player;
        if (player != null && !entities.contains(player)) {
            entities.add(player);
        }
    }

    public Player getPlayer() {
        return player;
    }

    public void spawnDroppedItem(ItemEntity item) {
        if (item != null) {
            entities.add(item);
        }
    }

    public void updateEntities(float deltaTime) {
        int frameEntityCount = entities.size();
        for (int i = 0; i < frameEntityCount; i++) {
            Entity entity = entities.get(i);
            entity.update(this, deltaTime);

            if ((entity instanceof ItemEntity item && item.isCollected())
                    || (entity instanceof FallingBlockEntity falling && falling.isFinished())) {
                entities.remove(i);
                frameEntityCount--;
                i--;
            }
        }
    }

    public void setAudio(AudioManager audio) {
        this.audio = audio;
    }

    public AudioManager getAudio() {
        return audio;
    }

    public float getAudioGain(float x, float y, float z) {
        if (player == null) {
            return 0f;
        }
        float distance = player.copyCenterPosition(audioListener).dst(x, y, z);
        return Math.max(0f, 1f - distance / 16f);
    }

    public void updateDroppedItems(Player player, Hotbar hotbar, float deltaTime) {
        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (entity instanceof ItemEntity item) {
                item.update(this, player, hotbar, deltaTime);
                if (item.isCollected()) {
                    entities.remove(i);
                    i--;
                }
            }
        }
    }

    private int findHighestBlockY(int wx, int wz) {
        int cx = wx / Chunk.SIZE;
        int cz = wz / Chunk.SIZE;
        int lx = wx % Chunk.SIZE;
        int lz = wz % Chunk.SIZE;
        for (int cy = WORLD_CHUNKS_Y - 1; cy >= 0; cy--) {
            Chunk chunk = chunks[cx][cy][cz];
            if (chunk == null) {
                continue;
            }
            for (int y = Chunk.SIZE - 1; y >= 0; y--) {
                if (chunk.getBlockLocal(lx, y, lz) != Block.AIR.getId()) {
                    return cy * Chunk.SIZE + y;
                }
            }
        }
        return 0;
    }

    private boolean setBlockInternal(int worldX, int worldY, int worldZ, byte blockId) {
        return setBlockInternal(worldX, worldY, worldZ, blockId, 0);
    }

    boolean setBlockInternal(int worldX, int worldY, int worldZ, byte blockId, int state) {
        if (!isInsideWorld(worldX, worldY, worldZ)) {
            return false;
        }
        int cx = worldX / Chunk.SIZE;
        int cy = worldY / Chunk.SIZE;
        int cz = worldZ / Chunk.SIZE;

        int lx = worldX % Chunk.SIZE;
        int ly = worldY % Chunk.SIZE;
        int lz = worldZ % Chunk.SIZE;

        Chunk chunk = chunks[cx][cy][cz];
        if (chunk == null) {
            if (blockId == Block.AIR.getId()) {
                return false;
            }
            chunk = new Chunk(cx, cy, cz);
            chunks[cx][cy][cz] = chunk;
        }
        if (!chunk.setBlockLocal(lx, ly, lz, blockId, state)) {
            return false;
        }
        if (chunk.isEmpty()) {
            if (chunk.hasMesh()) {
                residentMeshes.removeValue(chunk, true);
            }
            chunk.dispose();
            chunks[cx][cy][cz] = null;
        }
        return true;
    }

    public boolean isInsideWorld(int worldX, int worldY, int worldZ) {
        return worldX >= 0 && worldX < WORLD_SIZE_X &&
               worldY >= 0 && worldY < WORLD_SIZE_Y &&
               worldZ >= 0 && worldZ < WORLD_SIZE_Z;
    }

    public byte getBlock(int worldX, int worldY, int worldZ) {
        if (!isInsideWorld(worldX, worldY, worldZ)) {
            return 0;
        }
        int cx = worldX / Chunk.SIZE;
        int cy = worldY / Chunk.SIZE;
        int cz = worldZ / Chunk.SIZE;

        int lx = worldX % Chunk.SIZE;
        int ly = worldY % Chunk.SIZE;
        int lz = worldZ % Chunk.SIZE;

        Chunk chunk = chunks[cx][cy][cz];
        return chunk == null ? Block.AIR.getId() : chunk.getBlockLocal(lx, ly, lz);
    }

    public boolean isSolidBlock(int worldX, int worldY, int worldZ) {
        return getCollisionBounds(worldX, worldY, worldZ) != null;
    }

    public float getPrecipitationSurface(int x, int z) {
        int y = findWeatherSurface(x, z, true);
        if (y < 0) {
            return 0f;
        }
        Block block = Block.fromId(getBlock(x, y, z));
        if (block.isLiquid()) {
            return y + block.getTopHeight(this, x, y, z);
        }
        return y + block.getSelectionBounds(getBlockState(x, y, z)).maxY();
    }

    boolean hasWeatherRoof(int x, float eyeY, int z) {
        int y = findWeatherSurface(x, z, false);
        return y >= 0 && y + Block.fromId(getBlock(x, y, z))
                .getSelectionBounds(getBlockState(x, y, z)).maxY() > eyeY;
    }

    private int findWeatherSurface(int x, int z, boolean includeLiquids) {
        if (!isInsideWorld(x, 0, z)) {
            return -1;
        }
        Chunk[][] column = chunks[x / Chunk.SIZE];
        int localX = x % Chunk.SIZE;
        int localZ = z % Chunk.SIZE;
        int chunkZ = z / Chunk.SIZE;
        for (int chunkY = WORLD_CHUNKS_Y - 1; chunkY >= 0; chunkY--) {
            Chunk chunk = column[chunkY][chunkZ];
            if (chunk == null) {
                continue;
            }
            for (int localY = Chunk.SIZE - 1; localY >= 0; localY--) {
                Block block = Block.fromId(chunk.getBlockLocal(localX, localY, localZ));
                if (block.isSolid() || (includeLiquids && block.isLiquid())) {
                    return chunkY * Chunk.SIZE + localY;
                }
            }
        }
        return -1;
    }

    void accumulateSnow(int x, int z, Player player, boolean thicken) {
        if (!isInsideWorld(x, 0, z) || getBiome(x, z) != BiomeType.SNOWY_PLAINS) {
            return;
        }
        int y = findWeatherSurface(x, z, true);
        if (y < 0) {
            return;
        }
        Block top = Block.fromId(getBlock(x, y, z));
        if (top == Block.WATER) {
            if (getBlock(x, y + 1, z) == Block.AIR.getId() && !hasLavaNear(x, y, z)
                    && !intersectsPlayer(player, Block.ICE, 0, x, y, z)) {
                setBlock(x, y, z, Block.ICE.getId());
            }
        } else if (top == Block.SNOW_LAYER) {
            if (thicken && !hasLavaNear(x, y, z)) {
                tryStackSnow(x, y, z, player);
            }
        } else if (top != Block.SNOW_BLOCK && !hasLavaNear(x, y + 1, z)) {
            tryPlaceBlock(x, y + 1, z, Block.SNOW_LAYER, player);
        }
    }

    public int getBlockState(int x, int y, int z) {
        if (!isInsideWorld(x, y, z)) {
            return 0;
        }
        Chunk chunk = chunks[x / Chunk.SIZE][y / Chunk.SIZE][z / Chunk.SIZE];
        return chunk == null ? 0 : chunk.getStateLocal(x % Chunk.SIZE, y % Chunk.SIZE, z % Chunk.SIZE);
    }

    public Block.Bounds getCollisionBounds(int x, int y, int z) {
        return Block.fromId(getBlock(x, y, z)).getCollisionBounds(getBlockState(x, y, z));
    }

    public void setBlock(int worldX, int worldY, int worldZ, byte blockId) {
        setBlock(worldX, worldY, worldZ, blockId, 0);
    }

    public void setBlock(int x, int y, int z, byte blockId, int state) {
        writeGameplayBlock(x, y, z, blockId, state);
        drainBlockUpdates();
    }

    private void writeGameplayBlock(int x, int y, int z, byte blockId, int state) {
        byte oldId = getBlock(x, y, z);
        int oldState = getBlockState(x, y, z);
        if (!setBlockInternal(x, y, z, blockId, Block.fromId(blockId).normalizeState(state))) {
            return;
        }
        scheduleChangedBlock(x, y, z, oldId, blockId);
        if (oldId == Block.TALL_GRASS.getId() && (blockId != oldId || oldState != state)) {
            int otherY = oldState == 0 ? y + 1 : y - 1;
            if (getBlock(x, otherY, z) == oldId && getBlockState(x, otherY, z) == 1 - oldState
                    && setBlockInternal(x, otherY, z, Block.AIR.getId())) {
                scheduleChangedBlock(x, otherY, z, oldId, Block.AIR.getId());
            }
        }
    }

    private void scheduleChangedBlock(int worldX, int worldY, int worldZ, byte oldId, byte newId) {
        int cx = worldX / Chunk.SIZE;
        int cy = worldY / Chunk.SIZE;
        int cz = worldZ / Chunk.SIZE;

        int lx = worldX % Chunk.SIZE;
        int ly = worldY % Chunk.SIZE;
        int lz = worldZ % Chunk.SIZE;

        if (lx == 0 && cx > 0) {
            markChunkDirty(cx - 1, cy, cz);
        } else if (lx == Chunk.SIZE - 1 && cx < WORLD_CHUNKS_X - 1) {
            markChunkDirty(cx + 1, cy, cz);
        }

        if (ly == 0 && cy > 0) {
            markChunkDirty(cx, cy - 1, cz);
        } else if (ly == Chunk.SIZE - 1 && cy < WORLD_CHUNKS_Y - 1) {
            markChunkDirty(cx, cy + 1, cz);
        }

        if (lz == 0 && cz > 0) {
            markChunkDirty(cx, cy, cz - 1);
        } else if (lz == Chunk.SIZE - 1 && cz < WORLD_CHUNKS_Z - 1) {
            markChunkDirty(cx, cy, cz + 1);
        }

        // Mặt bên chất lỏng một ô dưới có thể đổi độ cao qua cả biên ngang lẫn biên đứng
        if (ly == 0 && cy > 0 && Block.fromId(getBlock(worldX, worldY - 1, worldZ)).isLiquid()) {
            if (lx == 0 && cx > 0) {
                markChunkDirty(cx - 1, cy - 1, cz);
            } else if (lx == Chunk.SIZE - 1 && cx < WORLD_CHUNKS_X - 1) {
                markChunkDirty(cx + 1, cy - 1, cz);
            }
            if (lz == 0 && cz > 0) {
                markChunkDirty(cx, cy - 1, cz - 1);
            } else if (lz == Chunk.SIZE - 1 && cz < WORLD_CHUNKS_Z - 1) {
                markChunkDirty(cx, cy - 1, cz + 1);
            }
        }

        blockUpdates.add(worldX, worldY, worldZ);
        blockUpdates.add(worldX - 1, worldY, worldZ);
        blockUpdates.add(worldX + 1, worldY, worldZ);
        blockUpdates.add(worldX, worldY - 1, worldZ);
        blockUpdates.add(worldX, worldY + 1, worldZ);
        blockUpdates.add(worldX, worldY, worldZ - 1);
        blockUpdates.add(worldX, worldY, worldZ + 1);
        if (oldId == Block.WATER.getId() || newId == Block.WATER.getId()) {
            // Nước cạnh ô nền nằm thấp hơn gốc mía một ô
            blockUpdates.add(worldX - 1, worldY + 1, worldZ);
            blockUpdates.add(worldX + 1, worldY + 1, worldZ);
            blockUpdates.add(worldX, worldY + 1, worldZ - 1);
            blockUpdates.add(worldX, worldY + 1, worldZ + 1);
        }
        if (newId == Block.LAVA.getId()) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    int reach = 2 - Math.abs(dx) - Math.abs(dy);
                    for (int dz = -reach; dz <= reach; dz++) {
                        blockUpdates.add(worldX + dx, worldY + dy, worldZ + dz);
                    }
                }
            }
        }
    }

    private void drainBlockUpdates() {
        if (drainingBlockUpdates) {
            return;
        }
        drainingBlockUpdates = true;
        try {
            while (blockUpdates.hasNext()) {
                int packed = blockUpdates.next();
                int x = packed >>> 19;
                int y = packed & 0xff;
                int z = (packed >>> 8) & 0x7ff;
                Block block = Block.fromId(getBlock(x, y, z));
                if ((block == Block.ICE || block == Block.SNOW_LAYER) && hasLavaNear(x, y, z)) {
                    Block melted = block == Block.ICE ? Block.WATER : Block.AIR;
                    writeGameplayBlock(x, y, z, melted.getId(), 0);
                } else if (block.isGravityBlock() && getCollisionBounds(x, y - 1, z) == null) {
                    writeGameplayBlock(x, y, z, Block.AIR.getId(), 0);
                    entities.add(new FallingBlockEntity(x, y, z, block));
                } else if (block != Block.AIR) {
                    block.onNeighborChange(this, x, y, z);
                }
            }
        } finally {
            blockUpdates.clear();
            drainingBlockUpdates = false;
        }
    }

    boolean hasLavaNear(int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int reach = 2 - Math.abs(dx) - Math.abs(dy);
                for (int dz = -reach; dz <= reach; dz++) {
                    if (getBlock(x + dx, y + dy, z + dz) == Block.LAVA.getId()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean tryPlaceBlock(int x, int y, int z, Block block, Player placingPlayer) {
        if (!isInsideWorld(x, y, z) || block == Block.AIR || !block.canPlaceAt(this, x, y, z)
                || !canReplace(x, y, z, block) || intersectsPlayer(placingPlayer, block, 0, x, y, z)) {
            return false;
        }
        if (block == Block.TALL_GRASS && (!isInsideWorld(x, y + 1, z)
                || getBlock(x, y + 1, z) != Block.AIR.getId())) {
            return false;
        }
        writeGameplayBlock(x, y, z, block.getId(), 0);
        if (block == Block.TALL_GRASS) {
            writeGameplayBlock(x, y + 1, z, block.getId(), 1);
        }
        drainBlockUpdates();
        return true;
    }

    private boolean canReplace(int x, int y, int z, Block placed) {
        Block existing = Block.fromId(getBlock(x, y, z));
        return existing == Block.AIR || existing != placed
                && existing.isReplaceable(getBlockState(x, y, z))
                && (existing.isLiquid() || placed.getCollisionBounds(0) != null);
    }

    public boolean tryStackSnow(int x, int y, int z, Player placingPlayer) {
        if (getBlock(x, y, z) != Block.SNOW_LAYER.getId()) {
            return false;
        }
        int state = getBlockState(x, y, z);
        if (state == 7 || intersectsPlayer(placingPlayer, Block.SNOW_LAYER, state + 1, x, y, z)) {
            return false;
        }
        setBlock(x, y, z, Block.SNOW_LAYER.getId(), state + 1);
        return true;
    }

    private boolean intersectsPlayer(Player placingPlayer, Block block, int state, int x, int y, int z) {
        Block.Bounds bounds = block.getCollisionBounds(state);
        return placingPlayer != null && bounds != null && placingPlayer.intersectsBlock(x, y, z, bounds);
    }

    private void markChunkDirty(int cx, int cy, int cz) {
        Chunk chunk = chunks[cx][cy][cz];
        if (chunk != null) {
            chunk.markDirty();
        }
    }

    public void breakBlockAndSpawnDrop(int worldX, int worldY, int worldZ) {
        Block target = Block.fromId(getBlock(worldX, worldY, worldZ));
        if (!target.isBreakable()) {
            return;
        }

        Block replacement = target.getBreakReplacement(this, worldX, worldY, worldZ);
        writeGameplayBlock(worldX, worldY, worldZ, replacement.getId(), 0);
        if (audio != null) {
            audio.playBreak(target, getAudioGain(worldX + 0.5f, worldY + 0.5f, worldZ + 0.5f));
        }
        target.onBreak(this, worldX, worldY, worldZ);
        drainBlockUpdates();
    }

    public void render(ShaderProgram shader, Matrix4 projection, Matrix4 view) {
        render(shader, projection, view, null);
    }

    public void render(ShaderProgram shader, Matrix4 projection, Matrix4 view, Vector3 cameraPosition) {
        render(shader, projection, view, cameraPosition, null);
    }

    public void render(ShaderProgram shader, Matrix4 projection, Matrix4 view, Vector3 cameraPosition,
                       Runnable beforeTranslucent) {
        // libGDX dùng nghịch đảo của Projection × View để dựng sáu mặt phẳng khung nhìn
        inverseViewProjection.set(projection).mul(view).inv();
        frustum.update(inverseViewProjection);
        // Tâm mặt phẳng gần xấp xỉ vị trí mắt và ưu tiên được cả các chunk theo độ cao
        nearCenter.set(0, 0, -1).prj(inverseViewProjection);
        renderFrame++;
        pendingMeshCount = 0;
        visibleChunkCount = 0;

        collectVisibleChunks();
        for (int i = 0; i < pendingMeshCount; i++) {
            Chunk chunk = pendingMeshes[i];
            pendingMeshes[i] = null;
            rebuildChunkMesh(chunk);
        }
        releaseOffscreenMeshes();

        int translucentCount = 0;
        Vector3 eye = cameraPosition == null ? nearCenter : cameraPosition;
        shader.setUniformMatrix4f("uModel", identityMatrix);
        for (int i = 0; i < visibleChunkCount; i++) {
            Chunk chunk = visibleChunks[i];
            visibleChunks[i] = null;
            chunk.render(shader);
            if (chunk.hasTranslucentMesh()) {
                translucentChunks[translucentCount] = chunk;
                translucentDistances[translucentCount] = chunk.centerDistanceSquaredTo(eye);
                translucentKeys[translucentCount] = i;
                translucentCount++;
            }
        }
        // Thực thể đục phải ghi chiều sâu trước khi vẽ nước và băng
        for (int i = 0; i < entities.size(); i++) {
            entities.get(i).render(shader);
        }
        shader.setUniformMatrix4f("uModel", identityMatrix);
        if (beforeTranslucent != null) {
            beforeTranslucent.run();
        }
        renderTranslucent(shader, translucentCount);
    }

    private void renderTranslucent(ShaderProgram shader, int count) {
        if (count == 0) {
            return;
        }
        TranslucentChunkSort.sort(translucentChunks, translucentDistances, translucentKeys, count);
        Gdx.gl.glDepthMask(false);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        try {
            for (int i = 0; i < count; i++) {
                translucentChunks[i].renderTranslucent(shader);
            }
        } finally {
            Gdx.gl.glDepthMask(true);
            Gdx.gl.glDisable(GL20.GL_BLEND);
            for (int i = 0; i < count; i++) {
                translucentChunks[i] = null;
            }
        }
    }

    private void collectVisibleChunks() {
        float minX = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (Vector3 corner : frustum.planePoints) {
            minX = Math.min(minX, corner.x);
            minZ = Math.min(minZ, corner.z);
            maxX = Math.max(maxX, corner.x);
            maxZ = Math.max(maxZ, corner.z);
        }
        // Mở rộng thêm một ô ở mép dưới để tính cả chunk tiếp xúc mặt hộp bao
        int firstX = Math.max(0, (int) Math.floor(minX / Chunk.SIZE) - 1);
        int firstZ = Math.max(0, (int) Math.floor(minZ / Chunk.SIZE) - 1);
        int lastX = Math.min(WORLD_CHUNKS_X - 1, (int) Math.floor(maxX / Chunk.SIZE));
        int lastZ = Math.min(WORLD_CHUNKS_Z - 1, (int) Math.floor(maxZ / Chunk.SIZE));
        for (int cx = firstX; cx <= lastX; cx++) {
            for (int cy = 0; cy < WORLD_CHUNKS_Y; cy++) {
                for (int cz = firstZ; cz <= lastZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    if (chunk != null && chunk.intersectsFrustum(frustum)) {
                        chunk.lastVisibleFrame = renderFrame;
                        if (chunk.isDirty()) {
                            queueMeshBuild(chunk);
                        }
                        visibleChunks[visibleChunkCount++] = chunk;
                    }
                }
            }
        }
    }

    private void queueMeshBuild(Chunk chunk) {
        float distance = chunk.distanceSquaredTo(nearCenter);
        int index = pendingMeshCount;
        if (index == pendingMeshes.length) {
            index--;
            if (distance >= pendingDistances[index]) {
                return;
            }
        } else {
            pendingMeshCount++;
        }
        while (index > 0 && distance < pendingDistances[index - 1]) {
            pendingMeshes[index] = pendingMeshes[index - 1];
            pendingDistances[index] = pendingDistances[index - 1];
            index--;
        }
        pendingMeshes[index] = chunk;
        pendingDistances[index] = distance;
    }

    private void rebuildChunkMesh(Chunk chunk) {
        boolean hadMesh = chunk.hasMesh();
        chunk.rebuildMesh(this, meshVertices, translucentVertices);
        if (!hadMesh && chunk.hasMesh()) {
            residentMeshes.add(chunk);
        } else if (hadMesh && !chunk.hasMesh()) {
            residentMeshes.removeValue(chunk, true);
        }
    }

    private void releaseOffscreenMeshes() {
        for (int i = residentMeshes.size - 1; i >= 0; i--) {
            Chunk chunk = residentMeshes.get(i);
            if (renderFrame - chunk.lastVisibleFrame >= MESH_RETENTION_FRAMES) {
                chunk.releaseCachedMesh();
                residentMeshes.removeIndex(i);
            }
        }
    }

    @Override
    public void dispose() {
        for (int i = 0; i < residentMeshes.size; i++) {
            residentMeshes.get(i).dispose();
        }
        residentMeshes.clear();
        ItemEntity.cleanupSharedMeshes();
    }
}
