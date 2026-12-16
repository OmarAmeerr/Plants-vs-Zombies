package com.pvz.model.user;

import com.pvz.model.core.GameConstants;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class User {
    private static final Map<String, int[]> SAVED_PROGRESS = new ConcurrentHashMap<>();
    private static final Object FILE_LOCK = new Object();

    static {
        loadAllProgress();
    }

    private String username;
    private String password;
    private Role role;
    private int currentChapter = 1;
    private int currentStage = 1;

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
        restoreSavedProgress();
    }

    private void restoreSavedProgress() {
        if (username == null || username.isBlank()) return;
        int[] saved = SAVED_PROGRESS.get(username.toLowerCase(Locale.ROOT));
        if (saved != null && saved.length == 2) {
            this.currentChapter = clampChapter(saved[0]);
            this.currentStage = clampStage(saved[1]);
        }
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public int getCurrentChapter() { return currentChapter; }
    public int getCurrentStage() { return currentStage; }

    public String getProgressCode() {
        return currentChapter + "-" + currentStage;
    }

    public void setProgress(int chapter, int stage) {
        this.currentChapter = clampChapter(chapter);
        this.currentStage = clampStage(stage);
        if (username != null && !username.isBlank()) {
            SAVED_PROGRESS.put(
                    username.toLowerCase(Locale.ROOT),
                    new int[]{this.currentChapter, this.currentStage}
            );
            saveAllProgress();
        }
    }

    public void advanceStage() {
        if (currentStage < GameConstants.STAGES_PER_CHAPTER) {
            setProgress(currentChapter, currentStage + 1);
        } else if (currentChapter < GameConstants.MAX_CHAPTER) {
            setProgress(currentChapter + 1, 1);
        } else {
            setProgress(GameConstants.MAX_CHAPTER, GameConstants.STAGES_PER_CHAPTER);
        }
    }

    public boolean checkPassword(String input) {
        return password != null && password.equals(input);
    }

    public String toFileLine() {
        return username + "," + password + "," + role.name();
    }

    private static int clampChapter(int chapter) {
        return Math.max(1, Math.min(GameConstants.MAX_CHAPTER, chapter));
    }

    private static int clampStage(int stage) {
        return Math.max(1, Math.min(GameConstants.STAGES_PER_CHAPTER, stage));
    }

    private static void loadAllProgress() {
        synchronized (FILE_LOCK) {
            File file = new File(GameConstants.PROGRESS_FILE);
            if (!file.exists() || !file.isFile()) return;

            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                    String[] parts = trimmed.split(",");
                    if (parts.length != 3) continue;

                    String userKey = parts[0].trim().toLowerCase(Locale.ROOT);
                    if (userKey.isEmpty()) continue;

                    int ch = clampChapter(Integer.parseInt(parts[1].trim()));
                    int st = clampStage(Integer.parseInt(parts[2].trim()));
                    SAVED_PROGRESS.put(userKey, new int[]{ch, st});
                }
            } catch (IOException | NumberFormatException e) {
                System.err.println("[Progress] Could not load " + GameConstants.PROGRESS_FILE + ": " + e.getMessage());
            }
        }
    }

    private static void saveAllProgress() {
        synchronized (FILE_LOCK) {
            File file = new File(GameConstants.PROGRESS_FILE);
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
                for (Map.Entry<String, int[]> entry : SAVED_PROGRESS.entrySet()) {
                    int[] pos = entry.getValue();
                    writer.write(entry.getKey() + "," + pos[0] + "," + pos[1]);
                    writer.newLine();
                }
            } catch (IOException e) {
                System.err.println("[Progress] Could not save " + GameConstants.PROGRESS_FILE + ": " + e.getMessage());
            }
        }
    }
}