package com.voxelgame;

import com.voxelgame.engine.Window;

public class Main {

    public static void main(String[] args) {
        Window window = new Window("Voxel Game 3D - Minecraft OOP Edition (Java, LWJGL 3 & OpenGL 3.3)", 1280, 720);
        window.run();
    }
}
