package com.pvz.model.user;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class FileHandler {
    private final Path filePath;

    public FileHandler(String fileName) {
        this.filePath = Paths.get(fileName);
    }

    public ArrayList<User> loadUsers() {
        ArrayList<User> users = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return users;
        }
        try {
            for (String line : Files.readAllLines(filePath)) {
                User user = parseLine(line);
                if (user != null) {
                    users.add(user);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to read users file: " + e.getMessage());
        }
        return users;
    }

    public void saveUsers(List<User> users) {
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            List<String> lines = users.stream().map(User::toFileLine).toList();
            Files.write(filePath, lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Failed to save users file: " + e.getMessage());
        }
    }

    public User parseLine(String line) {
        if (line == null || line.isBlank()) return null;
        String[] parts = line.trim().split(",");
        if (parts.length != 3) return null;
        try {
            return new User(parts[0].trim(), parts[1].trim(), Role.valueOf(parts[2].trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}