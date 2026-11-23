package com.voxelgame;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public class Main {

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        // Dùng VAO của OpenGL 3.3 cho Mesh để không thiết lập lại thuộc tính đỉnh mỗi lần vẽ chunk
        config.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.GL30, 3, 3);

        // Tiêu đề cửa sổ game hiển thị trên thanh tiêu đề hệ điều hành
        config.setTitle("Voxel Game 3D - Minecraft OOP Edition (Java & libGDX LWJGL3)");

        // Kích thước mặc định 1280 x 720 pixel (tỷ lệ 16:9 chuẩn HD)
        config.setWindowedMode(1280, 720);

        config.useVsync(true);

        config.setBackBufferConfig(8, 8, 8, 8, 24, 0, 0);

        config.setResizable(true);

        new Lwjgl3Application(new VoxelGameApp(), config);
    }
}
