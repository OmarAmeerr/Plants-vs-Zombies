package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.user.Role;
import com.pvz.model.user.User;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.File;

public class LoadingView {
    private static final double WIDTH = 1024.0;
    private static final double HEIGHT = 640.0;

    private final MainApp app;
    private boolean started = false;

    public LoadingView(MainApp app) {
        this.app = app;
    }

    public Parent createView() {
        StackPane root = new StackPane();
        root.setPrefSize(WIDTH, HEIGHT);

        Pane canvas = new Pane();
        canvas.setPrefSize(WIDTH, HEIGHT);

        // 1. Full-screen loading artwork (supports .jpg or .png in images/)
        Image splashImg = loadSplashImage();
        if (splashImg != null) {
            ImageView bgView = new ImageView(splashImg);
            bgView.setFitWidth(WIDTH);
            bgView.setFitHeight(HEIGHT);
            bgView.setPreserveRatio(false);
            canvas.getChildren().add(bgView);
        } else {
            Rectangle fallback = new Rectangle(WIDTH, HEIGHT, Color.web("#1e3a8a"));
            canvas.getChildren().add(fallback);
        }

        // 2. Interactive hotspot aligned directly over the "CLICK TO START!" dirt sign
        // 2. Interactive hotspot aligned tightly to the brown "CLICK TO START!" dirt box
        Region startHotspot = new Region();
        startHotspot.setLayoutX(313);
        startHotspot.setLayoutY(578);
        startHotspot.setPrefSize(400, 35);
        startHotspot.setCursor(Cursor.HAND);
        startHotspot.setStyle(
                "-fx-background-color: rgba(254, 240, 138, 0.10);" +
                "-fx-border-color: rgba(254, 240, 138, 0.45);" +
                "-fx-border-width: 2;" +
                "-fx-background-radius: 4;" +
                "-fx-border-radius: 4;"
        );

        // Subtle pulse so the "CLICK TO START!" sign feels alive
        FadeTransition pulse = new FadeTransition(Duration.seconds(0.95), startHotspot);
        pulse.setFromValue(0.25);
        pulse.setToValue(0.85);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();

        DropShadow hoverGlow = new DropShadow(18, Color.web("#fde047"));
        startHotspot.setOnMouseEntered(e -> {
            pulse.pause();
            startHotspot.setOpacity(1.0);
            startHotspot.setStyle(
                    "-fx-background-color: rgba(254, 240, 138, 0.22);" +
                    "-fx-border-color: #fde047;" +
                    "-fx-border-width: 2.5;" +
                    "-fx-background-radius: 10;" +
                    "-fx-border-radius: 10;"
            );
            startHotspot.setEffect(hoverGlow);
        });

        startHotspot.setOnMouseExited(e -> {
            startHotspot.setEffect(null);
            startHotspot.setStyle(
                    "-fx-background-color: rgba(254, 240, 138, 0.10);" +
                    "-fx-border-color: rgba(254, 240, 138, 0.45);" +
                    "-fx-border-width: 2;" +
                    "-fx-background-radius: 10;" +
                    "-fx-border-radius: 10;"
            );
            pulse.play();
        });

        startHotspot.setOnMouseClicked(e -> enterGame());

        // Also allow pressing Enter or Space to start
        root.setFocusTraversable(true);
        root.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                enterGame();
            }
        });

        canvas.getChildren().add(startHotspot);
        root.getChildren().add(canvas);
        return root;
    }

    private void enterGame() {
        if (started) return;
        started = true;
        SoundManager.playSfx("points");

        // Opens the Sign-In gravestone screen first.
        // If you ever want to skip Sign-In and go straight to the Main Menu, replace this line with:
        // app.showMenu(new User("Player", "", Role.PLAYER));
        app.showLogin();
    }

    private Image loadSplashImage() {
        Image img = AssetManager.getImage("loadingScreen");
        if (img != null) return img;
        img = AssetManager.getImage("loading_screen");
        if (img != null) return img;

        String[] candidates = {
                "images/loadingScreen.jpg",
                "images/loadingScreen.png",
                "images/loading_screen.jpg",
                "images/loading_screen.png"
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists()) {
                return new Image(f.toURI().toString());
            }
        }
        return null;
    }
}