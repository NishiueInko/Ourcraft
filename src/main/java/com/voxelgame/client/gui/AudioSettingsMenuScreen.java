package com.voxelgame.client.gui;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.render.ShaderProgram;

public abstract class AudioSettingsMenuScreen extends MenuScreen {

    public enum Action {
        NONE,
        OPEN_HOTKEYS,
        OPEN_CREDITS,
        BACK_OR_RESUME,
        BACK_TO_MAIN_MENU
    }

    protected enum DragTarget {
        NONE,
        MUSIC,
        SFX
    }

    private static final String[] MUSIC_LABELS = new String[101];
    private static final String[] SFX_LABELS = new String[101];

    static {
        for (int i = 0; i <= 100; i++) {
            MUSIC_LABELS[i] = "Music: " + i + "%";
            SFX_LABELS[i] = "Sound Effects: " + i + "%";
        }
    }

    protected final float[] musicSliderBounds = new float[4];
    protected final float[] sfxSliderBounds = new float[4];
    protected final float[] hotkeysButtonBounds = new float[4];
    protected final float[] creditsButtonBounds = new float[4];

    protected DragTarget activeDrag = DragTarget.NONE;

    protected abstract String getTitle();

    protected abstract float getBackdropAlpha();

    protected abstract int getFooterButtonCount();

    protected abstract void renderFooterButtons(ShaderProgram shader, HudRenderer hud, GuiTextureAtlas atlas,
                                                Vt323FontRenderer font, int screenW, int screenH,
                                                float footerStartY, double mouseX, double mouseY);

    protected abstract Action handleFooterClick(float mouseX, float mouseY, int screenW, int screenH,
                                                float footerStartY);

    @Override
    protected void onClose() {
        activeDrag = DragTarget.NONE;
    }

    protected float computeTopY(int screenH) {
        float titleAreaH = 54.0f;
        float coreRowsH = 4 * WIDGET_HEIGHT + 3 * WIDGET_GAP;
        float footerGap = 24.0f;
        int footerCount = getFooterButtonCount();
        float footerH = footerCount * WIDGET_HEIGHT + Math.max(0, footerCount - 1) * WIDGET_GAP;
        float totalH = titleAreaH + coreRowsH + footerGap + footerH;
        return Math.max(28.0f, (screenH - totalH) * 0.5f);
    }

    protected float layoutCoreBounds(int screenW, int screenH) {
        float topY = computeTopY(screenH);
        float bx = (screenW - WIDGET_WIDTH) * 0.5f;
        float y = topY + 54.0f;

        setBounds(musicSliderBounds, bx, y, WIDGET_WIDTH, WIDGET_HEIGHT);
        y += WIDGET_HEIGHT + WIDGET_GAP;

        setBounds(sfxSliderBounds, bx, y, WIDGET_WIDTH, WIDGET_HEIGHT);
        y += WIDGET_HEIGHT + WIDGET_GAP;

        setBounds(hotkeysButtonBounds, bx, y, WIDGET_WIDTH, WIDGET_HEIGHT);
        y += WIDGET_HEIGHT + WIDGET_GAP;

        setBounds(creditsButtonBounds, bx, y, WIDGET_WIDTH, WIDGET_HEIGHT);
        y += WIDGET_HEIGHT + 24.0f;

        return y;
    }

