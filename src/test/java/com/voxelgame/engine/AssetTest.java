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

final class AssetTest {

    private AssetTest() {
    }

    static InputStream open(String relativePath) throws IOException {
        String normalized = normalize(relativePath);
        InputStream stream = AssetTest.class.getClassLoader().getResourceAsStream(normalized);
        if (stream != null) {
            return stream;
        }
        Path file = file(normalized);
        if (file != null) {
            return Files.newInputStream(file);
        }
        throw new IOException("Thiếu tài nguyên: " + normalized);
    }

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

    private static String normalize(String relativePath) {
        String clean = relativePath.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean;
    }
}
