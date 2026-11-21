package com.voxelgame.engine;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class AudioManager implements Disposable {

    private float volume = 0.70f;

    private boolean running = false;

    private Music backgroundMusic;

    private FileHandle musicFileHandle;

    public AudioManager() {
        // Tự động tìm kiếm linh hoạt file nhạc "1-08. Minecraft.mp3"
        this.musicFileHandle = findMp3FileHandleFlexible(
                "1-08. Minecraft.mp3",
                "audio/1-08. Minecraft.mp3",
                "music/1-08. Minecraft.mp3",
                "minecraft.mp3",
                "bgm.mp3"
        );

        if (this.musicFileHandle != null) {
            try {
                this.backgroundMusic = Gdx.audio.newMusic(this.musicFileHandle);
                this.backgroundMusic.setLooping(true);
                this.backgroundMusic.setVolume(this.volume);
            } catch (Exception e) {
                System.err.println("[AudioManager] Không thể khởi tạo luồng âm thanh từ file: "
                        + this.musicFileHandle.path() + " - Lỗi: " + e.getMessage());
                this.backgroundMusic = null;
            }
        }
    }

    public void startBackgroundMusic() {
        if (backgroundMusic == null) {
            // Thử quét lại tập tin phòng trường hợp file nhạc vừa được người dùng copy vào
            if (musicFileHandle == null) {
                musicFileHandle = findMp3FileHandleFlexible(
                        "1-08. Minecraft.mp3",
                        "audio/1-08. Minecraft.mp3",
                        "music/1-08. Minecraft.mp3",
                        "minecraft.mp3",
                        "bgm.mp3"
                );
            }
            if (musicFileHandle != null) {
                try {
                    backgroundMusic = Gdx.audio.newMusic(musicFileHandle);
                    backgroundMusic.setLooping(true);
                    backgroundMusic.setVolume(this.volume);
                } catch (Exception e) {
                    System.err.println("[AudioManager] Khởi tạo Music thất bại: " + e.getMessage());
                    backgroundMusic = null;
                }
            }
        }

        if (backgroundMusic == null) {
            System.err.println("[AudioManager] Không tìm thấy file nhạc '.mp3'. "
                    + "Hãy đặt file '1-08. Minecraft.mp3' vào thư mục 'src/main/resources/audio/' hoặc thư mục gốc của project.");
            return;
        }

        if (running && backgroundMusic.isPlaying()) {
            return;
        }

        try {
            backgroundMusic.setLooping(true);
            backgroundMusic.setVolume(this.volume);
            backgroundMusic.play();
            running = true;
            System.out.println("[AudioManager] Bắt đầu phát lặp nhạc nền thành công (Âm lượng: " + getVolumePercent() + "%).");
        } catch (Exception e) {
            System.err.println("[AudioManager] Lỗi khi phát nhạc nền: " + e.getMessage());
        }
    }

    public void setVolume(float newVolume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, newVolume));
        if (backgroundMusic != null) {
            try {
                backgroundMusic.setVolume(this.volume);
            } catch (Exception ignored) {
            }
        }
    }

    public void changeVolume(float delta) {
        setVolume(this.volume + delta);
    }

    public float getVolume() {
        return volume;
    }

    public int getVolumePercent() {
        return Math.round(volume * 100.0f);
    }

    public boolean isPlaying() {
        return backgroundMusic != null && backgroundMusic.isPlaying();
    }

    @Override
    public void dispose() {
        running = false;
        if (backgroundMusic != null) {
            try {
                if (backgroundMusic.isPlaying()) {
                    backgroundMusic.stop();
                }
                backgroundMusic.dispose();
            } catch (Exception ignored) {
            } finally {
                backgroundMusic = null;
            }
        }
    }

    public void cleanup() {
        dispose();
    }

    private FileHandle findMp3FileHandleFlexible(String... candidateNames) {
        String[] baseDirs = {
                "",
                "src/main/resources/",
                "src/main/resources/audio/",
                "audio/",
                "music/"
        };

        for (String name : candidateNames) {
            try {
                FileHandle fh = Gdx.files.internal(name);
                if (fh.exists() && !fh.isDirectory()) {
                    System.out.println("[AudioManager] Đã tìm thấy nhạc nền qua Gdx.files.internal: " + fh.path());
                    return fh;
                }
            } catch (Exception ignored) {
            }

            try {
                String cleanClasspathPath = name.startsWith("/") ? name.substring(1) : name;
                FileHandle fh = Gdx.files.classpath(cleanClasspathPath);
                if (fh.exists() && !fh.isDirectory()) {
                    System.out.println("[AudioManager] Đã tìm thấy nhạc nền qua Gdx.files.classpath: " + fh.path());
                    return fh;
                }
            } catch (Exception ignored) {
            }

            for (String dir : baseDirs) {
                File f = new File(dir + name);
                if (f.exists() && f.isFile()) {
                    System.out.println("[AudioManager] Đã nạp nhạc nền từ ổ cứng: " + f.getPath());
                    return Gdx.files.absolute(f.getAbsolutePath());
                }
            }
        }

        try {
            Path rootDir = Path.of(".");
            if (Files.exists(rootDir)) {
                try (Stream<Path> stream = Files.walk(rootDir, 4)) {
                    Path foundMp3 = stream
                            .filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".mp3"))
                            .findFirst()
                            .orElse(null);

                    if (foundMp3 != null) {
                        System.out.println("[AudioManager] Tự động phát hiện và nạp nhạc nền: " + foundMp3);
                        return Gdx.files.absolute(foundMp3.toAbsolutePath().toString());
                    }
                }
            }
        } catch (IOException ignored) {
        }

        return null;
    }
}
