package com.pvz.view;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SoundManager {
    private static MediaPlayer musicPlayer;
    private static double musicVolume = 0.75;
    private static double sfxVolume = 0.85;
    private static boolean muted = false;

    private static final Map<String, AudioClip> sfxCache = new HashMap<>();
    private static final Map<String, Long> lastPlayedMs = new HashMap<>();
    private static final Set<String> missingSfx = new HashSet<>();

    public static void playMusic(String trackName) {
        stopMusic();
        File file = resolveAudioFile(trackName);
        if (file == null) {
            System.err.println("[SoundManager] Music file not found in sounds/: " + trackName);
            return;
        }

        try {
            Media media = new Media(file.toURI().toString());
            musicPlayer = new MediaPlayer(media);
            musicPlayer.setCycleCount(MediaPlayer.INDEFINITE);
            musicPlayer.setVolume(muted ? 0.0 : musicVolume);
            musicPlayer.setOnError(() ->
                    System.err.println("[SoundManager] Playback error: " + musicPlayer.getError()));
            musicPlayer.play();
        } catch (Exception e) {
            System.err.println("[SoundManager] Failed to play music '" + trackName + "': " + e.getMessage());
        }
    }

    public static void pauseMusic() {
        if (musicPlayer != null) {
            musicPlayer.pause();
        }
    }

    public static void resumeMusic() {
        if (musicPlayer != null && !muted && musicVolume > 0.01) {
            musicPlayer.play();
        }
    }

    public static void stopMusic() {
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
        }
    }

    public static void setMusicVolume(double volume) {
        musicVolume = Math.max(0.0, Math.min(1.0, volume));
        if (musicPlayer != null) {
            musicPlayer.setVolume(muted ? 0.0 : musicVolume);
        }
    }

    public static double getMusicVolume() {
        return musicVolume;
    }

    public static void setSfxVolume(double volume) {
        sfxVolume = Math.max(0.0, Math.min(1.0, volume));
    }

    public static double getSfxVolume() {
        return sfxVolume;
    }

    public static void playSfx(String sfxName) {
        playSfx(sfxName, 1.0);
    }

    public static void playSfx(String sfxName, double volumeScale) {
        if (muted || sfxVolume <= 0.01 || missingSfx.contains(sfxName)) {
            return;
        }

        AudioClip clip = loadAudioClip(sfxName);
        if (clip != null) {
            clip.play(Math.max(0.0, Math.min(1.0, sfxVolume * volumeScale)));
        }
    }

    public static void playSfxThrottled(String sfxName, long minIntervalMs) {
        playSfxThrottled(sfxName, minIntervalMs, 1.0);
    }

    public static void playSfxThrottled(String sfxName, long minIntervalMs, double volumeScale) {
        long now = System.currentTimeMillis();
        long prev = lastPlayedMs.getOrDefault(sfxName, 0L);
        if (now - prev < minIntervalMs) {
            return;
        }
        lastPlayedMs.put(sfxName, now);
        playSfx(sfxName, volumeScale);
    }

    public static void playSound(String sfxName) {
        playSfx(sfxName);
    }

    public static void playSound(String sfxName, double volumeScale) {
        playSfx(sfxName, volumeScale);
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMute() {
        setMuted(!muted);
    }

    public static void setMuted(boolean mute) {
        muted = mute;
        if (musicPlayer != null) {
            musicPlayer.setVolume(muted ? 0.0 : musicVolume);
        }
    }

    private static AudioClip loadAudioClip(String sfxName) {
        AudioClip clip = sfxCache.get(sfxName);
        if (clip != null) return clip;

        File file = resolveAudioFile(sfxName);
        if (file == null) {
            missingSfx.add(sfxName);
            return null;
        }
        try {
            clip = new AudioClip(file.toURI().toString());
            sfxCache.put(sfxName, clip);
            return clip;
        } catch (Exception e) {
            missingSfx.add(sfxName);
            return null;
        }
    }

    private static File resolveAudioFile(String name) {
        if (name == null || name.isBlank()) return null;

        List<String> candidates = new ArrayList<>();
        candidates.add(name);
        if ("grasswalk".equalsIgnoreCase(name)) {
            candidates.add("level 1 soundtrack");
        } else if ("mainmenu".equalsIgnoreCase(name)) {
            candidates.add("main menu soundtrack");
        } else if ("zombies_coming".equalsIgnoreCase(name)) {
            candidates.add("the zombies are coming");
            candidates.add("zombies are coming");
            candidates.add("zombies arrive");
            candidates.add("awooga");
        } else if ("plant".equalsIgnoreCase(name)) {
            candidates.add("plant placed");
            candidates.add("place plant");
            candidates.add("planting");
            candidates.add("plant_sound");
        } else if ("pause".equalsIgnoreCase(name)) {
            candidates.add("menu");
            candidates.add("menu_open");
            candidates.add("menu open");
            candidates.add("open menu");
        } else if ("clicker".equalsIgnoreCase(name)) {
            candidates.add("clicker_sound");
            candidates.add("clicker sound");
            candidates.add("the-last-of-us-clicker-sound-dlive-[AudioTrimmer.com]");
            candidates.add("the last of us clicker sound");
        }
        else if ("cherrybomb".equalsIgnoreCase(name)) {
            candidates.add("cherry_bomb");
            candidates.add("cherry bomb");
            candidates.add("explosion");
            candidates.add("boom");
        }

        String[] folders = {"sounds/", "audio/", ""};
        String[] exts = {".mp3", ".wav", ".m4a", ".aac", ".mp4"};

        for (String candidate : candidates) {
            for (String folder : folders) {
                File direct = new File(folder + candidate);
                if (direct.exists() && direct.isFile()) return direct;

                for (String ext : exts) {
                    File f = new File(folder + candidate + ext);
                    if (f.exists() && f.isFile()) return f;
                }
            }
        }
        return null;
    }
}