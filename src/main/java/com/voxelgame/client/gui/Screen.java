package com.voxelgame.client.gui;

import com.badlogic.gdx.utils.Disposable;

public abstract class Screen implements Disposable {

    protected boolean open = false;

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        onOpen();
    }

    public void close() {
        open = false;
        onClose();
    }

    public void toggle() {
        if (open) {
            close();
        } else {
            open();
        }
    }

    protected void onOpen() {
    }

    protected void onClose() {
    }

    public abstract boolean pausesWorld();

    public boolean handleKeyDown(int keycode) {
        return false;
    }

    public boolean handleMouseClick(float mouseX, float mouseY, int screenW, int screenH,
                                    int button, boolean shiftDown) {
        return false;
    }

    public boolean handleMouseDrag(float mouseX, float mouseY, int screenW, int screenH) {
        return false;
    }

    public void handleMouseRelease(float mouseX, float mouseY, int screenW, int screenH, int button) {
    }

    @Override
    public void dispose() {
        open = false;
    }
}
