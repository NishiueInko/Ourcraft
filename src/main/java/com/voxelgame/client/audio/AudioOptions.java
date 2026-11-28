package com.voxelgame.client.audio;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public final class AudioOptions {

    public static final float DEFAULT_VOLUME = 0.70f;

    private static final String KEY_MUSIC_VOLUME = "musicVolume";
    private static final String KEY_SFX_VOLUME = "sfxVolume";

    private final Path filePath;

    private float musicVolume = DEFAULT_VOLUME;

    private float sfxVolume = DEFAULT_VOLUME;

    public AudioOptions() {
        this(Paths.get("options.properties"));
    }

    public AudioOptions(Path filePath) {
        this.filePath = filePath;
        load();
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float value) {
        this.musicVolume = clampVolume(value);
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float value) {
        this.sfxVolume = clampVolume(value);
    }

    public void load() {
        if (filePath == null || !Files.isRegularFile(filePath)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(filePath)) {
            props.load(in);
            musicVolume = parseVolume(props.getProperty(KEY_MUSIC_VOLUME), DEFAULT_VOLUME);
            sfxVolume = parseVolume(props.getProperty(KEY_SFX_VOLUME), DEFAULT_VOLUME);
        } catch (IOException ignored) {
            musicVolume = DEFAULT_VOLUME;
            sfxVolume = DEFAULT_VOLUME;
        }
    }

    public void save() {
        if (filePath == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty(KEY_MUSIC_VOLUME, Float.toString(musicVolume));
        props.setProperty(KEY_SFX_VOLUME, Float.toString(sfxVolume));
        try (OutputStream out = Files.newOutputStream(filePath)) {
            props.store(out, "OurCraft Audio Settings");
        } catch (IOException ignored) {
            // Bỏ qua an toàn nếu thư mục chỉ đọc hoặc đang chạy kiểm thử hạn chế ghi đĩa
        }
    }

    private static float clampVolume(float value) {
        if (!Float.isFinite(value)) {
            return DEFAULT_VOLUME;
        }
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static float parseVolume(String raw, float fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return clampVolume(Float.parseFloat(raw.trim()));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
