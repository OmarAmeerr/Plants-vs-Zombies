package com.pvz.view;

import com.pvz.model.core.GameConstants;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class CreditsView {

    private record CreditSection(String heading, List<String> lines) {}

    // Edit these entries with your team members' names and roles
    private static final List<CreditSection> CREDIT_SECTIONS = List.of(
            new CreditSection("DEVELOPMENT TEAM", List.of(
                    "Omar Ameer",
                    "Israa Mohamed",
                    "Tarek Mohamed",
                    "Ibrahim Mohamed",
                    "Ali Elmaghraby"
            )),
            new CreditSection("SPECIAL THANKS & TECHNOLOGY", List.of(
                    "Built with Java & JavaFX",
                    "Thank you for playing and defending your lawn!"
            ))
    );

    private final Runnable onClose;
    private final String pvzFontFamily;

    public CreditsView(Runnable onClose) {
        this.onClose = onClose;
        this.pvzFontFamily = resolvePvzFontFamily();
    }

    public Parent createView() {
        StackPane backdrop = new StackPane();
        backdrop.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        backdrop.setStyle("-fx-background-color: rgba(0, 0, 0, 0.74);");
        backdrop.setOnMouseClicked(e -> {
            if (e.getTarget() == backdrop) {
                SoundManager.playSfx("points");
                if (onClose != null) onClose.run();
            }
        });

        VBox plaque = new VBox(14);
        plaque.setMaxWidth(640);
        plaque.setMaxHeight(510);
        plaque.setAlignment(Pos.TOP_CENTER);
        plaque.setPadding(new Insets(22, 30, 22, 30));
        plaque.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #6b3f1d, #3f220d);" +
                "-fx-border-color: #241104; -fx-border-width: 5;" +
                "-fx-background-radius: 18; -fx-border-radius: 18;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.85), 24, 0.4, 0, 8);"
        );

        Label title = new Label("CREDITS");
        title.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 34));
        title.setTextFill(Color.web("#fef08a"));
        title.setEffect(createOutlineShadow());

        Label subtitle = new Label("PLANTS VS. ZOMBIES — JAVA EDITION");
        subtitle.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 13));
        subtitle.setTextFill(Color.web("#fed7aa"));

        // Parchment inner card with scrolling support
        VBox creditsContent = new VBox(16);
        creditsContent.setAlignment(Pos.TOP_CENTER);
        creditsContent.setPadding(new Insets(18, 22, 18, 22));
        creditsContent.setStyle("-fx-background-color: transparent;");

        for (CreditSection section : CREDIT_SECTIONS) {
            VBox block = new VBox(5);
            block.setAlignment(Pos.CENTER);

            Label heading = new Label(section.heading());
            heading.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 19));
            heading.setTextFill(Color.web("#78350f"));

            block.getChildren().add(heading);

            for (String line : section.lines()) {
                Label item = new Label(line);
                item.setFont(Font.font("Trebuchet MS", FontWeight.BOLD, 14));
                item.setTextFill(Color.web("#451a03"));
                item.setWrapText(true);
                item.setTextAlignment(TextAlignment.CENTER);
                block.getChildren().add(item);
            }
            creditsContent.getChildren().add(block);
        }

        ScrollPane scrollPane = new ScrollPane(creditsContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(310);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle(
                "-fx-background: #fef3c7;" +
                "-fx-background-color: linear-gradient(to bottom, #fef3c7, #f3deb0);" +
                "-fx-border-color: #78350f; -fx-border-width: 3;" +
                "-fx-background-radius: 12; -fx-border-radius: 12;"
        );

        StackPane backBtn = new StackPane();
        backBtn.setPrefSize(210, 46);
        backBtn.setMaxWidth(210);
        backBtn.setCursor(Cursor.HAND);
        String baseStyle = "-fx-background-color: linear-gradient(to bottom, #65a30d, #365314);" +
                "-fx-border-color: #1a2e05; -fx-border-width: 3;" +
                "-fx-background-radius: 10; -fx-border-radius: 10;";
        String hoverStyle = "-fx-background-color: linear-gradient(to bottom, #84cc16, #3f6212);" +
                "-fx-border-color: #fef08a; -fx-border-width: 3;" +
                "-fx-background-radius: 10; -fx-border-radius: 10;";
        backBtn.setStyle(baseStyle);

        Label backLbl = new Label("BACK TO MENU");
        backLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 19));
        backLbl.setTextFill(Color.web("#fef08a"));
        backLbl.setEffect(createOutlineShadow());
        backBtn.getChildren().add(backLbl);

        backBtn.setOnMouseEntered(e -> {
            backBtn.setStyle(hoverStyle);
            backBtn.setScaleX(1.03);
            backBtn.setScaleY(1.03);
        });
        backBtn.setOnMouseExited(e -> {
            backBtn.setStyle(baseStyle);
            backBtn.setScaleX(1.0);
            backBtn.setScaleY(1.0);
        });
        backBtn.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            if (onClose != null) onClose.run();
        });

        plaque.getChildren().addAll(title, subtitle, scrollPane, backBtn);
        backdrop.getChildren().add(plaque);

        backdrop.setOpacity(0.0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), backdrop);
        ft.setToValue(1.0);
        ft.play();

        return backdrop;
    }

    private String resolvePvzFontFamily() {
        String[] folders = {"fonts", "data", "images"};
        for (String folderName : folders) {
            File dir = new File(folderName);
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> {
                    String lower = name.toLowerCase(Locale.ROOT);
                    return lower.endsWith(".ttf") || lower.endsWith(".otf");
                });
                if (files != null && files.length > 0) {
                    Font loaded = Font.loadFont(files[0].toURI().toString(), 24);
                    if (loaded != null && loaded.getFamily() != null) {
                        return loaded.getFamily();
                    }
                }
            }
        }
        return "Impact";
    }

    private DropShadow createOutlineShadow() {
        DropShadow ds = new DropShadow();
        ds.setColor(Color.rgb(15, 10, 5, 0.92));
        ds.setRadius(2.2);
        ds.setSpread(0.75);
        ds.setOffsetX(1.2);
        ds.setOffsetY(1.5);
        return ds;
    }
}