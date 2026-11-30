package com.voxelgame.client.render;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Bộ nạp Resource Pack chuẩn Minecraft: đọc ảnh PNG từ một thư mục hoặc tệp ZIP có
 * cấu trúc {@code assets/minecraft/textures/...} và cho phép ghi đè mọi texture của game
 * mà không cần build lại.
 *
 * <p>Thứ tự tìm pack khi khởi động:</p>
 * <ol>
 *     <li>System property {@code -Dourcraft.resourcepack=<đường dẫn>}</li>
 *     <li>Biến môi trường {@code OURCRAFT_RESOURCEPACK}</li>
 *     <li>Thư mục {@code resourcepacks/} cạnh thư mục chạy hoặc cạnh tệp JAR (chọn pack
 *     đầu tiên theo thứ tự tên)</li>
 * </ol>
 *
 * <p>Không có pack nào thì mọi phương thức trả {@code null} và game dùng tài nguyên đóng
 * gói sẵn như cũ, nên tính năng này không làm thay đổi hành vi mặc định.</p>
 *
 * <p>Ánh xạ đường dẫn: đầu vào của game là {@code textures/stone.png} hoặc
 * {@code textures/item/beef.png}; lớp này tự thử thêm tiền tố {@code assets/minecraft/}
 * và nhánh {@code textures/block/} để khớp bố cục pack Minecraft 1.21.</p>
 */
public final class ResourcePack {

    /** Tên property và biến môi trường dùng để chỉ định pack thủ công. */
    private static final String PROPERTY = "ourcraft.resourcepack";
    private static final String ENVIRONMENT = "OURCRAFT_RESOURCEPACK";

    /** Gốc tài nguyên bên trong một resource pack chuẩn. */
    private static final String ASSET_ROOT = "assets/minecraft/";

    /** Pack đang hoạt động, {@code null} nếu không có pack nào. */
    private static ResourcePack active;
    private static boolean resolved;

    /** Thư mục pack (nếu pack là thư mục) hoặc {@code null}. */
    private final Path directory;
    /** Tệp ZIP pack (nếu pack là tệp nén) hoặc {@code null}. */
    private final Path archive;
    /** Nhãn hiển thị trong log. */
    private final String label;
    /** Bảng tên entry của tệp ZIP, dựng lười ở lần đọc đầu tiên. */
    private Map<String, ZipEntry> zipEntries;

    /** Khởi tạo pack từ đúng một nguồn (thư mục hoặc ZIP). */
    private ResourcePack(Path directory, Path archive, String label) {
        this.directory = directory;
        this.archive = archive;
        this.label = label;
    }

    /**
     * Trả về pack đang hoạt động, hoặc {@code null} nếu không có.
     * Kết quả được tính một lần cho toàn bộ tiến trình.
     */
    public static synchronized ResourcePack active() {
        if (!resolved) {
            active = discover();
            resolved = true;
            if (active != null) {
                System.out.println("[ResourcePack] Đang dùng pack: " + active.label);
            }
        }
        return active;
    }

    /**
     * Ghi đè pack đang hoạt động bằng một đường dẫn cụ thể (dùng cho kiểm thử hoặc
     * chọn pack từ màn hình cài đặt sau này).
     *
     * @param path thư mục hoặc tệp ZIP của pack
     * @return {@code true} nếu đường dẫn hợp lệ và đã được chọn
     */
    public static synchronized boolean use(Path path) {
        ResourcePack pack = fromPath(path);
        if (pack == null) {
            return false;
        }
        active = pack;
        resolved = true;
        System.out.println("[ResourcePack] Đang dùng pack: " + pack.label);
        return true;
    }

    /** Xoá lựa chọn hiện tại để lần gọi sau tự dò lại (dùng cho kiểm thử). */
    public static synchronized void reset() {
        active = null;
        resolved = false;
    }

    /** Nhãn mô tả nguồn pack, dùng cho log và màn hình cài đặt. */
    public String label() {
        return label;
    }

