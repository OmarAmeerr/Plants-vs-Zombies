package com.pvz.view;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SoundManager {

    private static class SoundData {

        final AudioFormat format;
        final byte[] bytes;

        SoundData(AudioFormat format, byte[] bytes) {
            this.format = format;
            this.bytes = bytes;
        }
    }

    private static final Map<String, SoundData> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_PLAYED = new ConcurrentHashMap<>();

    private static Clip musicClip;
    private static String currentMusicKey;
    private static boolean muted = false;

    private SoundManager() {
    }

    public static void playSfx(String key) {
        if (muted || key == null) {
            return;
        }
        SoundData data = loadSound(key);
        if (data == null) {
            return;
        }

        try {
            Clip clip = AudioSystem.getClip();
            clip.open(data.format, data.bytes, 0, data.bytes.length);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception ignored) {
        }
    }

    public static void playSfxThrottled(String key, long minIntervalMs) {
        long now = System.currentTimeMillis();
        long prev = LAST_PLAYED.getOrDefault(key, 0L);
        if (now - prev >= minIntervalMs) {
            LAST_PLAYED.put(key, now);
            playSfx(key);
        }
    }

    public static void playMusic(String key) {
        stopMusic();
        currentMusicKey = key;
        if (muted || key == null) {
            return;
        }

        SoundData data = loadSound(key);
        if (data == null) {
            return;
        }

        try {
            musicClip = AudioSystem.getClip();
            musicClip.open(data.format, data.bytes, 0, data.bytes.length);
            if (musicClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) musicClip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), -8.0f));
            }
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception ignored) {
            musicClip = null;
        }
    }

    public static void pauseMusic() {
        if (musicClip != null && musicClip.isRunning()) {
            musicClip.stop();
        }
    }

    public static void resumeMusic() {
        if (!muted && musicClip != null && !musicClip.isRunning()) {
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public static void stopMusic() {
        if (musicClip != null) {
            try {
                musicClip.stop();
                musicClip.close();
            } catch (Exception ignored) {
            }
            musicClip = null;
        }
        currentMusicKey = null;
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMute() {
        muted = !muted;
        if (muted) {
            pauseMusic();
        } else if (musicClip != null) {
            resumeMusic();
        } else if (currentMusicKey != null) {
            playMusic(currentMusicKey);
        }
    }

    private static SoundData loadSound(String key) {
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }
        File file = new File("sounds", key + ".wav");
        if (!file.exists() || !file.isFile()) {
            return null;
        }

        try (AudioInputStream raw = AudioSystem.getAudioInputStream(file)) {
            AudioFormat base = raw.getFormat();
            AudioFormat pcm = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    base.getSampleRate(),
                    16,
                    base.getChannels(),
                    base.getChannels() * 2,
                    base.getSampleRate(),
                    false
            );
            try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, raw)) {
                byte[] bytes = decoded.readAllBytes();
                SoundData data = new SoundData(pcm, bytes);
                CACHE.put(key, data);
                return data;
            }
        } catch (Exception ignored) {
            return null;
        }
    }
}