    public void render(ShaderProgram shader, HudRenderer hud, GuiTextureAtlas atlas,
                       AudioManager audioManager, int screenW, int screenH,
                       double mouseX, double mouseY) {
        if (shader == null || hud == null) {
            return;
        }
        Vt323FontRenderer font = hud.ensureFont();
        drawBackdrop(shader, hud, screenW, screenH, 0.04f, 0.05f, 0.07f, getBackdropAlpha());

        float topY = computeTopY(screenH);
        float footerStartY = layoutCoreBounds(screenW, screenH);
        float centerX = screenW * 0.5f;

        drawMenuTitle(shader, hud, font, getTitle(), centerX, topY, 36.0f);

        int musicPct = (audioManager != null) ? audioManager.getMusicVolumePercent() : 70;
        float musicRatio = (audioManager != null) ? audioManager.getMusicVolume() : 0.70f;
        boolean hoverMusic = activeDrag == DragTarget.MUSIC
                || isPointInRect(mouseX, mouseY, musicSliderBounds);
        drawSlider(shader, hud, atlas, font, musicSliderBounds,
                MUSIC_LABELS[Math.max(0, Math.min(100, musicPct))], musicRatio, hoverMusic);

        int sfxPct = (audioManager != null) ? audioManager.getSfxVolumePercent() : 70;
        float sfxRatio = (audioManager != null) ? audioManager.getSfxVolume() : 0.70f;
        boolean hoverSfx = activeDrag == DragTarget.SFX
                || isPointInRect(mouseX, mouseY, sfxSliderBounds);
        drawSlider(shader, hud, atlas, font, sfxSliderBounds,
                SFX_LABELS[Math.max(0, Math.min(100, sfxPct))], sfxRatio, hoverSfx);

        drawButton(shader, hud, atlas, font, hotkeysButtonBounds, "Hotkeys",
                isPointInRect(mouseX, mouseY, hotkeysButtonBounds));
        drawButton(shader, hud, atlas, font, creditsButtonBounds, "Credits",
                isPointInRect(mouseX, mouseY, creditsButtonBounds));

        renderFooterButtons(shader, hud, atlas, font, screenW, screenH, footerStartY, mouseX, mouseY);
    }

    public Action handleMouseDown(float mouseX, float mouseY, int screenW, int screenH,
                                  AudioManager audioManager) {
        float footerStartY = layoutCoreBounds(screenW, screenH);

        float musicRatio = computeSliderRatio(mouseX, mouseY, musicSliderBounds, false);
        if (musicRatio >= 0.0f) {
            activeDrag = DragTarget.MUSIC;
            if (audioManager != null) {
                audioManager.setMusicVolume(musicRatio);
            }
            return Action.NONE;
        }

        float sfxRatio = computeSliderRatio(mouseX, mouseY, sfxSliderBounds, false);
        if (sfxRatio >= 0.0f) {
            activeDrag = DragTarget.SFX;
            if (audioManager != null) {
                audioManager.setSfxVolume(sfxRatio);
            }
            return Action.NONE;
        }

        if (isPointInRect(mouseX, mouseY, hotkeysButtonBounds)) {
            playClick(audioManager);
            return Action.OPEN_HOTKEYS;
        }
        if (isPointInRect(mouseX, mouseY, creditsButtonBounds)) {
            playClick(audioManager);
            return Action.OPEN_CREDITS;
        }

        Action footerAction = handleFooterClick(mouseX, mouseY, screenW, screenH, footerStartY);
        if (footerAction != Action.NONE) {
            playClick(audioManager);
        }
        return footerAction;
    }

    public boolean handleMouseDrag(float mouseX, float mouseY, int screenW, int screenH,
                                   AudioManager audioManager) {
        if (activeDrag == DragTarget.NONE || audioManager == null) {
            return false;
        }
        layoutCoreBounds(screenW, screenH);
        if (activeDrag == DragTarget.MUSIC) {
            float ratio = computeSliderRatio(mouseX, mouseY, musicSliderBounds, true);
            if (ratio >= 0.0f) {
                audioManager.setMusicVolume(ratio);
            }
            return true;
        }
        if (activeDrag == DragTarget.SFX) {
            float ratio = computeSliderRatio(mouseX, mouseY, sfxSliderBounds, true);
            if (ratio >= 0.0f) {
                audioManager.setSfxVolume(ratio);
            }
            return true;
        }
        return false;
    }

    public void handleMouseUp(AudioManager audioManager) {
        if (activeDrag == DragTarget.SFX && audioManager != null) {
            audioManager.playEffect(AudioManager.Effect.CLICK, 0.40f);
        }
        activeDrag = DragTarget.NONE;
    }

    protected static void playClick(AudioManager audioManager) {
        if (audioManager != null) {
            audioManager.playEffect(AudioManager.Effect.CLICK, 0.36f);
        }
    }
}
