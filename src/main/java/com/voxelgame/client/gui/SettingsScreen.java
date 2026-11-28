package com.voxelgame.client.gui;

import com.voxelgame.client.render.ShaderProgram;

public class SettingsScreen extends AudioSettingsMenuScreen {

    private final float[] backButtonBounds = new float[4];

    @Override
    protected String getTitle() {
        return "Settings";
    }

    @Override
    protected float getBackdropAlpha() {
        return 1.0f;
    }

    @Override
    protected int getFooterButtonCount() {
        return 1;
    }

    @Override
    protected void renderFooterButtons(ShaderProgram shader, HudRenderer hud, GuiTextureAtlas atlas,
                                       Vt323FontRenderer font, int screenW, int screenH,
                                       float footerStartY, double mouseX, double mouseY) {
        float bx = (screenW - WIDGET_WIDTH) * 0.5f;
        setBounds(backButtonBounds, bx, footerStartY, WIDGET_WIDTH, WIDGET_HEIGHT);
        drawButton(shader, hud, atlas, font, backButtonBounds, "Back",
                isPointInRect(mouseX, mouseY, backButtonBounds));
    }

    @Override
    protected Action handleFooterClick(float mouseX, float mouseY, int screenW, int screenH,
                                       float footerStartY) {
        float bx = (screenW - WIDGET_WIDTH) * 0.5f;
        setBounds(backButtonBounds, bx, footerStartY, WIDGET_WIDTH, WIDGET_HEIGHT);
        if (isPointInRect(mouseX, mouseY, backButtonBounds)) {
            return Action.BACK_OR_RESUME;
        }
        return Action.NONE;
    }
}
