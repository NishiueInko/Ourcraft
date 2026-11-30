package com.voxelgame.client.audio;

import com.voxelgame.client.render.ResourcePack;
import com.voxelgame.world.level.block.Block;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import java.util.concurrent.ThreadLocalRandom;

public class AudioManager implements Disposable {

    private static final String[] TRACKS = {
            "calm1.ogg", "calm3.ogg", "hal3.ogg", "piano2.ogg", "piano3.ogg"
    };

    private static final long TRACK_GAP_NANOS = 3_000_000_000L;

    private static final long RAIN_RETRY_NANOS = 200_000_000L;

    private static final float ENTITY_HIT_RANGE = 16.0f;

    private static final String MUSIC_ROOT = "audio/music/";
    private static final String SFX_ROOT = "audio/sfx/";

    public enum Effect {
        DIG_GRASS("dig/grass", 4), DIG_GRAVEL("dig/gravel", 4), DIG_SAND("dig/sand", 4),
        DIG_SNOW("dig/snow", 4), DIG_STONE("dig/stone", 4), DIG_WOOD("dig/wood", 4),
        STEP_GRASS("step/grass", 6), STEP_GRAVEL("step/gravel", 4), STEP_SAND("step/sand", 5),
        STEP_SNOW("step/snow", 4), STEP_STONE("step/stone", 6), STEP_WOOD("step/wood", 6),
        GLASS_BREAK("random/glass", 3), PICKUP("random/pop"), CLICK("random/click"),
        CACTUS_HURT("damage/hit", 3), SWIM("liquid/swim", 18),
        WATER_ENTER("liquid/splash", "liquid/splash2"), DIVE("ambient/underwater/enter", 3),
        SURFACE("ambient/underwater/exit", 3), WATER_NEARBY("liquid/water"),
        LAVA_NEARBY("liquid/lava"), LAVA_POP("liquid/lavapop"),

        FIZZ("random/fizz"),

        BOW_SHOOT("mob/shared/bow_shoot"), THROW("random/bow"),
        SPEAR_CHARGE("mob/shared/spear_charge"),
        EAT("random/eat", 3), BURP("random/burp"), DRINK("random/drink"),
        GOAT_HORN("item/goat_horn/call0"),

        ENTITY_HIT("damage/hit", 3);

        private final String[] paths;

        Effect(String... paths) {
            this.paths = paths;
        }

        Effect(String prefix, int count) {
            paths = new String[count];
            for (int i = 0; i < count; i++) {
                paths[i] = prefix + (i + 1);
            }
        }
    }

    private enum Material {
        GRASS(Effect.DIG_GRASS, Effect.STEP_GRASS),
        GRAVEL(Effect.DIG_GRAVEL, Effect.STEP_GRAVEL),
        SAND(Effect.DIG_SAND, Effect.STEP_SAND),
        SNOW(Effect.DIG_SNOW, Effect.STEP_SNOW),
        STONE(Effect.DIG_STONE, Effect.STEP_STONE),
        WOOD(Effect.DIG_WOOD, Effect.STEP_WOOD),
        ICE(Effect.DIG_STONE, Effect.STEP_STONE);

        private final Effect dig;
        private final Effect step;

        Material(Effect dig, Effect step) {
            this.dig = dig;
            this.step = step;
        }
    }

    private final Sound[][] sounds = new Sound[Effect.values().length][];
    private final MobSoundBank mobSounds;
    private final FileHandle[] trackFiles = new FileHandle[TRACKS.length];
    private final int[] trackOrder = new int[TRACKS.length];

    private float listenerX;
    private float listenerY;
    private float listenerZ;
    private boolean mobListenerReady;

    private Music backgroundMusic;
    private Music underwaterAmbience;
    private Music rainAmbience;
    private float rainGain;
    private boolean rainPlaying;
    private boolean rainPaused;
    private long rainRetryAt;

    private int nextTrack = TRACKS.length;
    private int lastTrack = -1;
    private long trackDeadline;

    private boolean running;
    private boolean waitingForTrack;
    private boolean underwaterPlaying;
    private boolean disposed;

    private final AudioOptions audioOptions;

    private float musicVolume;