    /**
     * Đọc một texture từ pack theo đường dẫn tương đối của game.
     *
     * @param relativePath ví dụ {@code textures/stone.png}, {@code textures/item/beef.png},
     *                     {@code textures/gui/container/inventory.png}
     * @return {@link Pixmap} do người gọi giải phóng, hoặc {@code null} nếu pack không có ảnh
     */
    public Pixmap load(String relativePath) {
        if (relativePath == null) {
            return null;
        }
        String clean = normalize(relativePath);
        if (clean.isEmpty()) {
            return null;
        }

        if (clean.startsWith("assets/")) {
            return readPixmap(clean);
        }

        Pixmap direct = readPixmap(ASSET_ROOT + clean);
        if (direct != null) {
            return direct;
        }
        // Ảnh khối trong pack Minecraft nằm ở textures/block/, còn game gọi textures/<tên>.png.
        if (clean.startsWith("textures/") && clean.indexOf('/', "textures/".length()) < 0) {
            String fileName = clean.substring("textures/".length());
            return readPixmap(ASSET_ROOT + "textures/block/" + fileName);
        }
        return null;
    }

    /**
     * Mở một tệp bất kỳ trong pack (âm thanh, font, dữ liệu nhị phân) dưới dạng
     * {@link FileHandle} để OpenAL hoặc FreeType đọc trực tiếp từ đĩa.
     *
     * <p>Chỉ pack dạng thư mục mới hỗ trợ phương thức này; pack ZIP trả {@code null} vì
     * OpenAL/FreeType cần đường dẫn tệp thật. Người gọi nên quay về classpath khi nhận
     * {@code null}.</p>
     *
     * @param relativePath đường dẫn tương đối của game, ví dụ {@code audio/music/calm1.ogg}
     *                     hoặc {@code fonts/VT323-Regular.ttf}
     * @return tệp đã tồn tại trong pack, hoặc {@code null} nếu thiếu
     */
    public FileHandle file(String relativePath) {
        if (directory == null || relativePath == null) {
            return null;
        }
        String clean = normalize(relativePath);
        if (clean.isEmpty()) {
            return null;
        }
        if (!clean.startsWith("assets/")) {
            clean = ASSET_ROOT + clean;
        }
        Path target = directory.resolve(clean);
        if (!Files.isRegularFile(target)) {
            return null;
        }
        return new FileHandle(target.toFile());
    }

    /** Chuẩn hoá đường dẫn tương đối: đổi {@code \\} thành {@code /} và bỏ dấu {@code /} đầu. */
    private static String normalize(String relativePath) {
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean;
    }

    /** Đọc byte của một entry rồi giải mã thành {@link Pixmap}. */
    private Pixmap readPixmap(String entryPath) {        byte[] bytes = readBytes(entryPath);
        if (bytes == null) {
            return null;
        }
        try {
            return new Pixmap(bytes, 0, bytes.length);
        } catch (RuntimeException error) {
            System.err.println("[ResourcePack] Không giải mã được '" + entryPath + "' trong " + label
                    + ": " + error.getMessage());
            return null;
        }
    }

    /** Đọc byte thô của một entry từ thư mục hoặc tệp ZIP. */
    private byte[] readBytes(String entryPath) {
        if (directory != null) {
            Path file = directory.resolve(entryPath);
            if (!Files.isRegularFile(file)) {
                return null;
            }
            try {
                return Files.readAllBytes(file);
            } catch (IOException error) {
                return null;
            }
        }
        if (archive != null) {
            Map<String, ZipEntry> index = zipEntries();
            ZipEntry entry = index.get(entryPath);
            if (entry == null) {
                return null;
            }
            try (ZipFile zipFile = new ZipFile(archive.toFile())) {
                try (java.io.InputStream input = zipFile.getInputStream(entry)) {
                    return input.readAllBytes();
                }
            } catch (IOException error) {
                return null;
            }
        }
        return null;
    }

