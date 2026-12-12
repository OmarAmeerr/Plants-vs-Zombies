package com.pvz.model.user;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class User {
    private static final Map<String, int[]> SESSION_PROGRESS = new ConcurrentHashMap<>();

    private String username;
    private String password;
    private Role role;
    private int currentChapter = 1;
    private int currentStage = 1;

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
        if (username != null) {
            int[] saved = SESSION_PROGRESS.get(username.toLowerCase());
            if (saved != null && saved.length == 2) {
                this.currentChapter = saved[0];
                this.currentStage = saved[1];
            }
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

    public void setProgress(int chapter, int stage) {
        this.currentChapter = Math.max(1, Math.min(2, chapter));
        this.currentStage = Math.max(1, Math.min(5, stage));
        if (username != null) {
            SESSION_PROGRESS.put(username.toLowerCase(), new int[]{this.currentChapter, this.currentStage});
        }
    }

    public void advanceStage() {
        if (currentStage < 5) {
            setProgress(currentChapter, currentStage + 1);
        } else if (currentChapter < 2) {
            setProgress(currentChapter + 1, 1);
        }
    }

    public boolean checkPassword(String input) {
        return password != null && password.equals(input);
    }

    public String toFileLine() {
        return username + "," + password + "," + role.name();
    }
}