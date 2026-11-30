package com.voxelgame.client.gui;

import com.voxelgame.client.render.ResourcePack;
import com.voxelgame.client.render.Texture;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.utils.Disposable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

public class GuiTextureAtlas implements Disposable {

    public static final int ATLAS_WIDTH = 512;
    public static final int ATLAS_HEIGHT = 256;

    public static final int INVENTORY_TEXTURE_SIZE = 256;
    public static final int INVENTORY_PANEL_WIDTH = 176;
    public static final int INVENTORY_PANEL_HEIGHT = 166;

    public static final float[] INVENTORY_PANEL_UV = {
            0.0f,
            0.0f,
            (float) INVENTORY_PANEL_WIDTH / INVENTORY_TEXTURE_SIZE,
            (float) INVENTORY_PANEL_HEIGHT / INVENTORY_TEXTURE_SIZE
    };

    public static final String INVENTORY_TEXTURE_PATH = "textures/gui/container/inventory.png";

    public enum SpriteKey {
        HOTBAR("textures/gui/sprites/hud/hotbar.png", 0, 0, 182, 22),
        HOTBAR_SELECTION("textures/gui/sprites/hud/hotbar_selection.png", 184, 0, 24, 23),
        CROSSHAIR("textures/gui/sprites/hud/crosshair.png", 210, 0, 15, 15),
        WIDGET_SLIDER_HANDLE("textures/gui/sprites/widget/slider_handle.png", 228, 0, 8, 20),
        WIDGET_SLIDER_HANDLE_HIGHLIGHTED("textures/gui/sprites/widget/slider_handle_highlighted.png", 238, 0, 8, 20),

        HEART_CONTAINER("textures/gui/sprites/hud/heart/container.png", 0, 26, 9, 9),
        HEART_FULL("textures/gui/sprites/hud/heart/full.png", 11, 26, 9, 9),
        HEART_HALF("textures/gui/sprites/hud/heart/half.png", 22, 26, 9, 9),
        HEART_POISONED_FULL("textures/gui/sprites/hud/heart/poisoned_full.png", 33, 26, 9, 9),
        HEART_POISONED_HALF("textures/gui/sprites/hud/heart/poisoned_half.png", 44, 26, 9, 9),
        HEART_VEHICLE_CONTAINER("textures/gui/sprites/hud/heart/vehicle_container.png", 55, 26, 9, 9),
        HEART_VEHICLE_FULL("textures/gui/sprites/hud/heart/vehicle_full.png", 66, 26, 9, 9),
        HEART_VEHICLE_HALF("textures/gui/sprites/hud/heart/vehicle_half.png", 77, 26, 9, 9),

        FOOD_EMPTY("textures/gui/sprites/hud/food_empty.png", 0, 38, 9, 9),
        FOOD_FULL("textures/gui/sprites/hud/food_full.png", 11, 38, 9, 9),
        FOOD_HALF("textures/gui/sprites/hud/food_half.png", 22, 38, 9, 9),
        FOOD_EMPTY_HUNGER("textures/gui/sprites/hud/food_empty_hunger.png", 33, 38, 9, 9),
        FOOD_FULL_HUNGER("textures/gui/sprites/hud/food_full_hunger.png", 44, 38, 9, 9),
        FOOD_HALF_HUNGER("textures/gui/sprites/hud/food_half_hunger.png", 55, 38, 9, 9),
        AIR("textures/gui/sprites/hud/air.png", 66, 38, 9, 9),
        AIR_BURSTING("textures/gui/sprites/hud/air_bursting.png", 77, 38, 9, 9),
        AIR_EMPTY("textures/gui/sprites/hud/air_empty.png", 88, 38, 9, 9),

        JUMP_BAR_BACKGROUND("textures/gui/sprites/hud/jump_bar_background.png", 0, 50, 182, 5),
        JUMP_BAR_PROGRESS("textures/gui/sprites/hud/jump_bar_progress.png", 0, 57, 182, 5),
        JUMP_BAR_COOLDOWN("textures/gui/sprites/hud/jump_bar_cooldown.png", 0, 64, 182, 5),

        WIDGET_BUTTON("textures/gui/sprites/widget/button.png", 0, 74, 200, 20),
        WIDGET_BUTTON_HIGHLIGHTED("textures/gui/sprites/widget/button_highlighted.png", 0, 96, 200, 20),
        WIDGET_BUTTON_DISABLED("textures/gui/sprites/widget/button_disabled.png", 0, 118, 200, 20),
        WIDGET_SLIDER("textures/gui/sprites/widget/slider.png", 0, 140, 200, 20),
        WIDGET_SLIDER_HIGHLIGHTED("textures/gui/sprites/widget/slider_highlighted.png", 0, 162, 200, 20);