    /** Dựng bảng tên entry của tệp ZIP một lần, có đồng bộ cho trường hợp nạp song song. */
    private synchronized Map<String, ZipEntry> zipEntries() {
        if (zipEntries != null) {
            return zipEntries;
        }
        Map<String, ZipEntry> index = new HashMap<>();
        try (ZipFile zipFile = new ZipFile(archive.toFile())) {
            var enumeration = zipFile.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                if (!entry.isDirectory()) {
                    index.put(entry.getName(), entry);
                }
            }
        } catch (IOException error) {
            System.err.println("[ResourcePack] Không đọc được ZIP " + label + ": " + error.getMessage());
        }
        zipEntries = index;
        return zipEntries;
    }

    /** Dò pack theo property, biến môi trường, rồi thư mục {@code resourcepacks/}. */
    private static ResourcePack discover() {
        Path explicit = explicitPath();
        if (explicit != null) {
            ResourcePack pack = fromPath(explicit);
            if (pack != null) {
                return pack;
            }
            System.err.println("[ResourcePack] Đường dẫn pack không hợp lệ: " + explicit);
        }
        for (Path root : candidateRoots()) {
            Path folder = root.resolve("resourcepacks");
            if (!Files.isDirectory(folder)) {
                continue;
            }
            List<Path> found = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
                for (Path entry : stream) {
                    if (isPack(entry)) {
                        found.add(entry);
                    }
                }
            } catch (IOException ignored) {
            }
            found.sort(Comparator.comparing(Path::toString));
            for (Path entry : found) {
                ResourcePack pack = fromPath(entry);
                if (pack != null) {
                    return pack;
                }
            }
        }
        return null;
    }

    /** Đọc đường dẫn pack do người dùng chỉ định qua property hoặc biến môi trường. */
    private static Path explicitPath() {
        String value = System.getProperty(PROPERTY);
        if (value == null || value.isBlank()) {
            value = System.getenv(ENVIRONMENT);
        }
        return (value == null || value.isBlank()) ? null : Paths.get(value);
    }

    /** Các thư mục gốc có thể chứa {@code resourcepacks/}: thư mục chạy và cạnh tệp JAR. */
    private static List<Path> candidateRoots() {
        List<Path> roots = new ArrayList<>();
        roots.add(Paths.get(".").toAbsolutePath().normalize());
        try {
            Path location = Paths.get(ResourcePack.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path parent = Files.isDirectory(location) ? location : location.getParent();
            if (parent != null) {
                roots.add(parent.toAbsolutePath().normalize());
            }
        } catch (Exception ignored) {
        }
        return roots;
    }

    /** Kiểm tra một đường dẫn có phải resource pack dùng được hay không. */
    private static boolean isPack(Path path) {
        if (Files.isDirectory(path)) {
            return Files.isDirectory(path.resolve(ASSET_ROOT));
        }
        String name = path.getFileName().toString().toLowerCase();
        return Files.isRegularFile(path) && (name.endsWith(".zip") || name.endsWith(".mcpack"));
    }

    /** Tạo đối tượng pack từ đường dẫn, xác nhận có thư mục {@code assets/minecraft/}. */
    private static ResourcePack fromPath(Path path) {
        if (path == null || !Files.exists(path)) {
            return null;
        }
        if (Files.isDirectory(path)) {
            if (!Files.isDirectory(path.resolve(ASSET_ROOT))) {
                return null;
            }
            return new ResourcePack(path, null, path.toAbsolutePath().toString());
        }
        if (!Files.isRegularFile(path)) {
            return null;
        }
        String name = path.getFileName().toString().toLowerCase();
        if (!name.endsWith(".zip") && !name.endsWith(".mcpack")) {
            return null;
        }
        try (ZipFile zipFile = new ZipFile(path.toFile())) {
            boolean hasAssets = zipFile.stream()
                    .map(ZipEntry::getName)
                    .anyMatch(entry -> entry.startsWith(ASSET_ROOT));
            if (!hasAssets) {
                return null;
            }
        } catch (IOException error) {
            System.err.println("[ResourcePack] Không mở được " + path + ": " + error.getMessage());
            return null;
        }
        return new ResourcePack(null, path, path.toAbsolutePath().toString());
    }
}
