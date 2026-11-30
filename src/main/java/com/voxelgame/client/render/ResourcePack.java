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

public final class ResourcePack {

    private static final String PROPERTY = "ourcraft.resourcepack";
    private static final String ENVIRONMENT = "OURCRAFT_RESOURCEPACK";

    private static final String ASSET_ROOT = "assets/minecraft/";

    private static ResourcePack active;
    private static boolean resolved;

    private final Path directory;

    private final Path archive;

    private final String label;

    private Map<String, ZipEntry> zipEntries;

    private ResourcePack(Path directory, Path archive, String label) {
        this.directory = directory;
        this.archive = archive;
        this.label = label;
    }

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

    public static synchronized void reset() {
        active = null;
        resolved = false;
    }

    public String label() {
        return label;
    }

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
        // Ảnh khối trong pack Minecraft nằm ở textures/block/, còn game gọi textures/<tên>.png
        if (clean.startsWith("textures/") && clean.indexOf('/', "textures/".length()) < 0) {
            String fileName = clean.substring("textures/".length());
            return readPixmap(ASSET_ROOT + "textures/block/" + fileName);
        }
        return null;
    }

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

    private static String normalize(String relativePath) {
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean;
    }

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

    private static Path explicitPath() {
        String value = System.getProperty(PROPERTY);
        if (value == null || value.isBlank()) {
            value = System.getenv(ENVIRONMENT);
        }
        return (value == null || value.isBlank()) ? null : Paths.get(value);
    }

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

    private static boolean isPack(Path path) {
        if (Files.isDirectory(path)) {
            return Files.isDirectory(path.resolve(ASSET_ROOT));
        }
        String name = path.getFileName().toString().toLowerCase();
        return Files.isRegularFile(path) && (name.endsWith(".zip") || name.endsWith(".mcpack"));
    }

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
