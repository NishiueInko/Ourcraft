package com.voxelgame;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.voxelgame.engine.AudioManager;
import com.voxelgame.engine.BiomeType;
import com.voxelgame.engine.Camera;
import com.voxelgame.engine.ItemTextureAtlas;
import com.voxelgame.engine.MobRenderer;
import com.voxelgame.engine.MobTextureManager;
import com.voxelgame.engine.Raycast;
import com.voxelgame.engine.ShaderProgram;
import com.voxelgame.engine.SkyRenderer;
import com.voxelgame.engine.Texture;
import com.voxelgame.engine.UIRenderer;
import com.voxelgame.engine.WeatherManager;
import com.voxelgame.engine.WeatherRenderer;
import com.voxelgame.engine.World;
import com.voxelgame.engine.WorldTime;
import com.voxelgame.entity.Block;
import com.voxelgame.entity.Hotbar;
import com.voxelgame.entity.Item;
import com.voxelgame.entity.ItemEntity;
import com.voxelgame.entity.Player;

public class VoxelGameApp extends ApplicationAdapter implements InputProcessor {

    private static final BiomeType[] BIOME_TOUR = {
            BiomeType.SNOWY_PLAINS, BiomeType.FOREST, BiomeType.PLAINS, BiomeType.FLOWER_FOREST, BiomeType.DESERT
    };
    private int nextBiomeIndex;

    private boolean leftControlDown;
    private boolean rightControlDown;

    // Các hệ thống cốt lõi của Engine

    private ShaderProgram shaderProgram;

    private Texture textureAtlas;
    private ItemTextureAtlas itemAtlas;

    private MobTextureManager mobTextures;
    private MobRenderer mobRenderer;

    private AudioManager audioManager;

    private Camera camera;

    private World world;

    private Player player;

    private UIRenderer uiRenderer;

    private final WorldTime worldTime = new WorldTime();
    private final WeatherManager weather = new WeatherManager(World.WORLD_SEED);
    private SkyRenderer skyRenderer;
    private WeatherRenderer weatherRenderer;
    private final Runnable renderCloudLayer = this::renderCloudLayer;

    // Trạng thái chuột để xoay Camera 3D hoặc tương tác trên Pause Menu 2D

    private float lastMouseX;
    private float lastMouseY;

    private float currentMouseX;
    private float currentMouseY;

    private boolean skipNextMouseDelta = true;

    private static final float MOUSE_SENSITIVITY = 0.12f;

    // Trạng thái Tạm dừng (Pause Menu)

    private boolean isPaused = false;

    private boolean isDraggingVolumeSlider = false;

    // Trạng thái giữ chuột trái để đập Block theo Độ cứng (Mining Hardness)

    private boolean isLeftMouseDown = false;

    private int miningTargetX = Integer.MIN_VALUE;
    private int miningTargetY = Integer.MIN_VALUE;
    private int miningTargetZ = Integer.MIN_VALUE;

    private float miningElapsedTime = 0.0f;

    private float nextMiningSoundTime;

    // Hằng số đồ họa và gameplay

    private static final Vector3 SKY_COLOR = new Vector3(0.53f, 0.81f, 0.92f);

    private static final float RAYCAST_REACH = 5.0f;

    private static final float MELEE_REACH = 3.0f;

    private final Vector3 eyePosition = new Vector3();
    private final Vector3 aimDirection = new Vector3();
    private final Raycast.HitResult renderHit = Raycast.HitResult.miss();
    private final Raycast.HitResult placementHit = Raycast.HitResult.miss();

    private final Raycast.HitResult occluderHit = Raycast.HitResult.miss();
    private final Raycast.EntityHitResult entityHit = new Raycast.EntityHitResult();

    @Override
    public void create() {

        // Màu xóa nền bầu trời xanh nhạt
        Gdx.gl.glClearColor(SKY_COLOR.x, SKY_COLOR.y, SKY_COLOR.z, 1.0f);

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);

