package com.pvz;

import com.pvz.model.board.LevelConfig;
import com.pvz.model.core.GameConstants;
import com.pvz.model.user.User;
import com.pvz.model.user.UserManager;
import com.pvz.view.AdminView;
import com.pvz.view.AssetManager;
import com.pvz.view.GameView;
import com.pvz.view.LoadingView;
import com.pvz.view.LoginView;
import com.pvz.view.MenuView;
import com.pvz.view.SoundManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayDeque;

public class MainApp extends Application {
    private Stage primaryStage;
    private GameView activeGameView;
    private UserManager userManager;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.userManager = new UserManager(resolveUserFilePath());

        primaryStage.setTitle("Plants vs. Zombies");
        primaryStage.setResizable(false);
        applyAppIcon(primaryStage);

        primaryStage.setOnCloseRequest(e -> {
            if (activeGameView != null) {
                activeGameView.stopLoop();
            }
            SoundManager.stopMusic();
            Platform.exit();
            System.exit(0);
        });

        showLoading();
        primaryStage.show();
    }

    private String resolveUserFilePath() {
        String[] candidates = {"data/users.txt", "data/users.csv", "data/users.dat", "users.txt"};
        for (String path : candidates) {
            if (new File(path).exists()) {
                return path;
            }
        }
        new File("data").mkdirs();
        return "data/users.txt";
    }

    public void showLoading() {
        if (activeGameView != null) {
            activeGameView.stopLoop();
            activeGameView = null;
        }
        LoadingView loadingView = new LoadingView(this);
        setSceneRoot(loadingView.createView());
    }

    public void showLogin() {
        if (activeGameView != null) {
            activeGameView.stopLoop();
            activeGameView = null;
        }
        SoundManager.stopMusic();
        LoginView loginView = new LoginView(this, userManager);
        setSceneRoot(loginView.createView());
    }

    public void showMenu(User user) {
        if (activeGameView != null) {
            activeGameView.stopLoop();
            activeGameView = null;
        }
        MenuView menuView = new MenuView(this, user);
        setSceneRoot(menuView.createView());
    }

    public void showAdmin(User user) {
        if (activeGameView != null) {
            activeGameView.stopLoop();
            activeGameView = null;
        }
        SoundManager.stopMusic();
        AdminView adminView = new AdminView(this, userManager, user);
        setSceneRoot(adminView.createView());
    }

    public void showGame(User user) {
        showGame(user, LevelConfig.adventureCampaign());
    }

    public void showGame(User user, LevelConfig levelConfig) {
        if (activeGameView != null) {
            activeGameView.stopLoop();
        }
        activeGameView = new GameView(this, user, levelConfig);
        setSceneRoot(activeGameView.createView());
    }

    private void setSceneRoot(javafx.scene.Parent root) {
        if (primaryStage.getScene() == null) {
            Scene scene = new Scene(root, GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
            primaryStage.setScene(scene);
        } else {
            primaryStage.getScene().setRoot(root);
        }
    }

    private void applyAppIcon(Stage stage) {
        Image rawIcon = AssetManager.getImage("pfp");
        if (rawIcon == null) {
            String[] paths = {"images/pfp.jpg", "images/pfp.png", "images/icon.png"};
            for (String p : paths) {
                File f = new File(p);
                if (f.exists()) {
                    rawIcon = new Image(f.toURI().toString());
                    break;
                }
            }
        }
        if (rawIcon != null) {
            stage.getIcons().clear();
            stage.getIcons().add(stripSolidBackground(rawIcon));
        }
    }

    private Image stripSolidBackground(Image src) {
        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        PixelReader reader = src.getPixelReader();
        if (reader == null || w <= 0 || h <= 0) return src;

        Color bg = reader.getColor(0, 0);
        if (bg.getOpacity() < 0.1) return src;

        WritableImage out = new WritableImage(w, h);
        PixelWriter writer = out.getPixelWriter();
        boolean[] visited = new boolean[w * h];
        ArrayDeque<Integer> queue = new ArrayDeque<>();

        for (int x = 0; x < w; x++) {
            queue.add(x);
            queue.add((h - 1) * w + x);
        }
        for (int y = 0; y < h; y++) {
            queue.add(y * w);
            queue.add(y * w + (w - 1));
        }

        while (!queue.isEmpty()) {
            int idx = queue.poll();
            if (visited[idx]) continue;
            visited[idx] = true;

            int px = idx % w;
            int py = idx / w;
            Color c = reader.getColor(px, py);
            boolean matchesBg = Math.abs(c.getRed() - bg.getRed()) < 0.08
                    && Math.abs(c.getGreen() - bg.getGreen()) < 0.08
                    && Math.abs(c.getBlue() - bg.getBlue()) < 0.08;

            if (matchesBg) {
                writer.setColor(px, py, Color.TRANSPARENT);
                if (px > 0 && !visited[idx - 1]) queue.add(idx - 1);
                if (px + 1 < w && !visited[idx + 1]) queue.add(idx + 1);
                if (py > 0 && !visited[idx - w]) queue.add(idx - w);
                if (py + 1 < h && !visited[idx + w]) queue.add(idx + w);
            } else {
                writer.setColor(px, py, c);
            }
        }

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                if (!visited[idx]) {
                    writer.setColor(x, y, reader.getColor(x, y));
                }
            }
        }
        return out;
    }

    public static void main(String[] args) {
        launch(args);
    }
}