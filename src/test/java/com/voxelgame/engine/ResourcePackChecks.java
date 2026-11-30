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

/**
 * Kiểm thử hồi quy cho {@link ResourcePack}: xác nhận đọc được ảnh từ pack dạng thư mục
 * và dạng ZIP, ánh xạ đúng {@code textures/<tên>.png → assets/minecraft/textures/block/},
 * và trả {@code null} (để game dùng tài nguyên đóng gói) khi pack thiếu ảnh.
 *
 * <p>Chạy headless trên CPU: chỉ cần native của libGDX để giải mã PNG, không cần OpenGL.</p>
 */
public final class ResourcePackChecks {

    /** Ngăn khởi tạo: lớp chỉ chứa hàm kiểm thử. */
    private ResourcePackChecks() {
    }

    /** Chạy toàn bộ kiểm tra của bộ này. */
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
            throw new AssertionError("ResourcePackChecks không tạo được thư mục tạm: " + error.getMessage(), error);
        } finally {
            ResourcePack.reset();
            deleteRecursively(workspace);
        }
        System.out.println("ResourcePackChecks PASSED");
    }

    /** Pack dạng thư mục: ảnh khối phải tìm thấy qua nhánh textures/block/. */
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

    /** Pack dạng ZIP: cùng hành vi và cùng ánh xạ đường dẫn. */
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

    /** Đường dẫn không tồn tại hoặc không có assets/minecraft phải bị từ chối. */
    private static void checkInvalidPath(Path workspace) {
        require(!ResourcePack.use(workspace.resolve("khong-ton-tai")),
                "ResourcePack không được nhận đường dẫn không tồn tại");
        require(!ResourcePack.use(workspace),
                "ResourcePack không được nhận thư mục thiếu assets/minecraft");
    }

    /** Đọc PNG stone.png từ resource pack của repo để làm dữ liệu kiểm thử. */
    private static byte[] readBundledStonePng() throws IOException {
        try (InputStream input = AssetChecks.open("textures/stone.png")) {
            return input.readAllBytes();
        }
    }

    /** Xoá đệ quy thư mục tạm; bỏ qua lỗi để không che lỗi kiểm thử chính. */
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

    /** Ném lỗi kiểm thử với thông điệp tiếng Việt. */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("ResourcePackChecks thất bại: " + message);
        }
    }
}
