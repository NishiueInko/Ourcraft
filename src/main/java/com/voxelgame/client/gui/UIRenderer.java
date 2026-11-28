package com.voxelgame.client.gui;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.render.Camera;
import com.voxelgame.client.render.FirstPersonRenderer;
import com.voxelgame.client.render.ItemTextureAtlas;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.client.render.Texture;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.gamemode.GameMode;
import com.voxelgame.world.level.World;
import com.voxelgame.world.level.WorldTime;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.weather.WeatherManager;
import com.voxelgame.world.physics.Raycast;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.Disposable;

public class UIRenderer implements Disposable {

    private final HudRenderer hudRenderer;

    private final MainMenuScreen mainMenuScreen;
    private final SettingsScreen settingsScreen;
    private final PauseScreen pauseScreen;
    private final HotkeysScreen hotkeysScreen;
    private final CreditsScreen creditsScreen;

    public UIRenderer() {
        this.hudRenderer = new HudRenderer();
        this.mainMenuScreen = new MainMenuScreen();
        this.settingsScreen = new SettingsScreen();
        this.pauseScreen = new PauseScreen();
        this.hotkeysScreen = new HotkeysScreen();
        this.creditsScreen = new CreditsScreen();
    }

    public HudRenderer getHudRenderer() {
        return hudRenderer;
    }

    public MainMenuScreen getMainMenuScreen() {
        return mainMenuScreen;
    }

    public SettingsScreen getSettingsScreen() {
        return settingsScreen;
    }

    public PauseScreen getPauseScreen() {
        return pauseScreen;
    }

    public HotkeysScreen getHotkeysScreen() {
        return hotkeysScreen;
    }

    public CreditsScreen getCreditsScreen() {
        return creditsScreen;
    }

    public void setEnvironment(WorldTime time, WeatherManager weatherManager) {
        hudRenderer.setEnvironment(time, weatherManager);
    }

    public void setInventoryScreen(InventoryScreen inventoryScreen) {
        hudRenderer.setInventoryScreen(inventoryScreen);
    }

    public void setCreativeInventoryScreen(CreativeInventoryScreen creativeInventoryScreen) {
        hudRenderer.setCreativeInventoryScreen(creativeInventoryScreen);
    }

    public void showGameModeToast(GameMode mode) {
        hudRenderer.showGameModeToast(mode);
    }

    public void updateToast(float deltaTime) {
        hudRenderer.updateToast(deltaTime);
    }

    public void setDebugOverlay(DebugOverlayRenderer debugOverlay, World world) {
        hudRenderer.setDebugOverlay(debugOverlay, world);
    }

    public static boolean hasGlyph(char c) {
        return BitmapFont.hasGlyph(c);
    }

    void drawOverlayRect(ShaderProgram shader, float x, float y, float w, float h,
                         float r, float g, float b, float a) {
        hudRenderer.drawOverlayRect(shader, x, y, w, h, r, g, b, a);
    }

    float measureOverlayTextWidth(CharSequence text, float scale) {
        return hudRenderer.measureOverlayTextWidth(text, scale);
    }

    float measureOverlayTextHeight(float scale) {
        return hudRenderer.measureOverlayTextHeight(scale);
    }

    void drawOverlayText(ShaderProgram shader, CharSequence text, float x, float y, float scale) {
        hudRenderer.drawOverlayText(shader, text, x, y, scale);
    }

    public void renderTargetBlockOverlay3D(ShaderProgram shader, Raycast.HitResult hit, float miningProgress) {
        hudRenderer.renderTargetBlockOverlay3D(shader, hit, miningProgress);
    }

    public void renderTargetBlockOverlay3D(ShaderProgram shader, Raycast.HitResult hit,
                                           float miningProgress, Block.Bounds bounds) {
        hudRenderer.renderTargetBlockOverlay3D(shader, hit, miningProgress, bounds);
    }

    public void renderCactusFlash(ShaderProgram shader, Camera camera, int windowWidth, int windowHeight,
                                  float intensity) {
        hudRenderer.renderCactusFlash(shader, camera, windowWidth, windowHeight, intensity);
    }

    public void renderScreenEffects(ShaderProgram shader, Camera camera, int windowWidth, int windowHeight,
                                    Camera.LiquidView liquid, float intensity) {
        hudRenderer.renderScreenEffects(shader, camera, windowWidth, windowHeight, liquid, intensity);
    }

    public void render2DHUD(ShaderProgram shader, Texture textureAtlas, Camera camera, Player player,
                            AudioManager audioManager, int windowWidth, int windowHeight,
                            float miningProgress, boolean isPaused, double mouseX, double mouseY) {
        render2DHUD(shader, textureAtlas, null, camera, player, audioManager,
                windowWidth, windowHeight, miningProgress, isPaused, mouseX, mouseY);
    }