        public final String resourcePath;

        public final int atlasX;
        public final int atlasY;

        public final int width;
        public final int height;

        SpriteKey(String resourcePath, int atlasX, int atlasY, int width, int height) {
            this.resourcePath = resourcePath;
            this.atlasX = atlasX;
            this.atlasY = atlasY;
            this.width = width;
            this.height = height;
        }
    }

    private static final SpriteKey[] ALL_KEYS = SpriteKey.values();
    private static final float[][] PRECOMPUTED_UVS = createUvTable();

    private static float[][] createUvTable() {
        float[][] table = new float[ALL_KEYS.length][];
        for (int i = 0; i < ALL_KEYS.length; i++) {
            SpriteKey key = ALL_KEYS[i];
            table[i] = new float[]{
                    (float) key.atlasX / ATLAS_WIDTH,
                    (float) key.atlasY / ATLAS_HEIGHT,
                    (float) (key.atlasX + key.width) / ATLAS_WIDTH,
                    (float) (key.atlasY + key.height) / ATLAS_HEIGHT
            };
        }
        return table;
    }

    private final com.badlogic.gdx.graphics.Texture hudTexture;

    private final com.badlogic.gdx.graphics.Texture inventoryTexture;

    private final com.badlogic.gdx.graphics.Texture slotGlyphTexture;

    private final com.badlogic.gdx.graphics.Texture creativeFrameTexture;

    private final com.badlogic.gdx.graphics.Texture scrollerTexture;

    private final com.badlogic.gdx.graphics.Texture playerSkinTexture;

    public GuiTextureAtlas() {
        com.badlogic.gdx.graphics.Texture builtHud = null;
        com.badlogic.gdx.graphics.Texture builtInventory = null;

        Pixmap hudPixmap = buildHudAtlasPixmap();
        try {
            builtHud = new com.badlogic.gdx.graphics.Texture(hudPixmap);
        } finally {
            hudPixmap.dispose();
        }

        try {
            builtHud.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            builtHud.setWrap(TextureWrap.ClampToEdge, TextureWrap.ClampToEdge);

            Pixmap invPixmap = buildInventoryPixmap();
            try {
                builtInventory = new com.badlogic.gdx.graphics.Texture(invPixmap);
            } finally {
                invPixmap.dispose();
            }
            builtInventory.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            builtInventory.setWrap(TextureWrap.ClampToEdge, TextureWrap.ClampToEdge);
        } catch (RuntimeException | Error failure) {
            if (builtInventory != null) {
                builtInventory.dispose();
            }
            builtHud.dispose();
            throw failure;
        }

        this.hudTexture = builtHud;
        this.inventoryTexture = builtInventory;
        this.slotGlyphTexture = buildSlotGlyphTexture();
        this.creativeFrameTexture = loadStandaloneTexture("textures/gui/container/creative_inventory/tab_items.png");
        this.scrollerTexture = loadStandaloneTexture(
                "textures/gui/sprites/container/creative_inventory/scroller.png");
        this.playerSkinTexture = loadStandaloneTexture("textures/entity/player/wide/steve.png");
    }

    public static float[] uvOf(SpriteKey key) {
        if (key == null) {
            throw new IllegalArgumentException("SpriteKey không được null");
        }
        return PRECOMPUTED_UVS[key.ordinal()];
    }

    public static Pixmap buildHudAtlasPixmap() {
        Pixmap atlas = new Pixmap(ATLAS_WIDTH, ATLAS_HEIGHT, Pixmap.Format.RGBA8888);
        atlas.setBlending(Pixmap.Blending.None);
        atlas.setColor(0);
        atlas.fill();

        for (int i = 0; i < ALL_KEYS.length; i++) {
            SpriteKey key = ALL_KEYS[i];
            Pixmap source = loadPixmap(key.resourcePath);
            if (source == null) {
                fillFallbackRect(atlas, key.atlasX, key.atlasY, key.width, key.height);
                continue;
            }
            try {
                blitNormalized(atlas, source, key.atlasX, key.atlasY, key.width, key.height);
            } finally {
                source.dispose();
            }
        }
        return atlas;
    }