    private float sfxVolume;

    public AudioManager() {
        this.audioOptions = new AudioOptions();
        this.musicVolume = audioOptions.getMusicVolume();
        this.sfxVolume = audioOptions.getSfxVolume();
        for (int i = 0; i < TRACKS.length; i++) {
            trackFiles[i] = findAsset(MUSIC_ROOT + TRACKS[i]);
        }
        for (Effect effect : Effect.values()) {
            Sound[] variants = new Sound[effect.paths.length];
            sounds[effect.ordinal()] = variants;
            for (int i = 0; i < variants.length; i++) {
                FileHandle file = findAsset(SFX_ROOT + effect.paths[i] + ".ogg");
                if (file != null) {
                    try {
                        variants[i] = Gdx.audio.newSound(file);
                    } catch (RuntimeException error) {
                        logLoadError(file, error);
                    }
                }
            }
        }
        FileHandle rainFile = findAsset("audio/weather/rain.wav");
        if (rainFile != null) {
            try {
                rainAmbience = Gdx.audio.newMusic(rainFile);
                rainAmbience.setLooping(true);
                rainAmbience.setVolume(0f);
            } catch (RuntimeException error) {
                logLoadError(rainFile, error);
                if (rainAmbience != null) {
                    rainAmbience.dispose();
                    rainAmbience = null;
                }
            }
        }
        FileHandle underwater = findAsset(SFX_ROOT + "ambient/underwater/underwater_ambience.ogg");
        if (underwater != null) {
            try {
                underwaterAmbience = Gdx.audio.newMusic(underwater);
                underwaterAmbience.setLooping(true);
                underwaterAmbience.setVolume(0.18f * sfxVolume);
            } catch (RuntimeException error) {
                logLoadError(underwater, error);
                if (underwaterAmbience != null) {
                    underwaterAmbience.dispose();
                    underwaterAmbience = null;
                }
            }
        }
        mobSounds = new MobSoundBank();
    }

    static FileHandle findAsset(String path) {
        ResourcePack pack = ResourcePack.active();
        if (pack != null) {
            FileHandle fromPack = pack.file(path);
            if (fromPack != null) {
                return fromPack;
            }
        }
        FileHandle file = Gdx.files.classpath(path);
        return file.exists() ? file : null;
    }

    static void logLoadError(FileHandle file, RuntimeException error) {
        System.err.println("[AudioManager] Không mở được " + file.path() + " - " + error.getMessage());
    }

    public void startBackgroundMusic() {
        if (!running && !disposed) {
            running = true;
            playNextTrack();
        }
    }

    public void update() {
        if (waitingForTrack && System.nanoTime() - trackDeadline >= 0L) {
            waitingForTrack = false;
            playNextTrack();
        }
        if (!rainPlaying && !rainPaused && rainGain > 0f) {
            syncRainPlayback();
        }
    }

    private void shuffleTracks() {
        for (int i = 0; i < trackOrder.length; i++) {
            trackOrder[i] = i;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = trackOrder.length - 1; i > 0; i--) {
            swapTracks(i, random.nextInt(i + 1));
        }
        if (trackOrder[0] == lastTrack) {
            swapTracks(0, random.nextInt(1, trackOrder.length));
        }
        nextTrack = 0;
    }

    private void swapTracks(int first, int second) {
        int previous = trackOrder[first];
        trackOrder[first] = trackOrder[second];
        trackOrder[second] = previous;
    }

    private void playNextTrack() {
        disposeCurrentTrack();
        int maxAttempts = trackOrder.length - nextTrack + trackOrder.length;
        for (int attempts = 0; attempts < maxAttempts; attempts++) {
            if (nextTrack == trackOrder.length) {
                shuffleTracks();
            }
            int track = trackOrder[nextTrack++];
            FileHandle file = trackFiles[track];
            if (file == null) {
                continue;
            }
            try {
                backgroundMusic = Gdx.audio.newMusic(file);
                backgroundMusic.setLooping(false);
                backgroundMusic.setVolume(musicVolume);
                backgroundMusic.setOnCompletionListener(this::onTrackComplete);
                backgroundMusic.play();
                lastTrack = track;
                return;
            } catch (RuntimeException error) {
                logLoadError(file, error);
                disposeCurrentTrack();
                trackFiles[track] = null;
            }
        }
        running = false;
    }