    public void render2DHUD(ShaderProgram shader, Texture textureAtlas, ItemTextureAtlas itemAtlas,
                            Camera camera, Player player, AudioManager audioManager,
                            int windowWidth, int windowHeight, float miningProgress,
                            boolean isPaused, double mouseX, double mouseY) {
        Hotbar hotbar = (player != null) ? player.getHotbar() : null;
        render2DHUDInternal(shader, textureAtlas, itemAtlas, camera, hotbar, audioManager,
                windowWidth, windowHeight, miningProgress, isPaused, mouseX, mouseY, player);
    }

    public void render2DHUD(ShaderProgram shader, Texture textureAtlas, Camera camera, Hotbar hotbar,
                            AudioManager audioManager, int windowWidth, int windowHeight,
                            float miningProgress, boolean isPaused, double mouseX, double mouseY) {
        render2DHUDInternal(shader, textureAtlas, null, camera, hotbar, audioManager,
                windowWidth, windowHeight, miningProgress, isPaused, mouseX, mouseY, null);
    }

    private void render2DHUDInternal(ShaderProgram shader, Texture textureAtlas, ItemTextureAtlas itemAtlas,
                                     Camera camera, Hotbar hotbar, AudioManager audioManager,
                                     int windowWidth, int windowHeight, float miningProgress,
                                     boolean isPaused, double mouseX, double mouseY, Player player) {
        GuiTextureAtlas atlas = hudRenderer.ensureGuiAtlas();

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shader.enable2DUIMode(camera.getOrthoMatrix(windowWidth, windowHeight));

        hudRenderer.renderBaseHud(shader, textureAtlas, itemAtlas, atlas, hotbar, player, windowWidth, windowHeight);

        if (!isPaused) {
            hudRenderer.renderInGameOverlays(shader, this, textureAtlas, itemAtlas, atlas, camera,
                    player, windowWidth, windowHeight, miningProgress, mouseX, mouseY);
        } else if (hotkeysScreen.isOpen()) {
            hotkeysScreen.render(shader, hudRenderer, atlas, windowWidth, windowHeight, mouseX, mouseY);
        } else if (creditsScreen.isOpen()) {
            creditsScreen.render(shader, hudRenderer, atlas, windowWidth, windowHeight, mouseX, mouseY);
        } else {
            pauseScreen.render(shader, hudRenderer, atlas, audioManager, windowWidth, windowHeight, mouseX, mouseY);
        }

        shader.enable3DWorldMode();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    public void renderFullScreenMenu(ShaderProgram shader, Camera camera, AudioManager audioManager,
                                     FirstPersonRenderer steveRenderer, int windowWidth, int windowHeight,
                                     double mouseX, double mouseY) {
        GuiTextureAtlas atlas = hudRenderer.ensureGuiAtlas();

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shader.enable2DUIMode(camera.getOrthoMatrix(windowWidth, windowHeight));

        if (hotkeysScreen.isOpen()) {
            hotkeysScreen.render(shader, hudRenderer, atlas, windowWidth, windowHeight, mouseX, mouseY);
        } else if (creditsScreen.isOpen()) {
            creditsScreen.render(shader, hudRenderer, atlas, windowWidth, windowHeight, mouseX, mouseY);
        } else if (settingsScreen.isOpen()) {
            settingsScreen.render(shader, hudRenderer, atlas, audioManager, windowWidth, windowHeight, mouseX, mouseY);
        } else {
            mainMenuScreen.render(shader, hudRenderer, atlas, steveRenderer, windowWidth, windowHeight, mouseX, mouseY);
        }

        shader.enable3DWorldMode();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    public boolean isInsideResumeButton(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return pauseScreen.isInsideResumeButton(mouseX, mouseY, windowWidth, windowHeight);
    }

    public boolean isInsideVolumeMinus(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return pauseScreen.isInsideVolumeMinus(mouseX, mouseY, windowWidth, windowHeight);
    }

    public boolean isInsideVolumePlus(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return pauseScreen.isInsideVolumePlus(mouseX, mouseY, windowWidth, windowHeight);
    }

    public float getSliderVolumeAtCursor(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return pauseScreen.getSliderVolumeAtCursor(mouseX, mouseY, windowWidth, windowHeight);
    }

    @Override
    public void dispose() {
        mainMenuScreen.dispose();
        settingsScreen.dispose();
        pauseScreen.dispose();
        hotkeysScreen.dispose();
        creditsScreen.dispose();
        hudRenderer.dispose();
    }
}
