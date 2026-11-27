package com.voxelgame.client.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxNativesLoader;

public class LiquidAnimator implements Disposable {

    public static final int WATER_FRAME_COUNT = 32;

    public static final int LAVA_FRAME_COUNT = 20;

    public static final float FRAME_DURATION_SECONDS = 0.10f;

    private static final String[] WATER_TEXTURE_CANDIDATES = {
            "textures/water_still.png",
            "water_still.png",
            "fliflight-clear-water-1.0.0-resourcepack-1.21.4/assets/minecraft/textures/block/water_still.png",
            "textures/fliflight-clear-water-1.0.0-resourcepack-1.21.4/assets/minecraft/textures/block/water_still.png"
    };

    private static final String[] LAVA_TEXTURE_CANDIDATES = {
            "textures/lava_still.png",
            "download.jpg",
            "textures/download.jpg",
            "lava.jpg",
            "lava.png"
    };

    private final Pixmap[] waterFrames = new Pixmap[WATER_FRAME_COUNT];
    private final Pixmap[] lavaFrames = new Pixmap[LAVA_FRAME_COUNT];

    private int currentWaterFrame;
    private int currentLavaFrame;
    private float frameTimer;
    private boolean disposed;

    public LiquidAnimator() {
        GdxNativesLoader.load();
        try {
            loadLiquidFrames(waterFrames, WATER_FRAME_COUNT, Texture.TileStyle.WATER, WATER_TEXTURE_CANDIDATES);
            loadLiquidFrames(lavaFrames, LAVA_FRAME_COUNT, Texture.TileStyle.LAVA, LAVA_TEXTURE_CANDIDATES);
        } catch (RuntimeException | Error failure) {
            dispose();
            throw failure;
        }
    }

    private static void loadLiquidFrames(
            Pixmap[] outFrames,
            int targetFrameCount,
            Texture.TileStyle style,
            String... candidateNames
    ) {
        Pixmap source = Texture.loadPixmapFlexible(candidateNames);
        if (source == null) {
            populateProceduralLiquidFrames(outFrames, targetFrameCount, style);
            return;
        }
        try {
            int srcWidth = Math.max(1, source.getWidth());
            int srcHeight = Math.max(1, source.getHeight());
            // Mỗi khung trên dải dọc có chiều cao bằng chiều rộng (hoặc toàn ảnh nếu không đủ)
            int frameHeight = Math.min(srcWidth, srcHeight);
            int availableFrames = Math.max(1, srcHeight / frameHeight);

            for (int frameIndex = 0; frameIndex < targetFrameCount; frameIndex++) {
                int srcFrame = frameIndex % availableFrames;
                int srcY = Math.min(srcHeight - frameHeight, srcFrame * frameHeight);
                Pixmap frame = new Pixmap(Texture.TILE_SIZE, Texture.TILE_SIZE, Pixmap.Format.RGBA8888);
                frame.setBlending(Pixmap.Blending.None);

                for (int ty = 0; ty < Texture.TILE_SIZE; ty++) {
                    int sy = srcY + Math.min(frameHeight - 1, (int) (((ty + 0.5f) / Texture.TILE_SIZE) * frameHeight));
                    for (int tx = 0; tx < Texture.TILE_SIZE; tx++) {
                        int sx = Math.min(srcWidth - 1, (int) (((tx + 0.5f) / Texture.TILE_SIZE) * srcWidth));
                        int rgba = Texture.sampleStyledRgba(source, sx, sy, style);
                        frame.drawPixel(tx, ty, rgba);
                    }
                }
                outFrames[frameIndex] = frame;
            }
        } finally {
            source.dispose();
        }
    }

    private static void populateProceduralLiquidFrames(
            Pixmap[] outFrames,
            int targetFrameCount,
            Texture.TileStyle style
    ) {
        boolean isWater = style == Texture.TileStyle.WATER;
        for (int frameIndex = 0; frameIndex < targetFrameCount; frameIndex++) {
            Pixmap frame = new Pixmap(Texture.TILE_SIZE, Texture.TILE_SIZE, Pixmap.Format.RGBA8888);
            frame.setBlending(Pixmap.Blending.None);
            for (int y = 0; y < Texture.TILE_SIZE; y++) {
                int shiftedY = (y + frameIndex) % Texture.TILE_SIZE;
                for (int x = 0; x < Texture.TILE_SIZE; x++) {
                    int rgba;
                    if (isWater) {
                        int wave = ((x + shiftedY * 2) % 5 == 0) ? 16 : (((x * 7 + shiftedY * 11) % 11) - 5);
                        rgba = Texture.packRgba(42 + wave, 112 + wave, 225 + wave, Texture.OPAQUE_WATER_ALPHA);
                    } else {
                        int glow = ((x * 3 + shiftedY * 5) % 7 == 0) ? 35 : (((x * 13 + shiftedY * 17) % 31) - 15);
                        rgba = Texture.packRgba(230 + glow, 108 + glow, 22 + glow / 2, 255);
                    }
                    frame.drawPixel(x, y, rgba);
                }
            }
            outFrames[frameIndex] = frame;
        }
    }

    public void update(float dt, Texture atlas) {
        if (disposed || dt <= 0.0f) {
            return;
        }
        frameTimer += dt;
        boolean frameChanged = false;
        while (frameTimer >= FRAME_DURATION_SECONDS) {
            frameTimer -= FRAME_DURATION_SECONDS;
            currentWaterFrame = (currentWaterFrame + 1) % WATER_FRAME_COUNT;
            currentLavaFrame = (currentLavaFrame + 1) % LAVA_FRAME_COUNT;
            frameChanged = true;
        }
        if (frameChanged && atlas != null && Gdx.gl != null) {
            atlas.updateTile(Texture.TILE_WATER, waterFrames[currentWaterFrame]);
            atlas.updateTile(Texture.TILE_LAVA, lavaFrames[currentLavaFrame]);
        }
    }

    public int getWaterFrameCount() {
        return WATER_FRAME_COUNT;
    }

    public int getLavaFrameCount() {
        return LAVA_FRAME_COUNT;
    }

    public int getCurrentWaterFrame() {
        return currentWaterFrame;
    }

    public int getCurrentLavaFrame() {
        return currentLavaFrame;
    }

    public Pixmap getWaterFramePixmap(int index) {
        return waterFrames[index];
    }

    public Pixmap getLavaFramePixmap(int index) {
        return lavaFrames[index];
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        disposeFrameArray(waterFrames);
        disposeFrameArray(lavaFrames);
    }

    private static void disposeFrameArray(Pixmap[] frames) {
        for (int i = 0; i < frames.length; i++) {
            if (frames[i] != null) {
                frames[i].dispose();
                frames[i] = null;
            }
        }
    }
}
