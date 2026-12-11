package com.pvz.model.user;

import java.util.ArrayList;
import java.util.Optional;

public class UserManager {
    private final FileHandler fileHandler;
    private final ArrayList<User> users;

    public UserManager(String fileName) {
        this.fileHandler = new FileHandler(fileName);
        this.users = fileHandler.loadUsers();
        seedDefaultUsersIfEmpty();
    }

    private void seedDefaultUsersIfEmpty() {
        boolean hasAdmin = users.stream().anyMatch(u -> u.getRole() == Role.ADMIN);
        if (!hasAdmin) {
            users.add(new User("admin", "admin123", Role.ADMIN));
            if (users.stream().noneMatch(u -> u.getUsername().equalsIgnoreCase("player"))) {
                users.add(new User("player", "player123", Role.PLAYER));
            }
            fileHandler.saveUsers(users);
        }
    }

    public User login(String username, String password) {
        return findByUsername(username)
                .filter(u -> u.checkPassword(password))
                .orElse(null);
    }

    public boolean register(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) return false;
        if (username.contains(",") || password.contains(",")) return false;
        if (findByUsername(username).isPresent()) return false;

        users.add(new User(username.trim(), password.trim(), Role.PLAYER));
        fileHandler.saveUsers(users);
        return true;
    }

    public boolean updateUser(User requester, String targetUsername, String newUsername, String newPassword, Role newRole) {
        if (requester == null || requester.getRole() != Role.ADMIN) return false;
        Optional<User> targetOpt = findByUsername(targetUsername);
        if (targetOpt.isEmpty()) return false;

        User target = targetOpt.get();
        if (newUsername != null && !newUsername.isBlank() && !newUsername.equalsIgnoreCase(targetUsername)) {
            if (findByUsername(newUsername).isPresent()) return false;
            target.setUsername(newUsername.trim());
        }
        if (newPassword != null && !newPassword.isBlank()) {
            target.setPassword(newPassword.trim());
        }
        if (newRole != null) {
            target.setRole(newRole);
        }
        fileHandler.saveUsers(users);
        return true;
    }

    public boolean deleteUser(User requester, String targetUsername) {
        if (requester == null || requester.getRole() != Role.ADMIN) return false;
        if (requester.getUsername().equalsIgnoreCase(targetUsername)) return false; // Prevent self-delete

        boolean removed = users.removeIf(u -> u.getUsername().equalsIgnoreCase(targetUsername));
        if (removed) {
            fileHandler.saveUsers(users);
        }
        return removed;
    }

    public ArrayList<User> listUsers() {
        return new ArrayList<>(users);
    }

    private Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return users.stream().filter(u -> u.getUsername().equalsIgnoreCase(username.trim())).findFirst();
    }
}