package com.voxelgame.engine;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.voxelgame.client.render.ResourcePack;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ResourcePackTest {

    private ResourcePackTest() {
    }

    public static void run() {
        GdxNativesLoader.load();
        Path workspace = null;
        try {
            workspace = Files.createTempDirectory("ourcraft-resourcepack-check");
            byte[] stonePng = readBundledStonePng();
            checkDirectoryPack(workspace, stonePng);
            checkZipPack(workspace, stonePng);
            checkInvalidPath(workspace);
        } catch (IOException error) {
            throw new AssertionError("ResourcePackTest không tạo được thư mục tạm: " + error.getMessage(), error);
        } finally {
            ResourcePack.reset();
            deleteRecursively(workspace);
        }
        System.out.println("ResourcePackTest PASSED");
    }

    private static void checkDirectoryPack(Path workspace, byte[] stonePng) throws IOException {
        Path packDir = workspace.resolve("dir-pack");
        Path blockFile = packDir.resolve("assets/minecraft/textures/block/stone.png");
        Files.createDirectories(blockFile.getParent());
        Files.write(blockFile, stonePng);

        require(ResourcePack.use(packDir), "ResourcePack phải nhận pack dạng thư mục");
        require(ResourcePack.active().file("textures/block/stone.png") != null,
                "Pack thư mục phải mở được tệp bất kỳ qua file() cho âm thanh/font");
        require(ResourcePack.active().file("textures/block/khong_ton_tai.png") == null,
                "file() phải trả null khi pack thiếu tệp");
        Pixmap directoryImage = ResourcePack.active().load("textures/stone.png");
        try {
            require(directoryImage != null, "Pack thư mục phải nạp được textures/stone.png qua nhánh block/");
            require(directoryImage.getWidth() == 16 && directoryImage.getHeight() == 16,
                    "Ảnh stone.png trong pack phải giữ kích thước 16x16");
        } finally {
            if (directoryImage != null) {
                directoryImage.dispose();
            }
        }
        require(ResourcePack.active().load("textures/khong_ton_tai.png") == null,
                "Pack thiếu ảnh phải trả null để game dùng tài nguyên đóng gói");
    }

    private static void checkZipPack(Path workspace, byte[] stonePng) throws IOException {
        Path packZip = workspace.resolve("zip-pack.zip");
        try (OutputStream fileOut = Files.newOutputStream(packZip);
             ZipOutputStream zipOut = new ZipOutputStream(fileOut)) {
            zipOut.putNextEntry(new ZipEntry("assets/minecraft/textures/block/stone.png"));
            zipOut.write(stonePng);
            zipOut.closeEntry();
        }

        require(ResourcePack.use(packZip), "ResourcePack phải nhận pack dạng ZIP");
        Pixmap zipImage = ResourcePack.active().load("textures/stone.png");
        try {
            require(zipImage != null, "Pack ZIP phải nạp được textures/stone.png");
            require(zipImage.getWidth() == 16 && zipImage.getHeight() == 16,
                    "Ảnh trong ZIP phải giữ kích thước 16x16");
        } finally {
            if (zipImage != null) {
                zipImage.dispose();
            }
        }
    }

    private static void checkInvalidPath(Path workspace) {
        require(!ResourcePack.use(workspace.resolve("khong-ton-tai")),
                "ResourcePack không được nhận đường dẫn không tồn tại");
        require(!ResourcePack.use(workspace),
                "ResourcePack không được nhận thư mục thiếu assets/minecraft");
    }

    private static byte[] readBundledStonePng() throws IOException {
        try (InputStream input = AssetTest.open("textures/stone.png")) {
            return input.readAllBytes();
        }
    }

    private static void deleteRecursively(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("ResourcePackTest thất bại: " + message);
        }
    }
}
