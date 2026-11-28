package com.voxelgame.client.gui;

import com.voxelgame.client.render.ShaderProgram;

public class PauseScreen extends AudioSettingsMenuScreen {

    private final float[] resumeButtonBounds = new float[4];
    private final float[] backToMenuButtonBounds = new float[4];

    @Override
    protected String getTitle() {
        return "Game Paused";
    }

    @Override
    protected float getBackdropAlpha() {
        return 0.78f;
    }

    @Override
    protected int getFooterButtonCount() {
        return 2;
    }

    private void layoutFooterBounds(int screenW, float footerStartY) {
        float bx = (screenW - WIDGET_WIDTH) * 0.5f;
        setBounds(resumeButtonBounds, bx, footerStartY, WIDGET_WIDTH, WIDGET_HEIGHT);
        setBounds(backToMenuButtonBounds, bx, footerStartY + WIDGET_HEIGHT + WIDGET_GAP,
                WIDGET_WIDTH, WIDGET_HEIGHT);
    }

    @Override
    protected void renderFooterButtons(ShaderProgram shader, HudRenderer hud, GuiTextureAtlas atlas,
                                       Vt323FontRenderer font, int screenW, int screenH,
                                       float footerStartY, double mouseX, double mouseY) {
        layoutFooterBounds(screenW, footerStartY);
        drawButton(shader, hud, atlas, font, resumeButtonBounds, "Resume Game",
                isPointInRect(mouseX, mouseY, resumeButtonBounds));
        drawButton(shader, hud, atlas, font, backToMenuButtonBounds, "Back to Menu",
                isPointInRect(mouseX, mouseY, backToMenuButtonBounds));
    }

    @Override
    protected Action handleFooterClick(float mouseX, float mouseY, int screenW, int screenH,
                                       float footerStartY) {
        layoutFooterBounds(screenW, footerStartY);
        if (isPointInRect(mouseX, mouseY, resumeButtonBounds)) {
            return Action.BACK_OR_RESUME;
        }
        if (isPointInRect(mouseX, mouseY, backToMenuButtonBounds)) {
            return Action.BACK_TO_MAIN_MENU;
        }
        return Action.NONE;
    }

    public boolean isInsideResumeButton(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        float footerStartY = layoutCoreBounds(windowWidth, windowHeight);
        layoutFooterBounds(windowWidth, footerStartY);
        return isPointInRect(mouseX, mouseY, resumeButtonBounds);
    }

    public boolean isInsideVolumeMinus(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return false;
    }

    public boolean isInsideVolumePlus(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        return false;
    }

    public float getSliderVolumeAtCursor(double mouseX, double mouseY, int windowWidth, int windowHeight) {
        layoutCoreBounds(windowWidth, windowHeight);
        return computeSliderRatio(mouseX, mouseY, musicSliderBounds, false);
    }
}