    private static Pixmap buildInventoryPixmap() {
        Pixmap result = new Pixmap(INVENTORY_TEXTURE_SIZE, INVENTORY_TEXTURE_SIZE, Pixmap.Format.RGBA8888);
        result.setBlending(Pixmap.Blending.None);
        result.setColor(0);
        result.fill();

        Pixmap source = loadPixmap(INVENTORY_TEXTURE_PATH);
        if (source == null) {
            fillFallbackRect(result, 0, 0, INVENTORY_PANEL_WIDTH, INVENTORY_PANEL_HEIGHT);
            return result;
        }
        try {
            blitNormalized(result, source, 0, 0, INVENTORY_TEXTURE_SIZE, INVENTORY_TEXTURE_SIZE);
        } finally {
            source.dispose();
        }
        return result;
    }

    private static void blitNormalized(Pixmap dst, Pixmap source, int dstX, int dstY, int dstW, int dstH) {
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        if (srcW <= 0 || srcH <= 0) {
            return;
        }
        for (int ty = 0; ty < dstH; ty++) {
            int sy = (srcH == dstH) ? ty : Math.min(srcH - 1, (int) (((ty + 0.5f) / dstH) * srcH));
            for (int tx = 0; tx < dstW; tx++) {
                int sx = (srcW == dstW) ? tx : Math.min(srcW - 1, (int) (((tx + 0.5f) / dstW) * srcW));
                int rgba = Texture.readNormalizedPixel(source, sx, sy);
                dst.drawPixel(dstX + tx, dstY + ty, rgba);
            }
        }
    }