    private void onTrackComplete(Music track) {
        if (running && track == backgroundMusic) {
            trackDeadline = System.nanoTime() + TRACK_GAP_NANOS;
            waitingForTrack = true;
        }
    }

    private void disposeCurrentTrack() {
        if (backgroundMusic != null) {
            backgroundMusic.setOnCompletionListener(null);
            backgroundMusic.dispose();
            backgroundMusic = null;
        }
    }

    public void setMusicVolume(float newVolume) {
        musicVolume = Math.max(0f, Math.min(1f, newVolume));
        if (backgroundMusic != null) {
            backgroundMusic.setVolume(musicVolume);
        }
        audioOptions.setMusicVolume(musicVolume);
        audioOptions.save();
    }

    public void setSfxVolume(float newVolume) {
        sfxVolume = Math.max(0f, Math.min(1f, newVolume));
        if (rainAmbience != null) {
            rainAmbience.setVolume(sfxVolume * rainGain);
        }
        if (underwaterAmbience != null) {
            underwaterAmbience.setVolume(0.18f * sfxVolume);
        }
        audioOptions.setSfxVolume(sfxVolume);
        audioOptions.save();
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public int getMusicVolumePercent() {
        return Math.round(musicVolume * 100f);
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public int getSfxVolumePercent() {
        return Math.round(sfxVolume * 100f);
    }

    public void setVolume(float newVolume) {
        setMusicVolume(newVolume);
    }

    public void setRainGain(float gain) {
        if (rainGain != gain) {
            rainGain = gain;
            if (rainAmbience != null) {
                rainAmbience.setVolume(sfxVolume * rainGain);
            }
            syncRainPlayback();
        }
    }

    public void setRainPaused(boolean paused) {
        rainPaused = paused;
        syncRainPlayback();
    }

    private void syncRainPlayback() {
        boolean shouldPlay = !rainPaused && rainGain > 0f;
        if (rainAmbience != null && shouldPlay != rainPlaying) {
            if (shouldPlay) {
                long now = System.nanoTime();
                if (rainRetryAt != 0L && now - rainRetryAt < 0L) {
                    return;
                }
                rainAmbience.play();
                rainPlaying = rainAmbience.isPlaying();
                rainRetryAt = rainPlaying ? 0L : now + RAIN_RETRY_NANOS;
            } else {
                rainAmbience.pause();
                rainPlaying = false;
            }
        }
    }

    public void changeVolume(float delta) {
        setMusicVolume(musicVolume + delta);
    }

    public float getVolume() {
        return musicVolume;
    }

    public int getVolumePercent() {
        return getMusicVolumePercent();
    }

    public boolean isPlaying() {
        return backgroundMusic != null && backgroundMusic.isPlaying();
    }

    private static Material materialOf(Block block) {
        if (block == Block.DIRT || block == Block.GRAVEL) {
            return Material.GRAVEL;
        }
        if (block == Block.SAND) {
            return Material.SAND;
        }
        if (block == Block.SNOW_LAYER || block == Block.SNOW_BLOCK) {
            return Material.SNOW;
        }
        if (block == Block.OAK_LOG || block == Block.SPRUCE_LOG || block == Block.CHEST) {
            return Material.WOOD;
        }
        if (block == Block.ICE) {
            return Material.ICE;
        }
        if (block == Block.STONE || block == Block.BEDROCK || block == Block.SANDSTONE) {
            return Material.STONE;
        }
        return Material.GRASS;
    }

    public void playMining(Block block) {
        playEffect(materialOf(block).step, 0.19f);
    }

    public void playBreak(Block block, float gain) {
        Material material = materialOf(block);
        playEffect(material == Material.ICE ? Effect.GLASS_BREAK : material.dig, 0.65f * gain);
    }

    public void playPlace(Block block) {
        playSample(materialOf(block).dig, 0.58f, 0.8f);
    }

    public void playStep(Block block, boolean sneaking) {
        playEffect(materialOf(block).step, sneaking ? 0.10f : 0.28f);
    }

    public void playMobStep(Block ground, float x, float y, float z) {
        if (!mobListenerReady || ground == Block.AIR || ground.isLiquid()) {
            return;
        }
        float dx = x - listenerX;
        float dy = y - listenerY;
        float dz = z - listenerZ;
        float gain = mobGain(dx * dx + dy * dy + dz * dz, MobSoundEvent.STEP.defaultRange());
        playSample(materialOf(ground).step, 0.15f * gain, 1f);
    }

    public void playLanding(Block block, float gain) {
        playEffect(materialOf(block).step, 0.51f * gain);
    }

    public void playEffect(Effect effect, float gain) {
        playSample(effect, gain, 1f);
    }

    public void setMobListener(float x, float y, float z) {
        listenerX = x;
        listenerY = y;
        listenerZ = z;
        mobListenerReady = true;
    }

    public void playMobSound(String mobId, MobSoundEvent event, float x, float y, float z,
                             float maxRange, float pitchMultiplier) {
        if (disposed || !mobListenerReady || event == null) {
            return;
        }
        float dx = x - listenerX;
        float dy = y - listenerY;
        float dz = z - listenerZ;
        float range = maxRange > 0f ? maxRange : event.defaultRange();
        float gain = mobGain(dx * dx + dy * dy + dz * dz, range);
        if (gain <= 0f) {
            return;
        }
        float finalGain = gain * sfxVolume;
        if (finalGain <= 0f) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Sound sound = mobSounds.choose(mobId, event, random);
        if (sound != null) {
            sound.play(finalGain, mobPitch(pitchMultiplier, random.nextFloat()), 0f);
        }
    }

    public void playEntityHit(float x, float y, float z) {
        if (disposed || !mobListenerReady) {
            return;
        }
        float dx = x - listenerX;
        float dy = y - listenerY;
        float dz = z - listenerZ;
        float gain = mobGain(dx * dx + dy * dy + dz * dz, ENTITY_HIT_RANGE);
        if (gain > 0f) {
            playSample(Effect.ENTITY_HIT, 0.55f * gain, 1.0f);
        }
    }

    public static float mobGain(float distanceSquared, float maxRange) {
        if (!(distanceSquared >= 0f && distanceSquared < (double) maxRange * maxRange)
                || !(maxRange > 0f && Float.isFinite(maxRange))) {
            return 0f;
        }
        return 1f - (float) Math.sqrt(distanceSquared) / maxRange;
    }

    public static float mobPitch(float pitchMultiplier, float randomUnit) {
        float multiplier = pitchMultiplier > 0f && Float.isFinite(pitchMultiplier) ? pitchMultiplier : 1f;
        return Math.max(0.5f, Math.min(2f, multiplier * (0.94f + 0.12f * randomUnit)));
    }

    private void playSample(Effect effect, float gain, float pitch) {
        float finalGain = gain * sfxVolume;
        if (disposed || finalGain <= 0f) {
            return;
        }
        Sound[] variants = sounds[effect.ordinal()];
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int index = random.nextInt(variants.length);
        for (int i = 0; i < variants.length; i++) {
            Sound sample = variants[index];
            if (sample != null) {
                sample.play(finalGain, pitch * (0.94f + 0.12f * random.nextFloat()), 0f);
                return;
            }
            index = (index + 1) % variants.length;
        }
    }

    public void setUnderwater(boolean underwater) {
        if (underwaterAmbience != null && underwater != underwaterPlaying) {
            underwaterPlaying = underwater;
            if (underwater) {
                underwaterAmbience.play();
            } else {
                underwaterAmbience.stop();
            }
        }
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        running = false;
        waitingForTrack = false;
        mobSounds.dispose();
        disposeCurrentTrack();
        if (rainAmbience != null) {
            rainAmbience.dispose();
            rainAmbience = null;
        }
        if (underwaterAmbience != null) {
            underwaterAmbience.dispose();
            underwaterAmbience = null;
        }
        for (Sound[] variants : sounds) {
            for (Sound sound : variants) {
                if (sound != null) {
                    sound.dispose();
                }
            }
        }
    }

    public void cleanup() {
        dispose();
    }
}
