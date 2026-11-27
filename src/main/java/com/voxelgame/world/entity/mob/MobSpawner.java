package com.voxelgame.world.entity.mob;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.world.entity.mob.animal.Donkey;
import com.voxelgame.world.entity.mob.animal.Horse;
import com.voxelgame.world.entity.mob.animal.PolarBear;
import com.voxelgame.world.entity.mob.MobCategory;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.entity.mob.MobType;
import com.voxelgame.world.entity.mob.monster.CamelHusk;
import com.voxelgame.world.entity.mob.monster.Husk;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.biome.BiomeType;
import com.voxelgame.world.level.biome.SnowSubZone;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.Chunk;
import com.voxelgame.world.level.gen.DesertPyramid;
import com.voxelgame.world.level.World;
import com.voxelgame.world.level.WorldTime;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import java.util.Random;

public final class MobSpawner {

    private static final int MIN_SPAWN_DISTANCE = 24;
    private static final int MAX_DISTANCE = 128;
    private static final int MIN_SPAWN_DISTANCE_SQUARED = MIN_SPAWN_DISTANCE * MIN_SPAWN_DISTANCE;
    public static final int MAX_DISTANCE_SQUARED = MAX_DISTANCE * MAX_DISTANCE;
    private static final int MIN_DESPAWN_DISTANCE_SQUARED = 32 * 32;

    public static final float MONSTER_INTERVAL = 0.05f;
    public static final float CREATURE_INTERVAL = 20.0f;
    private static final float POPULATION_INTERVAL = 0.25f;
    private static final double TIMER_EPSILON = 1e-5d;
    private static final int MONSTER_ATTEMPTS_PER_TICK = 1;
    private static final int CREATURE_ATTEMPTS = 4;
    private static final int POPULATION_COLUMNS = 6;
    private static final int POPULATION_ATTEMPTS = 4;
    private static final int PACK_ATTEMPTS = 16;
    private static final int CHUNK_SPAN = (MAX_DISTANCE / Chunk.SIZE + 1) * 2 + 1;

    private static final float EPSILON = 0.001f;

    private static final int UNDERGROUND_SPAN = 19;
    private static final int CANOPY_DEPTH = 14;

    private static final float JOCKEY_HEIGHT = 4.38f;
    private static final int TICKS_PER_SECOND = 20;
    private static final int DESPAWN_DELAY_TICKS = 600;
    private static final int DESPAWN_CHANCE_DIVISOR = 800;

    private final long[] populated = new long[(World.WORLD_CHUNKS_X * World.WORLD_CHUNKS_Z + 63) >>> 6];
    private final Random spawnRandom;
    private final Random despawnRandom;

    private final Vector3 playerPosition = new Vector3();

    private final Vector3 jockeySeat = new Vector3();
    private int populationCursor;
    private double monsterElapsed;
    private double populationElapsed;
    private double creatureElapsed;
    private boolean pyramidCamelSpawned;

    public MobSpawner(long seed) {
        spawnRandom = new Random(seed);
        despawnRandom = new Random(seed ^ 0x643B7935L);
    }

