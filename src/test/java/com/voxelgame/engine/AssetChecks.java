package com.voxelgame.engine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Trợ giúp đọc tài nguyên cho các ca kiểm thử hồi quy.
 *
 * <p>Thứ tự tìm: classpath của bộ test trước (nếu có), sau đó tới các resource pack
 * trong thư mục {@code resourcepacks/<tên-pack>/assets/minecraft/} của repo. Nhờ vậy
 * kiểm thử vẫn đọc được texture/âm thanh dù asset không còn nằm trong
 * {@code src/main/resources}.</p>
 */
final class AssetChecks {

    /** Ngăn khởi tạo: lớp chỉ chứa hàm tiện ích tĩnh. */
    private AssetChecks() {
    }

    /**
     * Mở một tài nguyên theo đường dẫn tương đối của game.
     *
     * @param relativePath ví dụ {@code textures/stone.png}, {@code audio/music/calm1.ogg}
     * @return luồng đọc tệp, người gọi phải đóng
     * @throws IOException nếu cả classpath lẫn resource pack đều thiếu tệp
     */
    static InputStream open(String relativePath) throws IOException {
        String normalized = normalize(relativePath);
        InputStream stream = AssetChecks.class.getClassLoader().getResourceAsStream(normalized);
        if (stream != null) {
            return stream;
        }
        Path file = file(normalized);
        if (file != null) {
            return Files.newInputStream(file);
        }
        throw new IOException("Thiếu tài nguyên: " + normalized);
    }

    /**
     * Tìm tệp tài nguyên trong các pack của repo.
     *
     * @param relativePath đường dẫn tương đối tính từ {@code assets/minecraft/}
     * @return tệp tồn tại, hoặc {@code null} nếu không pack nào chứa tệp này
     */
    static Path file(String relativePath) {
        Path root = Paths.get("resourcepacks");
        if (!Files.isDirectory(root)) {
            return null;
        }
        List<Path> packs = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path pack : stream) {
                if (Files.isDirectory(pack.resolve("assets/minecraft"))) {
                    packs.add(pack);
                }
            }
        } catch (IOException error) {
            return null;
        }
        packs.sort(Comparator.comparing(Path::toString));
        for (Path pack : packs) {
            Path candidate = pack.resolve("assets/minecraft").resolve(relativePath);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /** Chuẩn hoá đường dẫn: đổi {@code \\} thành {@code /} và bỏ dấu {@code /} ở đầu. */
    private static String normalize(String relativePath) {
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean;
    }
}