    private static void fillFallbackRect(Pixmap dst, int x, int y, int w, int h) {
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                boolean border = px == 0 || py == 0 || px == w - 1 || py == h - 1;
                int rgba = border ? 0x909098FF : 0x383C46D8;
                dst.drawPixel(x + px, y + py, rgba);
            }
        }
    }

    private static Pixmap loadPixmap(String relativePath) {
        ResourcePack pack = ResourcePack.active();
        if (pack != null) {
            Pixmap fromPack = pack.load(relativePath);
            if (fromPack != null) {
                return fromPack;
            }
        }

        byte[] rawBytes = null;
        String resourcePath = relativePath.startsWith("/") ? relativePath : "/" + relativePath;
        try (InputStream is = GuiTextureAtlas.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                rawBytes = is.readAllBytes();
            }
        } catch (IOException ignored) {
        }
        if (rawBytes == null) {
            File file = new File("resourcepacks/vanilla/assets/minecraft/" + relativePath);
            if (file.exists() && file.isFile()) {
                try {
                    rawBytes = Files.readAllBytes(file.toPath());
                } catch (IOException ignored) {
                }
            }
        }
        if (rawBytes == null) {
            return null;
        }
        try {
            return new Pixmap(rawBytes, 0, rawBytes.length);
        } catch (Exception e) {
            System.err.println("[GuiTextureAtlas] Không thể giải mã ảnh GUI '" + relativePath + "': " + e.getMessage());
            return null;
        }
    }

    public void bindHudAtlas() {
        hudTexture.bind(0);
    }

    public void bindInventoryTexture() {
        inventoryTexture.bind(0);
    }

    public void unbind() {
        Gdx.gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
    }

    public com.badlogic.gdx.graphics.Texture getHudTexture() {
        return hudTexture;
    }

    public com.badlogic.gdx.graphics.Texture getInventoryTexture() {
        return inventoryTexture;
    }

    public enum SlotGlyph {
        HELMET("textures/gui/sprites/container/slot/helmet.png"),
        CHESTPLATE("textures/gui/sprites/container/slot/chestplate.png"),
        LEGGINGS("textures/gui/sprites/container/slot/leggings.png"),
        BOOTS("textures/gui/sprites/container/slot/boots.png"),
        SHIELD("textures/gui/sprites/container/slot/shield.png");

        private final String path;

        SlotGlyph(String path) {
            this.path = path;
        }
    }

    public static final int GLYPH_SIZE = 16;
    private static final int GLYPH_COLS = 4;
    private static final int GLYPH_ROWS = 2;
    private static final int GLYPH_ATLAS_W = GLYPH_SIZE * GLYPH_COLS;
    private static final int GLYPH_ATLAS_H = GLYPH_SIZE * GLYPH_ROWS;

    private static final float[] CREATIVE_FRAME_UV = {
            0f, 0f,
            (float) 195 / 256,
            (float) 136 / 256
    };
    private static final float[] SCROLLER_UV = {0f, 0f, 1f, 1f};
    private static final float[][] GLYPH_UVS = createGlyphUvs();

    private static float[][] createGlyphUvs() {
        SlotGlyph[] glyphs = SlotGlyph.values();
        float[][] table = new float[glyphs.length][];
        for (int i = 0; i < glyphs.length; i++) {
            int col = i % GLYPH_COLS;
            int row = i / GLYPH_COLS;
            table[i] = new float[]{
                    col * (float) GLYPH_SIZE / GLYPH_ATLAS_W,
                    row * (float) GLYPH_SIZE / GLYPH_ATLAS_H,
                    (col + 1) * (float) GLYPH_SIZE / GLYPH_ATLAS_W,
                    (row + 1) * (float) GLYPH_SIZE / GLYPH_ATLAS_H
            };
        }
        return table;
    }

    private static com.badlogic.gdx.graphics.Texture buildSlotGlyphTexture() {
        Pixmap atlas = new Pixmap(GLYPH_ATLAS_W, GLYPH_ATLAS_H, Pixmap.Format.RGBA8888);
        try {
            atlas.setBlending(Pixmap.Blending.None);
            atlas.setColor(0);
            atlas.fill();
            SlotGlyph[] glyphs = SlotGlyph.values();
            for (int i = 0; i < glyphs.length; i++) {
                Pixmap source = loadPixmap(glyphs[i].path);
                if (source == null) {
                    continue;
                }
                try {
                    int col = i % GLYPH_COLS;
                    int row = i / GLYPH_COLS;
                    blitNormalized(atlas, source, col * GLYPH_SIZE, row * GLYPH_SIZE, GLYPH_SIZE, GLYPH_SIZE);
                } finally {
                    source.dispose();
                }
            }
            com.badlogic.gdx.graphics.Texture texture = new com.badlogic.gdx.graphics.Texture(atlas);
            texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            texture.setWrap(TextureWrap.ClampToEdge, TextureWrap.ClampToEdge);
            return texture;
        } catch (RuntimeException | Error failure) {
            return null;
        } finally {
            atlas.dispose();
        }
    }

    private static com.badlogic.gdx.graphics.Texture loadStandaloneTexture(String path) {
        Pixmap pixmap = loadPixmap(path);
        if (pixmap == null) {
            return null;
        }
        try {
            com.badlogic.gdx.graphics.Texture texture = new com.badlogic.gdx.graphics.Texture(pixmap);
            texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            texture.setWrap(TextureWrap.ClampToEdge, TextureWrap.ClampToEdge);
            return texture;
        } catch (RuntimeException | Error failure) {
            return null;
        } finally {
            pixmap.dispose();
        }
    }

    public static float[] creativeFrameUv() {
        return CREATIVE_FRAME_UV;
    }

    public static float[] scrollerUv() {
        return SCROLLER_UV;
    }

    public static float[] uvOfSlotGlyph(SlotGlyph glyph) {
        return GLYPH_UVS[glyph.ordinal()];
    }

    public static void skinUv(int x, int y, int w, int h, float[] out) {
        out[0] = x / 64f;
        out[1] = y / 64f;
        out[2] = (x + w) / 64f;
        out[3] = (y + h) / 64f;
    }

    public void bindSlotGlyphs() {
        if (slotGlyphTexture != null) {
            slotGlyphTexture.bind(0);
        }
    }

    public void bindCreativeFrame() {
        if (creativeFrameTexture != null) {
            creativeFrameTexture.bind(0);
        }
    }

    public void bindScroller() {
        if (scrollerTexture != null) {
            scrollerTexture.bind(0);
        }
    }

    public void bindPlayerSkin() {
        if (playerSkinTexture != null) {
            playerSkinTexture.bind(0);
        }
    }

    public boolean hasCreativeFrame() {
        return creativeFrameTexture != null;
    }

    public boolean hasScroller() {
        return scrollerTexture != null;
    }

    public boolean hasSlotGlyphs() {
        return slotGlyphTexture != null;
    }

    public boolean hasPlayerSkin() {
        return playerSkinTexture != null;
    }

    @Override
    public void dispose() {
        if (hudTexture != null) {
            hudTexture.dispose();
        }
        if (inventoryTexture != null) {
            inventoryTexture.dispose();
        }
        if (slotGlyphTexture != null) {
            slotGlyphTexture.dispose();
        }
        if (creativeFrameTexture != null) {
            creativeFrameTexture.dispose();
        }
        if (scrollerTexture != null) {
            scrollerTexture.dispose();
        }
        if (playerSkinTexture != null) {
            playerSkinTexture.dispose();
        }
    }
}
