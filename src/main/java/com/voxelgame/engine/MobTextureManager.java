package com.voxelgame.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

public final class MobTextureManager implements Disposable {

    record Skin(Texture texture, int width, int height, boolean fallback) {

        void bind() {
            texture.bind(0);
        }
    }

    private static final int FALLBACK_SIZE = 16;

    private static final int RABBIT_EYE_Y = 7;
    private static final int RABBIT_LEFT_EYE_X = 6;
    private static final int RABBIT_RIGHT_EYE_X = 8;
    private static final int RABBIT_EYE_RED_RGBA = 0xc83c4aff;
    private final Map<MobTextureKey, Skin> skins = new HashMap<>();
    private final Map<MobTextureKey, Skin> layoutFallbacks = new HashMap<>();
    private boolean disposed;

    Skin load(MobTextureKey key) {
        if (key == null) {
            return null;
        }
        if (disposed) {
            throw new IllegalStateException("Cache texture mob đã được giải phóng");
        }
        return skins.computeIfAbsent(key, this::readSkin);
    }

    Skin layoutFallback(MobTextureKey key) {
        return layoutFallbacks.computeIfAbsent(key, incompatible -> {
            Gdx.app.error("MobTextureManager", "Bố cục ảnh không đủ cho mô hình " + incompatible.path());
            return createFallback(incompatible.fallbackRgb());
        });
    }

    private Skin readSkin(MobTextureKey key) {
        String path = key.path();
        Texture texture = null;
        try {
            FileHandle file = Gdx.files.classpath(path);
            if (!file.exists()) {
                throw new IllegalArgumentException("Thiếu tệp PNG");
            }
            texture = key.group().equals("rabbit") && key.name().equals("white")
                    ? createWhiteRabbitSkin(file) : new Texture(file, false);
            configure(texture);
            return new Skin(texture, texture.getWidth(), texture.getHeight(), false);
        } catch (RuntimeException error) {
            if (texture != null) {
                texture.dispose();
            }
            Gdx.app.error("MobTextureManager", "Dùng ảnh dự phòng cho " + path + ": " + error.getMessage());
            return createFallback(key.fallbackRgb());
        }
    }

    private static Texture createWhiteRabbitSkin(FileHandle file) {
        Pixmap image = new Pixmap(file);
        try {
            if (image.getWidth() > RABBIT_RIGHT_EYE_X && image.getHeight() > RABBIT_EYE_Y) {
                image.drawPixel(RABBIT_LEFT_EYE_X, RABBIT_EYE_Y, RABBIT_EYE_RED_RGBA);
                image.drawPixel(RABBIT_RIGHT_EYE_X, RABBIT_EYE_Y, RABBIT_EYE_RED_RGBA);
            }
            return new Texture(image, false);
        } finally {
            image.dispose();
        }
    }

    private static Skin createFallback(int rgb) {
        Pixmap image = new Pixmap(FALLBACK_SIZE, FALLBACK_SIZE, Pixmap.Format.RGBA8888);
        Texture texture = null;
        try {
            image.setColor((rgb << 8) | 0xff);
            image.fill();
            texture = new Texture(image, false);
            configure(texture);
            return new Skin(texture, FALLBACK_SIZE, FALLBACK_SIZE, true);
        } catch (RuntimeException error) {
            if (texture != null) {
                texture.dispose();
            }
            throw error;
        } finally {
            image.dispose();
        }
    }

    private static void configure(Texture texture) {
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        for (Skin skin : skins.values()) {
            skin.texture.dispose();
        }
        skins.clear();
        for (Skin skin : layoutFallbacks.values()) {
            skin.texture.dispose();
        }
        layoutFallbacks.clear();
    }
}
