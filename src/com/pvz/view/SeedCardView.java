package com.pvz.view;

import com.pvz.model.plants.PlantType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

public class SeedCardView extends StackPane {
    private final PlantType plantType;
    private final StackPane frame;
    private final Rectangle cooldownCurtain;
    private final Rectangle unaffordableTint;

    private boolean selected = false;
    private double maxCooldownSeen = 0.0;

    private static final double CARD_W = 58;
    private static final double CARD_H = 76;

    public SeedCardView(PlantType plantType) {
        this.plantType = plantType;

        setPrefSize(CARD_W, CARD_H);
        setMaxSize(CARD_W, CARD_H);
        setMinSize(CARD_W, CARD_H);
        setStyle("-fx-cursor: hand;");

        frame = new StackPane();
        frame.setPrefSize(CARD_W, CARD_H);
        applyBorderStyle(false);

        // Prefer official card artwork (e.g., card_sunflower.png) if present
        Image cardArt = AssetManager.getImage("card_" + plantType.name().toLowerCase());
        if (cardArt != null) {
            ImageView iv = new ImageView(cardArt);
            iv.setFitWidth(CARD_W - 4);
            iv.setFitHeight(CARD_H - 4);
            frame.getChildren().add(iv);
        } else {
            VBox content = new VBox(2);
            content.setAlignment(Pos.CENTER);
            content.setPadding(new Insets(4, 3, 3, 3));

            Image sprite = AssetManager.getImage(plantType.name().toLowerCase());
            if (sprite != null) {
                ImageView iv = new ImageView(sprite);
                iv.setFitWidth(42);
                iv.setFitHeight(42);
                iv.setPreserveRatio(true);
                content.getChildren().add(iv);
            } else {
                Circle c = new Circle(16, getFallbackColor(plantType));
                c.setStroke(Color.rgb(30, 41, 59));
                c.setStrokeWidth(1.5);
                content.getChildren().add(c);
            }

            Label costLabel = new Label(String.valueOf(plantType.getCost()));
            costLabel.setMaxWidth(Double.MAX_VALUE);
            costLabel.setAlignment(Pos.CENTER);
            costLabel.setStyle("-fx-background-color: rgba(255,255,255,0.82); -fx-background-radius: 3;"
                    + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #1c1917;");
            content.getChildren().add(costLabel);
            frame.getChildren().add(content);
        }

        unaffordableTint = new Rectangle(CARD_W, CARD_H, Color.rgb(0, 0, 0, 0.48));
        unaffordableTint.setArcWidth(6);
        unaffordableTint.setArcHeight(6);
        unaffordableTint.setMouseTransparent(true);
        unaffordableTint.setVisible(false);

        cooldownCurtain = new Rectangle(CARD_W, 0, Color.rgb(0, 0, 0, 0.62));
        cooldownCurtain.setMouseTransparent(true);
        StackPane.setAlignment(cooldownCurtain, Pos.TOP_CENTER);

        getChildren().addAll(frame, unaffordableTint, cooldownCurtain);
    }

    public void updateState(int sunBalance, double cooldownRemaining) {
        boolean canAfford = sunBalance >= plantType.getCost();
        boolean onCooldown = cooldownRemaining > 0.0;

        if (onCooldown) {
            maxCooldownSeen = Math.max(maxCooldownSeen, cooldownRemaining);
            double ratio = Math.min(1.0, cooldownRemaining / maxCooldownSeen);
            cooldownCurtain.setHeight(CARD_H * ratio);
        } else {
            maxCooldownSeen = 0.0;
            cooldownCurtain.setHeight(0);
        }

        unaffordableTint.setVisible(!canAfford || onCooldown);

        if ((!canAfford || onCooldown) && selected) {
            setSelected(false);
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        applyBorderStyle(selected);
    }

    public boolean isSelected() {
        return selected;
    }

    private void applyBorderStyle(boolean isSelected) {
        if (isSelected) {
            frame.setStyle("-fx-background-color: linear-gradient(to bottom, #fef08a, #eab308);"
                    + "-fx-border-color: #ffffff; -fx-border-width: 2.5; -fx-background-radius: 5; -fx-border-radius: 5;"
                    + "-fx-effect: dropshadow(gaussian, #facc15, 10, 0.7, 0, 0);");
        } else {
            frame.setStyle("-fx-background-color: linear-gradient(to bottom, #f7ecd5, #d6bc8b);"
                    + "-fx-border-color: #5c3a21; -fx-border-width: 2; -fx-background-radius: 5; -fx-border-radius: 5;");
        }
    }

    private Color getFallbackColor(PlantType type) {
        return switch (type) {
            case SUNFLOWER -> Color.GOLDENROD;
            case PEASHOOTER -> Color.FORESTGREEN;
            case WALLNUT -> Color.SADDLEBROWN;
            case CHERRY_BOMB -> Color.CRIMSON;
        };
    }
}