        // Bật loại bỏ mặt sau (Back-Face Culling) để tăng tốc kết xuất:
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);

        // Quy ước mặt trước theo thứ tự quấn đỉnh ngược chiều kim đồng hồ (Counter-Clockwise)
        Gdx.gl.glFrontFace(GL20.GL_CCW);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Shader GLSL 330 Core
        shaderProgram = new ShaderProgram();

        // Texture Atlas khối và Atlas vật phẩm độc lập
        textureAtlas = new Texture();
        itemAtlas = new ItemTextureAtlas();

        // Camera góc nhìn thứ nhất: Quản lý Euler Yaw/Pitch, ma trận View/Projection, Dynamic FOV
        camera = new Camera();

        // Sinh địa hình và chuẩn bị mesh quanh tâm bản đồ
        world = new World();
        world.setAtlases(textureAtlas, itemAtlas);
        world.setWeather(weather);
        mobTextures = new MobTextureManager();
        try {
            mobRenderer = new MobRenderer(mobTextures, textureAtlas);
        } catch (RuntimeException | Error error) {
            dispose();
            throw error;
        }
        world.setMobRenderer(mobRenderer);

        uiRenderer = new UIRenderer();
        uiRenderer.setEnvironment(worldTime, weather);
        skyRenderer = new SkyRenderer();
        weatherRenderer = new WeatherRenderer();

        // Đặt chân người chơi ngay trên mặt đất tại tâm bản đồ
        player = new Player(world.getSpawnPosition());

        // Gắn tham chiếu Camera để Player cập nhật hướng nhìn và tầm mắt
        player.attachControls(camera);

        // Đăng ký Player vào danh sách Entity đa hình của World
        world.registerPlayer(player);

        // Khởi tạo âm thanh cho tương tác trong World và bắt đầu vòng nhạc đã xáo
        audioManager = new AudioManager();
        world.setAudio(audioManager);
        audioManager.startBackgroundMusic();

        // Đăng ký lớp hiện tại làm bộ xử lý sự kiện bàn phím/chuột cho libGDX
        Gdx.input.setInputProcessor(this);

        // Khóa con trỏ chuột ở tâm màn hình để xoay Camera 360 độ liên tục
        Gdx.input.setCursorCatched(true);

        // Đặt cờ bỏ qua delta chuột ở khung hình đầu tiên (tránh giật Camera)
        skipNextMouseDelta = true;
    }

    @Override
    public void render() {
        float realDelta = Gdx.graphics.getDeltaTime();
        float deltaTime = Math.min(realDelta, 0.05f);
        // Nhạc và khoảng nghỉ giữa hai bài tiếp tục chạy khi mở Pause Menu
        if (audioManager != null) {
            audioManager.update();
        }

        if (!isPaused) {
            processMouseLook();
        }

        Raycast.HitResult currentHit = null;
        float miningProgressRatio = 0.0f;

        if (!isPaused) {
            // Dùng môi trường chung cho người chơi, vật phẩm và chu kỳ sinh/thu hồi mob
            world.updateEntities(deltaTime, worldTime, weather);

            // Bắn tia từ mắt Camera theo hướng nhìn để tìm block đang ngắm
            currentHit = Raycast.cast(world, camera.copyPosition(eyePosition), camera.copyFront(aimDirection),
                    RAYCAST_REACH, renderHit);

            // Cập nhật tiến trình đào block nếu đang giữ chuột trái
            miningProgressRatio = updateMiningProgress(currentHit, deltaTime);

            // Thời gian môi trường dùng giây thực; vật lý vẫn giữ delta đã giới hạn
            worldTime.update(realDelta);
            weather.update(realDelta, world, eyePosition, player);
            audioManager.setRainGain(weather.rainVolume());
        }

        camera.copyPosition(eyePosition);
        Camera.LiquidView liquid = camera.liquidView(world);
        boolean submerged = liquid != Camera.LiquidView.AIR;
        if (submerged) {
            Gdx.gl.glClearColor(liquid.red, liquid.green, liquid.blue, 1f);
        } else {
            Gdx.gl.glClearColor(SKY_COLOR.x, SKY_COLOR.y, SKY_COLOR.z, 1f);
        }
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        shaderProgram.bind();
        shaderProgram.enable3DWorldMode();

        // Lấy kích thước cửa sổ hiện tại (hỗ trợ resize)
        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        // Dùng cùng ma trận cho Shader và kiểm tra khung nhìn, kể cả khi FOV thay đổi
        Matrix4 projection = camera.getProjectionMatrix(screenWidth, screenHeight);
        Matrix4 view = camera.getViewMatrix();
        shaderProgram.setUniformMatrix4f("uProjection", projection);
        shaderProgram.setUniformMatrix4f("uView", view);
        if (submerged) {
            shaderProgram.enableLiquidFog(eyePosition, liquid);
        }

        // Vòm trời và thiên thể nằm sau mọi hình học; mây và giáng thủy xét độ sâu
        float stormStrength = weather.skyStrength();
        skyRenderer.renderSky(shaderProgram, view, worldTime, stormStrength);

        // Kết xuất các chunk giao khung nhìn và toàn bộ thực thể trong thế giới
        textureAtlas.bind();
        float terrainDistance = submerged ? liquid.fogEnd
                : skyRenderer.enableWorldFog(shaderProgram, eyePosition, stormStrength);
        world.render(shaderProgram, projection, view, eyePosition, renderCloudLayer, terrainDistance);
        if (!submerged) {
            shaderProgram.disableDistanceFog();
        }
        weatherRenderer.render(shaderProgram, world, eyePosition, weather);
        if (submerged) {
            shaderProgram.disableDistanceFog();
        }
        textureAtlas.unbind();
        shaderProgram.setUniformVec3("uWorldLight", 1f, 1f, 1f);

        if (!isPaused && currentHit != null && currentHit.isHit()) {
            int x = currentHit.getBlockX();
            int y = currentHit.getBlockY();
            int z = currentHit.getBlockZ();
            Block current = Block.fromId(world.getBlock(x, y, z));
            if (current == currentHit.getBlock()) {
                uiRenderer.renderTargetBlockOverlay3D(shaderProgram, currentHit, miningProgressRatio,
                        current.getSelectionBounds(world.getBlockState(x, y, z)));
            }
        }

        uiRenderer.renderScreenEffects(shaderProgram, camera, screenWidth, screenHeight, liquid, player.getCactusFlash());
        uiRenderer.render2DHUD(
                shaderProgram,
                textureAtlas,
                itemAtlas,
                camera,
                player,
                audioManager,
                screenWidth,
                screenHeight,
                miningProgressRatio,
                isPaused,
                currentMouseX,
                currentMouseY
        );

        shaderProgram.unbind();
    }

    private void renderCloudLayer() {
        skyRenderer.renderClouds(shaderProgram, eyePosition, weather.animationSeconds(), weather.skyStrength());
        textureAtlas.bind();
    }

    private void processMouseLook() {
        if (skipNextMouseDelta) {
            skipNextMouseDelta = false;
            return;
        }

        // Lấy khoảng cách di chuyển chuột tích lũy từ khung hình trước
        float deltaX = Gdx.input.getDeltaX();
        float deltaY = Gdx.input.getDeltaY();

        if (camera != null) {
            camera.rotate(deltaX * MOUSE_SENSITIVITY, -deltaY * MOUSE_SENSITIVITY);
        }
    }

    private void pauseGame() {
        isPaused = true;
        isLeftMouseDown = false;
        isDraggingVolumeSlider = false;
        resetMiningProgress();
        if (audioManager != null) {
            audioManager.setUnderwater(false);
            audioManager.setRainPaused(true);
        }

        // Mở khóa con trỏ chuột để người dùng click vào nút Resume, chỉnh Volume
        Gdx.input.setCursorCatched(false);
    }

    private void resumeGame() {
        isPaused = false;
        isDraggingVolumeSlider = false;
        if (audioManager != null) {
            audioManager.setRainPaused(false);
        }

        // Khóa lại con trỏ chuột để tiếp tục xoay Camera
        Gdx.input.setCursorCatched(true);

        skipNextMouseDelta = true;
    }

    private void handlePauseMenuMouseClick(float screenX, float screenY, boolean pressed) {
        if (uiRenderer == null) {
            return;
        }

        int screenWidth = Gdx.graphics.getWidth();
        int screenHeight = Gdx.graphics.getHeight();

        // Nhả chuột: dừng kéo thanh trượt Volume
        if (!pressed) {
            isDraggingVolumeSlider = false;
            return;
        }

        // Nhấn chuột: kiểm tra vị trí click

        // Kiểm tra nút "RESUME GAME"
        if (uiRenderer.isInsideResumeButton(screenX, screenY, screenWidth, screenHeight)) {
            if (audioManager != null) {
                audioManager.playEffect(AudioManager.Effect.CLICK, 0.36f);
            }
            resumeGame();
            return;
        }

        // Kiểm tra nút "[-]" giảm âm lượng 10%
        if (uiRenderer.isInsideVolumeMinus(screenX, screenY, screenWidth, screenHeight)) {
            if (audioManager != null) {
                audioManager.playEffect(AudioManager.Effect.CLICK, 0.36f);
                audioManager.changeVolume(-0.10f);
            }
            return;
        }

        // Kiểm tra nút "[+]" tăng âm lượng 10%
        if (uiRenderer.isInsideVolumePlus(screenX, screenY, screenWidth, screenHeight)) {
            if (audioManager != null) {
                audioManager.playEffect(AudioManager.Effect.CLICK, 0.36f);
                audioManager.changeVolume(0.10f);
            }
            return;
        }

        // Kiểm tra click vào thanh trượt Volume -> bắt đầu kéo
        float sliderVal = uiRenderer.getSliderVolumeAtCursor(screenX, screenY, screenWidth, screenHeight);
        if (sliderVal >= 0.0f && audioManager != null) {
            isDraggingVolumeSlider = true;
            audioManager.setVolume(sliderVal);
        }
    }

    private float updateMiningProgress(Raycast.HitResult currentHit, float deltaTime) {
        // Nếu không giữ chuột trái hoặc không có block mục tiêu -> reset
        if (!isLeftMouseDown || currentHit == null || !currentHit.isHit()) {
            resetMiningProgress();
            return 0.0f;
        }

        // Lấy loại block đang nhắm
        Block targetBlock = currentHit.getBlock();

        // Block không thể phá hủy (hardness < 0) như Air, Bedrock, Water, Lava -> reset
        if (!targetBlock.isBreakable()) {
            resetMiningProgress();
            return 0.0f;
        }

        // Lấy tọa độ ô block đang nhắm
        int hitX = currentHit.getBlockX();
        int hitY = currentHit.getBlockY();
        int hitZ = currentHit.getBlockZ();

        // Nếu chuyển sang nhắm block khác -> reset tiến trình và bắt đầu lại từ 0
        if (hitX != miningTargetX || hitY != miningTargetY || hitZ != miningTargetZ) {
            miningTargetX = hitX;
            miningTargetY = hitY;
            miningTargetZ = hitZ;
            miningElapsedTime = 0.0f;
            nextMiningSoundTime = 0.0f;
        }

        // Tích lũy thời gian đào
        miningElapsedTime += deltaTime;
        float requiredTime = targetBlock.getHardness();

        // Nếu đã đào đủ thời gian -> phá hủy block, sinh item rơi và reset tiến trình
        if (miningElapsedTime >= requiredTime) {
            world.breakBlockAndSpawnDrop(miningTargetX, miningTargetY, miningTargetZ);
            resetMiningProgress();
            return 0.0f;
        }

        // Khối phá nhanh chỉ phát tiếng vỡ, khối cứng phát tiếng gõ cách nhau 0,25 giây
        if (audioManager != null && requiredTime > 0.25f && miningElapsedTime >= nextMiningSoundTime) {
            audioManager.playMining(targetBlock);
            nextMiningSoundTime += 0.25f;
        }

        return Math.min(1.0f, miningElapsedTime / requiredTime);
    }

    private void resetMiningProgress() {
        miningTargetX = Integer.MIN_VALUE;
        miningTargetY = Integer.MIN_VALUE;
        miningTargetZ = Integer.MIN_VALUE;
        miningElapsedTime = 0.0f;
        nextMiningSoundTime = 0.0f;
    }

    private Raycast.EntityHitResult aimAtEntity(float reach) {
        camera.copyPosition(eyePosition);
        camera.copyFront(aimDirection);
        Raycast.castOccluder(world, eyePosition, aimDirection, reach, occluderHit);
        return Raycast.castEntity(world, eyePosition, aimDirection, reach, occluderHit.getDistance(),
                player, entityHit);
    }

    private void handleLeftClick() {
        if (world == null || camera == null || player == null) {
            return;
        }
        Raycast.EntityHitResult hit = aimAtEntity(MELEE_REACH);
        isLeftMouseDown = !hit.isHit();
        if (hit.isHit()) {
            resetMiningProgress();
            player.attack(world, hit.getEntity(), aimDirection);
        }
    }

    private void handleRightClickPlaceBlock() {
        if (world == null || camera == null || player == null) {
            return;
        }

        // Tương tác thực thể được ưu tiên, kể cả khi ô Hotbar đang trống
        Raycast.EntityHitResult target = aimAtEntity(RAYCAST_REACH);
        if (target.isHit() && target.getEntity().onPlayerInteract(world, player)) {
            return;
        }

        // Lấy Hotbar của Player thông qua Composition
        Hotbar hotbar = player.getHotbar();
        Item selectedItem = hotbar.getSelectedItem();

        // Uống Milk Bucket: xóa mọi hiệu ứng trạng thái và trả lại Bucket rỗng
        if (selectedItem == Item.MILK_BUCKET && hotbar.getSelectedCount() > 0) {
            player.clearStatusEffects();
            hotbar.consumeSelectedItemStack();
            if (!hotbar.addItem(Item.BUCKET, 1)) {
                world.spawnDroppedItem(new ItemEntity(player.getPosition().x,
                        player.getPosition().y + 1.0f, player.getPosition().z, Item.BUCKET));
            }
            if (audioManager != null) {
                audioManager.playEffect(AudioManager.Effect.PICKUP, 0.35f);
            }
            return;
        }

        // Kiểm tra ô đang chọn có block khả dụng không
        Block selectedBlock = hotbar.getSelectedBlock();
        if (selectedBlock == Block.AIR || hotbar.getSelectedCount() <= 0) {
            return;
        }

        // Bắn tia từ mắt Camera theo hướng nhìn, tầm với 5.0 ô voxel
        Raycast.HitResult hit = Raycast.cast(world, camera.copyPosition(eyePosition), camera.copyFront(aimDirection),
                RAYCAST_REACH, placementHit);
        if (!hit.isHit()) {
            return;
        }

        int x = hit.getBlockX();
        int y = hit.getBlockY();
        int z = hit.getBlockZ();
        if (selectedBlock == Block.SNOW_LAYER && hit.getBlock() == Block.SNOW_LAYER
                && world.getBlockState(x, y, z) < 7) {
            if (world.tryStackSnow(x, y, z, player)) {
                finishBlockPlacement(hotbar, selectedBlock);
            }
            return;
        }

        // Ưu tiên thay thế ô đang ngắm, sau đó thử ô sát mặt mà tia chạm
        if (world.tryPlaceBlock(x, y, z, selectedBlock, player)
                || world.tryPlaceBlock(hit.getPrevBlockX(), hit.getPrevBlockY(), hit.getPrevBlockZ(), selectedBlock, player)) {
            finishBlockPlacement(hotbar, selectedBlock);
        }
    }

    private void finishBlockPlacement(Hotbar hotbar, Block placedBlock) {
        hotbar.consumeSelectedItem();
        if (audioManager != null) {
            audioManager.playPlace(placedBlock);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width > 0 && height > 0) {
            Gdx.gl.glViewport(0, 0, width, height);
        }
    }

    @Override
    public void dispose() {
        // Giải phóng Mesh dùng chung cho các ItemEntity trước khi hủy World
        ItemEntity.cleanupSharedMeshes();

        // Giải phóng lần lượt từng hệ thống con
        if (audioManager != null) {
            audioManager.dispose();
        }
        if (uiRenderer != null) {
            uiRenderer.dispose();
        }
        if (weatherRenderer != null) {
            weatherRenderer.dispose();
        }
        if (skyRenderer != null) {
            skyRenderer.dispose();
        }
        if (world != null) {
            world.dispose();
        }
        if (mobRenderer != null) {
            mobRenderer.dispose();
        }
        if (mobTextures != null) {
            mobTextures.dispose();
        }
        if (itemAtlas != null) {
            itemAtlas.dispose();
        }
        if (textureAtlas != null) {
            textureAtlas.dispose();
        }
        if (shaderProgram != null) {
            shaderProgram.dispose();
        }
    }

    // TRIỂN KHAI GIAO DIỆN InputProcessor

    @Override
    public boolean keyDown(int keycode) {
        // Backend chỉ gửi keyDown ở lần nhấn đầu, nên giữ F1 không làm đổi thêm mức
        if (keycode == Input.Keys.F1 && player != null) {
            player.cycleTerrainSpeed();
            return true;
        }

        // Ghi nhận Ctrl cả khi Pause để Ctrl+C đọc đúng trạng thái tại lúc nhấn
        if (keycode == Input.Keys.CONTROL_LEFT) {
            leftControlDown = true;
            return false;
        }
        if (keycode == Input.Keys.CONTROL_RIGHT) {
            rightControlDown = true;
            return false;
        }

        // Phím ESC: Tạm dừng (lần 1) hoặc thoát game (lần 2 khi đang Pause)
        if (keycode == Input.Keys.ESCAPE) {
            if (!isPaused) {
                pauseGame();
            } else {
                // ESC lần 2 khi đang Pause -> đóng cửa sổ, thoát hoàn toàn khỏi game
                Gdx.app.exit();
            }
            return true;
        }

        // Phím số 1..9: Chọn ô trên thanh 9 ô Hotbar (chỉ khi đang chơi, không Pause)
        if (!isPaused && player != null) {
            // Dùng trạng thái theo sự kiện vì Ctrl có thể đã được nhả khi hàng đợi được xử lý
            if (keycode == Input.Keys.C && (leftControlDown || rightControlDown)) {
                BiomeType biome = BIOME_TOUR[nextBiomeIndex];
                nextBiomeIndex = (nextBiomeIndex + 1) % BIOME_TOUR.length;
                if (player.teleportToBiome(world, biome)) {
                    resetMiningProgress();
                }
                return true;
            }
            // Phím thử môi trường chỉ hoạt động khi đang chơi
            switch (keycode) {
                case Input.Keys.F6 -> {
                    weather.toggle();
                    return true;
                }
                case Input.Keys.F7 -> {
                    worldTime.nextMilestone();
                    return true;
                }
                case Input.Keys.F8 -> {
                    worldTime.toggleFastForward();
                    return true;
                }
                default -> {
                    // Các phím còn lại tiếp tục được xử lý bởi Hotbar và Player
                }
            }
            int slotIndex = getHotbarSlotFromKeycode(keycode);
            if (slotIndex >= 0) {
                player.getHotbar().selectSlot(slotIndex);
                return true;
            }
        }

        return false;
    }

    private int getHotbarSlotFromKeycode(int keycode) {
        if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9) {
            return keycode - Input.Keys.NUM_1;
        }
        return -1;
    }

    @Override
    public boolean keyUp(int keycode) {
        if (keycode == Input.Keys.CONTROL_LEFT) {
            leftControlDown = false;
        } else if (keycode == Input.Keys.CONTROL_RIGHT) {
            rightControlDown = false;
        }
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        // Cập nhật tọa độ chuột hiện tại (dùng cho Hit-Testing)
        currentMouseX = screenX;
        currentMouseY = screenY;

        if (isPaused) {
            // Trạng thái Pause: chỉ xử lý click chuột trái trên Pause Menu
            if (button == Input.Buttons.LEFT) {
                handlePauseMenuMouseClick(screenX, screenY, true);
            }
            return true;
        }

        // Trạng thái chơi: xử lý đào và đặt block
        if (button == Input.Buttons.LEFT) {
            handleLeftClick();
        } else if (button == Input.Buttons.RIGHT) {
            handleRightClickPlaceBlock();
        }

        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        currentMouseX = screenX;
        currentMouseY = screenY;

        if (isPaused) {
            if (button == Input.Buttons.LEFT) {
                handlePauseMenuMouseClick(screenX, screenY, false);
            }
            return true;
        }

        // Nhả chuột trái: dừng đào block và reset tiến trình
        if (button == Input.Buttons.LEFT) {
            isLeftMouseDown = false;
            resetMiningProgress();
        }

        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        currentMouseX = screenX;
        currentMouseY = screenY;

        // Khi đang Pause và đang kéo thanh trượt Volume
        if (isPaused && isDraggingVolumeSlider && uiRenderer != null && audioManager != null) {
            int screenWidth = Gdx.graphics.getWidth();
            int screenHeight = Gdx.graphics.getHeight();
            float newVol = uiRenderer.getSliderVolumeAtCursor(screenX, screenY, screenWidth, screenHeight);
            if (newVol >= 0.0f) {
                audioManager.setVolume(newVol);
            }
        }

        return true;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        currentMouseX = screenX;
        currentMouseY = screenY;
        return true;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        if (!isPaused && player != null) {
            player.getHotbar().scroll(-amountY);
        }
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return touchUp(screenX, screenY, pointer, button);
    }
}