    public void update(World world, WorldTime time, float dt) {
        Player player = world.getPlayer();
        if (player == null || !player.isAlive() || !(dt > 0) || !Float.isFinite(dt)) {
            return;
        }
        boolean creatures = MobType.anyImplemented(MobCategory.CREATURE);
        boolean monsters = MobType.anyImplemented(MobCategory.MONSTER);
        if (!creatures && !monsters) {
            return;
        }

        int monsterSteps = 0;
        if (monsters) {
            monsterElapsed += dt;
            if (monsterElapsed + TIMER_EPSILON >= MONSTER_INTERVAL) {
                monsterSteps = Math.min(5, (int) Math.floor((monsterElapsed + TIMER_EPSILON) / MONSTER_INTERVAL));
                monsterElapsed = Math.max(0d, monsterElapsed - monsterSteps * (double) MONSTER_INTERVAL);
            }
        }
        boolean runPopulation = false;
        boolean runCreature = false;
        if (creatures) {
            populationElapsed += dt;
            if (populationElapsed + TIMER_EPSILON >= POPULATION_INTERVAL) {
                populationElapsed %= POPULATION_INTERVAL;
                runPopulation = true;
            }
            creatureElapsed += dt;
            if (creatureElapsed + TIMER_EPSILON >= CREATURE_INTERVAL) {
                creatureElapsed %= CREATURE_INTERVAL;
                runCreature = true;
            }
        }
        if (monsterSteps == 0 && !runPopulation && !runCreature) {
            return;
        }

        int creatureCount = 0;
        int monsterCount = 0;
        for (int i = 0; i < world.entityCount(); i++) {
            if (world.entityAt(i) instanceof MobEntity mob && mob.isAlive()
                    && distanceSquared(mob, player) <= MAX_DISTANCE_SQUARED) {
                if (mob.type().category() == MobCategory.MONSTER) {
                    monsterCount++;
                } else {
                    creatureCount++;
                }
            }
        }

        if (monsterSteps > 0) {
            int monsterRoom = MobCategory.MONSTER.cap() - monsterCount;
            for (int step = 0; step < monsterSteps && monsterRoom > 0; step++) {
                for (int i = 0; i < MONSTER_ATTEMPTS_PER_TICK && monsterRoom > 0; i++) {
                    monsterRoom -= sampleAroundPlayer(world, time, MobCategory.MONSTER, monsterRoom);
                }
            }
        }

        if (runPopulation) {
            if (!pyramidCamelSpawned && MobType.CAMEL.implemented()) {
                if (trySpawnPyramidCamel(world)) {
                    creatureCount++;
                }
            }
            creatureCount += populateNearbyChunks(world, time);
        }
        if (runCreature) {
            int creatureRoom = MobCategory.CREATURE.cap() - creatureCount;
            for (int i = 0; i < CREATURE_ATTEMPTS && creatureRoom > 0; i++) {
                creatureRoom -= sampleAroundPlayer(world, time, MobCategory.CREATURE, creatureRoom);
            }
        }
    }

