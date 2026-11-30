package com.voxelgame.client.render;

import com.voxelgame.world.item.Item;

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
import java.util.List;

public final class ItemTextureAtlas implements Disposable {

    public static final int TILE_SIZE = 16;
    public static final int ATLAS_COLS = 8;
    public static final int ATLAS_ROWS = 8;
    public static final int ATLAS_WIDTH = TILE_SIZE * ATLAS_COLS;
    public static final int ATLAS_HEIGHT = TILE_SIZE * ATLAS_ROWS;

    private final com.badlogic.gdx.graphics.Texture gdxTexture;

    public ItemTextureAtlas() {
        Pixmap atlasPixmap = new Pixmap(ATLAS_WIDTH, ATLAS_HEIGHT, Pixmap.Format.RGBA8888);
        try {
            atlasPixmap.setBlending(Pixmap.Blending.None);
            List<Item> items = Item.allStandaloneItems();
            for (int i = 0; i < items.size(); i++) {
                Item item = items.get(i);
                loadItemIntoTile(atlasPixmap, item);
            }
            gdxTexture = new com.badlogic.gdx.graphics.Texture(atlasPixmap);
        } finally {
            atlasPixmap.dispose();
        }
        try {
            gdxTexture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            gdxTexture.setWrap(TextureWrap.ClampToEdge, TextureWrap.ClampToEdge);
        } catch (RuntimeException | Error failure) {
            gdxTexture.dispose();
            throw failure;
        }
    }

    private void loadItemIntoTile(Pixmap atlasPixmap, Item item) {
        String textureName = item.getTextureName();
        int tileIndex = item.getAtlasTileIndex();
        Pixmap source = textureName == null ? null : loadPixmap("textures/item/" + textureName + ".png");
        if (source != null) {
            try {
                int srcW = source.getWidth();
                int srcH = source.getHeight();
                for (int ty = 0; ty < TILE_SIZE; ty++) {
                    for (int tx = 0; tx < TILE_SIZE; tx++) {
                        int sx = Math.min(srcW - 1, (int) (((tx + 0.5f) / TILE_SIZE) * srcW));
                        int sy = Math.min(srcH - 1, (int) (((ty + 0.5f) / TILE_SIZE) * srcH));
                        putAtlasPixel(atlasPixmap, tileIndex, tx, ty, Texture.readNormalizedPixel(source, sx, sy));
                    }
                }
                return;
            } finally {
                source.dispose();
            }
        }
        drawFallbackTile(atlasPixmap, tileIndex, item.getFallbackRgb(), item.isCubeItem());
    }

    private void drawFallbackTile(Pixmap atlasPixmap, int tileIndex, int rgb, boolean fullCube) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        for (int ty = 0; ty < TILE_SIZE; ty++) {
            for (int tx = 0; tx < TILE_SIZE; tx++) {
                boolean visible = fullCube || (tx >= 3 && tx <= 12 && ty >= 3 && ty <= 12);
                int alpha = visible ? 255 : 0;
                int grain = ((tx * 11 + ty * 7 + tileIndex * 5) % 15) - 7;
                int rgba = (clamp(r + grain) << 24)
                        | (clamp(g + grain) << 16)
                        | (clamp(b + grain) << 8)
                        | alpha;
                putAtlasPixel(atlasPixmap, tileIndex, tx, ty, rgba);
            }
        }
    }

    private void putAtlasPixel(Pixmap atlasPixmap, int tileIndex, int tx, int ty, int rgba) {
        int col = tileIndex % ATLAS_COLS;
        int row = tileIndex / ATLAS_COLS;
        atlasPixmap.drawPixel(col * TILE_SIZE + tx, row * TILE_SIZE + ty, rgba);
    }

    private Pixmap loadPixmap(String relativePath) {
        ResourcePack pack = ResourcePack.active();
        if (pack != null) {
            Pixmap fromPack = pack.load(relativePath);
            if (fromPack != null) {
                return fromPack;
            }
        }

        byte[] rawBytes = null;
        try (InputStream is = ItemTextureAtlas.class.getResourceAsStream("/" + relativePath)) {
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
            System.err.println("[ItemTextureAtlas] Không giải mã được " + relativePath + ": " + e.getMessage());
            return null;
        }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    public void bind() {
        gdxTexture.bind(0);
    }

    public void unbind() {
        Gdx.gl.glBindTexture(GL20.GL_TEXTURE_2D, 0);
    }

    @Override
    public void dispose() {
        if (gdxTexture != null) {
            gdxTexture.dispose();
        }
    }
}