    private boolean trySpawnPyramidCamel(World world) {
        DesertPyramid pyramid = world.desertPyramid();
        if (pyramid == null) {
            return false;
        }
        Vector3 player = world.getPlayer().copyPosition(playerPosition);
        float dx = pyramid.centerX() + 0.5f - player.x;
        float dy = pyramid.baseY() + 1f - player.y;
        float dz = pyramid.centerZ() + 0.5f - player.z;
        if (dx * dx + dy * dy + dz * dz > MAX_DISTANCE_SQUARED) {
            return false;
        }
        // Ưu tiên phía cửa nam kim tự tháp trước, sau đó quét các vành xung quanh
        for (int z = pyramid.centerZ() + 12; z <= pyramid.centerZ() + 20; z++) {
            for (int x = pyramid.centerX() - 6; x <= pyramid.centerX() + 6; x++) {
                if (spawnPyramidCamelAt(world, x, z, pyramid.baseY())) {
                    return true;
                }
            }
        }
        for (int radius = 12; radius <= 20; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                    if (Math.max(Math.abs(offsetX), Math.abs(offsetZ)) != radius) {
                        continue;
                    }
                    if (spawnPyramidCamelAt(world, pyramid.centerX() + offsetX, pyramid.centerZ() + offsetZ,
                            pyramid.baseY())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean spawnPyramidCamelAt(World world, int x, int z, int refY) {
        if (!world.isInsideWorld(x, 0, z) || world.getBiome(x, z) != BiomeType.DESERT) {
            return false;
        }
        int topY = Math.min(World.WORLD_SIZE_Y - 4, refY + 12);
        int bottomY = Math.max(1, refY - 12);
        for (int y = topY; y >= bottomY; y--) {
            Block ground = Block.fromId(world.getBlock(x, y, z));
            if (ground != Block.SAND && ground != Block.SANDSTONE) {
                continue;
            }
            Block.Bounds bounds = ground.getCollisionBounds(world.getBlockState(x, y, z));
            if (bounds == null) {
                continue;
            }
            float feet = y + bounds.maxY();
            if (hasClearance(world, x + 0.5f, feet, z + 0.5f, MobType.CAMEL.width(), MobType.CAMEL.height())) {
                MobEntity camel = MobType.CAMEL.create(x + 0.5f, feet, z + 0.5f);
                if (camel == null) {
                    return false;
                }
                camel.setBaby(false);
                camel.setPersistent(true);
                world.addEntity(camel);
                pyramidCamelSpawned = true;
                return true;
            }
        }
        return false;
    }

    private int populateNearbyChunks(World world, WorldTime time) {
        Vector3 player = world.getPlayer().copyPosition(playerPosition);
        int centerChunkX = Math.floorDiv(MathUtils.floor(player.x), Chunk.SIZE);
        int centerChunkZ = Math.floorDiv(MathUtils.floor(player.z), Chunk.SIZE);
        int created = 0;
        for (int i = 0; i < POPULATION_COLUMNS; i++) {
            int chunkX = centerChunkX + populationCursor / CHUNK_SPAN - CHUNK_SPAN / 2;
            int chunkZ = centerChunkZ + populationCursor % CHUNK_SPAN - CHUNK_SPAN / 2;
            populationCursor = (populationCursor + 1) % (CHUNK_SPAN * CHUNK_SPAN);
            if (chunkX < 0 || chunkX >= World.WORLD_CHUNKS_X || chunkZ < 0 || chunkZ >= World.WORLD_CHUNKS_Z) {
                continue;
            }
            int x0 = chunkX * Chunk.SIZE;
            int z0 = chunkZ * Chunk.SIZE;
            int centerX = Math.min(World.WORLD_SIZE_X - 1, x0 + Chunk.SIZE / 2);
            int centerZ = z0 + Chunk.SIZE / 2;
            float dx = centerX + 0.5f - player.x;
            float dz = centerZ + 0.5f - player.z;
            float horizontal = dx * dx + dz * dz;
            if (horizontal > MAX_DISTANCE_SQUARED) {
                continue;
            }
            int bit = chunkX * World.WORLD_CHUNKS_Z + chunkZ;
            int index = bit >>> 6;
            long mask = 1L << (bit & 63);
            if ((populated[index] & mask) != 0L) {
                continue;
            }
            float surface = world.getPrecipitationSurface(centerX, centerZ);
            float dy = surface - player.y;
            float distance = horizontal + dy * dy;
            if (surface <= 0 || distance < MIN_SPAWN_DISTANCE_SQUARED || distance > MAX_DISTANCE_SQUARED) {
                continue;
            }
            BiomeType biome = world.getBiome(centerX, centerZ);
            if (!MobSpawnTable.anyImplementedCreatures(biome) || biome.hasRain() && !isDaylight(time)) {
                continue;
            }
            populated[index] |= mask;
            if (spawnRandom.nextInt(10) != 0) {
                continue;
            }
            for (int attempt = 0; attempt < POPULATION_ATTEMPTS; attempt++) {
                int x = x0 + spawnRandom.nextInt(Chunk.SIZE);
                int z = z0 + spawnRandom.nextInt(Chunk.SIZE);
                int count = spawnPack(world, time, MobCategory.CREATURE, x, z, Integer.MAX_VALUE);
                if (count > 0) {
                    created += count;
                    break;
                }
            }
        }
        return created;
    }

    private int sampleAroundPlayer(World world, WorldTime time, MobCategory category, int room) {
        Vector3 player = world.getPlayer().copyPosition(playerPosition);
        int dx = spawnRandom.nextInt(2 * MAX_DISTANCE + 1) - MAX_DISTANCE;
        int dz = spawnRandom.nextInt(2 * MAX_DISTANCE + 1) - MAX_DISTANCE;
        return spawnPack(world, time, category, MathUtils.floor(player.x) + dx, MathUtils.floor(player.z) + dz, room);
    }

    public int spawnPack(World world, WorldTime time, MobCategory category, int x, int z, int room) {
        if (!world.isInsideWorld(x, 0, z)) {
            return 0;
        }
        Vector3 player = world.getPlayer().copyPosition(playerPosition);
        float dx = x + 0.5f - player.x;
        float dz = z + 0.5f - player.z;
        if (dx * dx + dz * dz > MAX_DISTANCE_SQUARED) {
            return 0;
        }
        BiomeType biome = world.getBiome(x, z);
        if (category == MobCategory.CREATURE && biome.hasRain() && !isDaylight(time)) {
            return 0;
        }
        float surface = world.getPrecipitationSurface(x, z);
        boolean nearSurface = category == MobCategory.CREATURE || isNightDark(time) && spawnRandom.nextInt(4) != 0;
        int topY = MathUtils.floor(nearSurface ? surface - EPSILON
                : Math.min(surface - 1, MathUtils.floor(player.y) + spawnRandom.nextInt(11)));
        if (topY < 0) {
            return 0;
        }
        if (category == MobCategory.CREATURE) {
            topY = terrainBelowCanopy(world, x, topY, z);
        }
        SnowSubZone zone = category == MobCategory.CREATURE && biome == BiomeType.SNOWY_PLAINS
                ? SnowSubZone.classify(world, x, topY + 1, z) : null;
        MobSpawnTable table = MobSpawnTable.forBiome(biome, category, zone);
        MobSpawnTable.Entry entry = table.select(spawnRandom.nextInt(table.totalWeight()));
        MobType type = entry.type();
        if (!type.implemented()) {
            return 0;
        }

        float feet = findSpawnFeet(world, time, type, x, z, topY, nearSurface ? CANOPY_DEPTH : UNDERGROUND_SPAN);
        if (feet < 0 || !matchesSnowZone(world, zone, x, feet, z)) {
            return 0;
        }
        int desired = entry.minPackSize() + spawnRandom.nextInt(entry.maxPackSize() - entry.minPackSize() + 1);
        MobAppearance coat = type == MobType.HORSE ? Horse.randomCoat(spawnRandom) : null;
        int first = spawnMember(world, time, type, x + 0.5f, feet, z + 0.5f, room, false, coat);
        int created = first;
        int members = first == 0 ? 0 : 1;
        for (int attempt = 0; attempt < PACK_ATTEMPTS && members < desired && created < room; attempt++) {
            int packX = x + spawnRandom.nextInt(11) - 5;
            int packZ = z + spawnRandom.nextInt(11) - 5;
            if (!world.isInsideWorld(packX, 0, packZ) || world.getBiome(packX, packZ) != biome) {
                continue;
            }
            int packTop = MathUtils.floor(feet + 2 - EPSILON);
            float packFeet = findSpawnFeet(world, time, type, packX, packZ, packTop, 5);
            if (packFeet < 0 || !matchesSnowZone(world, zone, packX, packFeet, packZ)) {
                continue;
            }
            boolean bearCub = type == MobType.POLAR_BEAR && members == 1;
            int added = spawnMember(world, time, type, packX + 0.5f, packFeet, packZ + 0.5f,
                    room - created, bearCub, coat);
            if (added > 0) {
                created += added;
                members++;
            }
        }
        return created;
    }

    private static int terrainBelowCanopy(World world, int x, int topY, int z) {
        for (int y = topY; y >= Math.max(0, topY - CANOPY_DEPTH); y--) {
            Block block = Block.fromId(world.getBlock(x, y, z));
            if (block != Block.OAK_LEAVES && block != Block.SPRUCE_LEAVES
                    && block != Block.OAK_LOG && block != Block.SPRUCE_LOG
                    && (block.isLiquid() || world.getCollisionBounds(x, y, z) != null)) {
                return y;
            }
        }
        return topY;
    }

    private static boolean matchesSnowZone(World world, SnowSubZone zone, int x, float feet, int z) {
        return zone == null || zone == SnowSubZone.classify(world, x, MathUtils.ceil(feet), z);
    }

    private float findSpawnFeet(World world, WorldTime time, MobType type, int x, int z, int topY, int depth) {
        int bottom = Math.max(0, topY - depth + 1);
        for (int y = Math.min(topY, World.WORLD_SIZE_Y - 1); y >= bottom; y--) {
            Block ground = Block.fromId(world.getBlock(x, y, z));
            Block.Bounds bounds = ground.getCollisionBounds(world.getBlockState(x, y, z));
            if (bounds != null) {
                float feet = y + bounds.maxY();
                int feetCell = MathUtils.floor(feet + EPSILON);
                Block.Bounds above = feetCell == y ? null : world.getCollisionBounds(x, feetCell, z);
                if ((above == null || above.minY() > EPSILON) && canSpawn(world, type, x + 0.5f, feet, z + 0.5f, time)) {
                    return feet;
                }
            }
        }
        return -1;
    }

    private int spawnMember(World world, WorldTime time, MobType type, float x, float y, float z, int room,
                            boolean bearCub, MobAppearance coat) {
        if (type == MobType.HUSK && room >= 3 && MobType.CAMEL_HUSK.implemented()
                && MobType.PARCHED.implemented() && isDesertSurfaceAtNight(world, time, x, y, z)
                && spawnRandom.nextInt(10) == 0
                && hasClearance(world, x, y, z, MobType.CAMEL_HUSK.width(), JOCKEY_HEIGHT)
                && spawnJockey(world, x, y, z)) {
            return 3;
        }
        if (type == MobType.SPIDER && room >= 2 && spawnRandom.nextInt(100) == 0
                && spawnSpiderJockey(world, x, y, z)) {
            return 2;
        }
        // Chỉ con thứ hai trong bầy gấu là con non, với hộp va chạm bằng nửa con trưởng thành
        MobEntity mob = bearCub ? new PolarBear(x, y, z, true) : type.create(x, y, z);
        if (mob == null) {
            return 0;
        }
        if (mob instanceof Horse horse) {
            horse.mobVisualState().setAppearance(coat);
        }
        // Áp dụng tỉ lệ cá thể non chuẩn Minecraft cho các loài thú sinh từ spawner
        switch (type) {
            case HORSE, DONKEY -> mob.setBaby(spawnRandom.nextInt(5) == 0);
            case RABBIT, SNOW_RABBIT -> mob.setBaby(spawnRandom.nextInt(10) == 0);
            case COW, SHEEP, PIG, CHICKEN, WOLF, GOAT -> mob.setBaby(spawnRandom.nextInt(20) == 0);
            default -> {
            }
        }
        world.addEntity(mob);
        return 1;
    }

    public boolean spawnSpiderJockey(World world, float x, float y, float z) {
        int bx = MathUtils.floor(x);
        int bz = MathUtils.floor(z);
        MobType riderType = MobType.SKELETON;
        if (!world.hasWeatherRoof(bx, y + 1f, bz)) {
            riderType = switch (world.getBiome(bx, bz)) {
                case PLAINS, FOREST, FLOWER_FOREST -> MobType.SKELETON;
                case DESERT -> MobType.PARCHED;
                case SNOWY_PLAINS -> MobType.STRAY;
            };
        }
        float riderY = y + MobType.SPIDER.height();
        if (!riderType.implemented() || !hasClearance(world, x, y, z, MobType.SPIDER.width(),
                riderY - y + riderType.height())) {
            return false;
        }
        MobEntity mount = MobType.SPIDER.create(x, y, z);
        MobEntity rider = riderType.create(x, riderY, z);
        if (mount == null || rider == null || !rider.tryMount(mount, 0)) {
            return false;
        }
        world.addEntity(mount);
        world.addEntity(rider);
        return true;
    }

    private boolean spawnJockey(World world, float x, float y, float z) {
        MobEntity mount = MobType.CAMEL_HUSK.create(x, y, z);
        if (mount == null || mount.getSeatCount() < 2) {
            return false;
        }
        mount.copySeatPosition(0, jockeySeat);
        // Husk cầm giáo cưỡi Camel Husk luôn là cá thể trưởng thành
        MobEntity front = mount instanceof CamelHusk ? new Husk(jockeySeat.x, jockeySeat.y, jockeySeat.z, true, false)
                : MobType.HUSK.create(jockeySeat.x, jockeySeat.y, jockeySeat.z);
        mount.copySeatPosition(1, jockeySeat);
        MobEntity back = MobType.PARCHED.create(jockeySeat.x, jockeySeat.y, jockeySeat.z);
        if (front == null || back == null || !front.tryMount(mount, 0) || !back.tryMount(mount, 1)) {
            return false;
        }
        world.addEntity(mount);
        world.addEntity(front);
        world.addEntity(back);
        return true;
    }

    private static boolean isDesertSurfaceAtNight(World world, WorldTime time, float x, float y, float z) {
        int bx = MathUtils.floor(x);
        int bz = MathUtils.floor(z);
        return isNightDark(time) && world.getBiome(bx, bz) == BiomeType.DESERT
                && Math.abs(world.getPrecipitationSurface(bx, bz) - y) < EPSILON;
    }

    public boolean canSpawn(World world, MobType type, float x, float y, float z, WorldTime time) {
        Player player = world.getPlayer();
        if (player == null) {
            return false;
        }
        float distance = player.copyPosition(playerPosition).dst2(x, y, z);
        if (distance < MIN_SPAWN_DISTANCE_SQUARED || distance > MAX_DISTANCE_SQUARED) {
            return false;
        }
        int blockX = MathUtils.floor(x);
        int blockY = MathUtils.floor(y - EPSILON);
        int blockZ = MathUtils.floor(z);
        if (!world.isInsideWorld(blockX, blockY, blockZ)) {
            return false;
        }
        Block ground = Block.fromId(world.getBlock(blockX, blockY, blockZ));
        Block.Bounds support = ground.getCollisionBounds(world.getBlockState(blockX, blockY, blockZ));
        if (support == null || Math.abs(blockY + support.maxY() - y) >= EPSILON) {
            return false;
        }
        Block base = ground == Block.SNOW_LAYER ? Block.fromId(world.getBlock(blockX, blockY - 1, blockZ)) : ground;
        if (base == Block.BEDROCK || base == Block.CACTUS || base == Block.OAK_LEAVES || base == Block.SPRUCE_LEAVES
                || base == Block.ICE && type != MobType.POLAR_BEAR) {
            return false;
        }
        if (type.category() == MobCategory.MONSTER) {
            if (!isNightDark(time) && !world.hasWeatherRoof(blockX, y + 0.5f, blockZ)) {
                return false;
            }
            if (requiresOpenSky(type) && world.hasWeatherRoof(blockX, y + 1, blockZ)) {
                return false;
            }
        } else if (!allowsCreatureGround(type, ground, world, blockX, blockY, blockZ, time)) {
            return false;
        }
        return hasClearance(world, x, y, z, type.width(), type.height());
    }

    private static boolean requiresOpenSky(MobType type) {
        return type == MobType.HUSK || type == MobType.PARCHED || type == MobType.STRAY || type == MobType.CAMEL_HUSK;
    }

    private static boolean allowsCreatureGround(MobType type, Block ground, World world, int x, int y, int z,
                                                WorldTime time) {
        BiomeType biome = world.getBiome(x, z);
        if (type == MobType.CAMEL) {
            return biome == BiomeType.DESERT && ground == Block.SAND;
        }
        if (biome.hasRain()) {
            return ground == Block.GRASS && isDaylight(time);
        }
        if (biome == BiomeType.DESERT) {
            return ground == Block.SAND || ground == Block.GRASS;
        }
        boolean snow = ground == Block.SNOW_BLOCK || ground == Block.SNOW_LAYER
                || world.getBlock(x, y + 1, z) == Block.SNOW_LAYER.getId();
        if (type == MobType.POLAR_BEAR) {
            return snow || ground == Block.ICE;
        }
        if (type == MobType.GOAT) {
            return snow || ground == Block.STONE || ground == Block.GRAVEL || ground == Block.GRASS;
        }
        return snow || ground == Block.GRASS;
    }

    private boolean hasClearance(World world, float x, float y, float z, float width, float height) {
        float half = width * 0.5f;
        float minX = x - half;
        float maxX = x + half;
        float minZ = z - half;
        float maxZ = z + half;
        float top = y + height;
        if (minX < 0 || maxX > World.WORLD_SIZE_X || minZ < 0 || maxZ > World.WORLD_SIZE_Z || top > World.WORLD_SIZE_Y) {
            return false;
        }
        int y1 = MathUtils.floor(top - EPSILON);
        int z0 = MathUtils.floor(minZ + EPSILON);
        int z1 = MathUtils.floor(maxZ - EPSILON);
        int x1 = MathUtils.floor(maxX - EPSILON);
        for (int bx = MathUtils.floor(minX + EPSILON); bx <= x1; bx++) {
            for (int by = MathUtils.floor(y + EPSILON); by <= y1; by++) {
                for (int bz = z0; bz <= z1; bz++) {
                    Block block = Block.fromId(world.getBlock(bx, by, bz));
                    Block.Bounds bounds = block.getCollisionBounds(world.getBlockState(bx, by, bz));
                    if (block.isLiquid() || block == Block.CACTUS || bounds != null
                            && bx + bounds.maxX() > minX + EPSILON && bx + bounds.minX() < maxX - EPSILON
                            && bz + bounds.maxZ() > minZ + EPSILON && bz + bounds.minZ() < maxZ - EPSILON
                            && by + bounds.maxY() > y + EPSILON && by + bounds.minY() < top - EPSILON) {
                        return false;
                    }
                }
            }
        }
        return !world.hasLivingOverlap(x, y, z, half, height, null);
    }

    public static boolean isNightDark(WorldTime time) {
        int tick = time.tickOfDay();
        return (tick >= 13_000 && tick <= 23_000) || time.sunY() < -0.15f;
    }

    private static boolean isDaylight(WorldTime time) {
        return time.tickOfDay() < 12_000;
    }

    public float distanceSquared(MobEntity mob, Player player) {
        // Các ghế cùng vùng hoạt động với thú cưỡi, kể cả ở sát ranh 128 block
        MobEntity origin = mob.getMount() instanceof MobEntity mount ? mount : mob;
        return player.copyPosition(playerPosition).dst2(origin.x(), origin.y(), origin.z());
    }

    public static boolean isNaturalJockeyMount(MobEntity mob) {
        return mob.type() == MobType.CAMEL_HUSK || mob.type() == MobType.SPIDER;
    }

    public boolean shouldDespawn(MobEntity mob, float distance, float dt) {
        if (!mob.isAlive() || mob.type().category() != MobCategory.MONSTER || mob.isPersistent()) {
            return false;
        }
        // Lạc đà xác sống quyết định khi nào thu hồi cả bộ kỵ sĩ
        if (mob.getMount() instanceof MobEntity mount && isNaturalJockeyMount(mount)) {
            return false;
        }
        if (distance > MAX_DISTANCE_SQUARED) {
            return true;
        }
        if (distance < MIN_DESPAWN_DISTANCE_SQUARED) {
            mob.setNoActionTime(0);
            return false;
        }
        if (!(dt > 0) || !Float.isFinite(dt)) {
            return false;
        }
        float previous = mob.noActionTime();
        float current = previous + dt;
        mob.setNoActionTime(current);
        int from = Math.max(DESPAWN_DELAY_TICKS, (int) (previous * TICKS_PER_SECOND));
        int to = (int) (current * TICKS_PER_SECOND);
        for (int tick = from; tick < to; tick++) {
            if (despawnRandom.nextInt(DESPAWN_CHANCE_DIVISOR) == 0) {
                return true;
            }
        }
        return false;
    }
}
