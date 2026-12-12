package com.pvz.view;

import com.pvz.model.plants.PlantType;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SeedCardView extends StackPane {
    // Matches the 832x1187 (0.701) aspect ratio of seed_card.jpeg
    public static final double CARD_WIDTH = 60.0;
    public static final double CARD_HEIGHT = 86.0;

    private static Image cachedCardTemplate;
    private static boolean templateSearched = false;

    private final PlantType plantType;
    private final Label costLabel;
    private final Rectangle dimOverlay;
    private final Rectangle cooldownCurtain;
    private final Rectangle selectionBorder;
    private final ColorAdjust hoverAdjust = new ColorAdjust();

    private boolean selected = false;
    private boolean affordable = true;
    private boolean onCooldown = false;
    private double maxCooldownSeen = 0.0;

    public SeedCardView(PlantType plantType) {
        this.plantType = plantType;

        setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        setMinSize(CARD_WIDTH, CARD_HEIGHT);
        setMaxSize(CARD_WIDTH, CARD_HEIGHT);
        setCursor(Cursor.HAND);

        Rectangle clip = new Rectangle(CARD_WIDTH, CARD_HEIGHT);
        clip.setArcWidth(8);
        clip.setArcHeight(8);
        setClip(clip);

        Pane cardCanvas = new Pane();
        cardCanvas.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        cardCanvas.setMinSize(CARD_WIDTH, CARD_HEIGHT);
        cardCanvas.setMaxSize(CARD_WIDTH, CARD_HEIGHT);

        // 1. Bloom & Doom Seed Co. Packet Background (seed_card.jpeg)
        Image templateImg = getCardTemplateImage();
        if (templateImg != null) {
            ImageView bgView = new ImageView(templateImg);
            bgView.setFitWidth(CARD_WIDTH);
            bgView.setFitHeight(CARD_HEIGHT);
            bgView.setPreserveRatio(false);
            bgView.setSmooth(true);
            cardCanvas.getChildren().add(bgView);
        } else {
            cardCanvas.getChildren().add(buildFallbackTemplate());
        }

        // 2. Plant Sprite centered inside the green hill frame
        double frameX = CARD_WIDTH * 0.06;
        double frameY = CARD_HEIGHT * 0.125;
        double frameW = CARD_WIDTH * 0.88;
        double frameH = CARD_HEIGHT * 0.62;

        StackPane plantSlot = new StackPane();
        plantSlot.setLayoutX(frameX);
        plantSlot.setLayoutY(frameY);
        plantSlot.setPrefSize(frameW, frameH);
        plantSlot.setAlignment(Pos.CENTER);

        Image plantImg = loadPlantImage(plantType);
        if (plantImg != null) {
            ImageView plantView = new ImageView(plantImg);
            double scaleFactor = getCardSpriteScale(plantType);
            plantView.setFitWidth(frameW * scaleFactor);
            plantView.setFitHeight(frameH * scaleFactor);
            plantView.setPreserveRatio(true);
            plantView.setSmooth(true);
            plantView.setEffect(new DropShadow(3, 0, 1.5, Color.rgb(0, 0, 0, 0.35)));
            plantSlot.getChildren().add(plantView);
        } else {
            Circle fallbackPlant = new Circle(14, Color.web("#22c55e"));
            fallbackPlant.setStroke(Color.web("#14532d"));
            fallbackPlant.setStrokeWidth(2);
            plantSlot.getChildren().add(fallbackPlant);
        }
        cardCanvas.getChildren().add(plantSlot);

        // 3. Sun Cost centered in the bottom-left cream box beside the sun icon
        StackPane costBox = new StackPane();
        costBox.setLayoutX(CARD_WIDTH * 0.06);
        costBox.setLayoutY(CARD_HEIGHT * 0.79);
        costBox.setPrefSize(CARD_WIDTH * 0.58, CARD_HEIGHT * 0.17);
        costBox.setAlignment(Pos.CENTER);

        costLabel = new Label(String.valueOf(plantType.getCost()));
        costLabel.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 12.5));
        costLabel.setTextFill(Color.web("#1c1917"));
        costBox.getChildren().add(costLabel);
        cardCanvas.getChildren().add(costBox);

        // 4. Unaffordable / Cooldown Dark Tint Overlay
        dimOverlay = new Rectangle(CARD_WIDTH, CARD_HEIGHT, Color.rgb(12, 14, 18, 0.46));
        dimOverlay.setVisible(false);
        dimOverlay.setMouseTransparent(true);

        // 5. Recharge Cooldown Curtain
        cooldownCurtain = new Rectangle(CARD_WIDTH, 0, Color.rgb(0, 0, 0, 0.52));
        cooldownCurtain.setVisible(false);
        cooldownCurtain.setMouseTransparent(true);

        // 6. Active Selection Highlight Border
        selectionBorder = new Rectangle(1.25, 1.25, CARD_WIDTH - 2.5, CARD_HEIGHT - 2.5);
        selectionBorder.setArcWidth(8);
        selectionBorder.setArcHeight(8);
        selectionBorder.setFill(Color.TRANSPARENT);
        selectionBorder.setStroke(Color.web("#facc15"));
        selectionBorder.setStrokeWidth(2.5);
        selectionBorder.setVisible(false);
        selectionBorder.setMouseTransparent(true);

        cardCanvas.getChildren().addAll(dimOverlay, cooldownCurtain, selectionBorder);
        cardCanvas.setEffect(hoverAdjust);
        getChildren().add(cardCanvas);

        setOnMouseEntered(e -> {
            if (affordable && !onCooldown) {
                hoverAdjust.setBrightness(0.10);
            }
        });
        setOnMouseExited(e -> hoverAdjust.setBrightness(0.0));
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        selectionBorder.setVisible(selected);
        setTranslateY(selected ? -3.0 : 0.0);
        setEffect(selected ? new DropShadow(10, Color.web("#facc15")) : null);
    }

    public boolean isSelected() {
        return selected;
    }

    public void updateState(int sunBalance, double cooldownRemaining) {
        affordable = sunBalance >= plantType.getCost();
        onCooldown = cooldownRemaining > 0.001;

        if (onCooldown) {
            if (cooldownRemaining > maxCooldownSeen) {
                maxCooldownSeen = cooldownRemaining;
            }
            double ratio = (maxCooldownSeen > 0.0)
                    ? Math.max(0.0, Math.min(1.0, cooldownRemaining / maxCooldownSeen))
                    : 0.0;
            cooldownCurtain.setHeight(CARD_HEIGHT * ratio);
            cooldownCurtain.setVisible(true);
        } else {
            maxCooldownSeen = 0.0;
            cooldownCurtain.setHeight(0.0);
            cooldownCurtain.setVisible(false);
        }

        dimOverlay.setVisible(!affordable || onCooldown);
        costLabel.setTextFill(affordable ? Color.web("#1c1917") : Color.web("#dc2626"));

        if ((!affordable || onCooldown) && selected) {
            setSelected(false);
        }
    }

    private double getCardSpriteScale(PlantType type) {
        String name = type.name().toUpperCase(Locale.ROOT);
        if (name.contains("WALLNUT")) return 0.78;
        if (name.contains("CHERRY")) return 0.84;
        if (name.contains("PEASHOOTER")) return 0.82;
        return 0.84;
    }

    private Pane buildFallbackTemplate() {
        Pane p = new Pane();
        Rectangle outer = new Rectangle(0, 0, CARD_WIDTH, CARD_HEIGHT);
        outer.setFill(Color.web("#f6f2e4"));
        outer.setStroke(Color.web("#3f6212"));
        outer.setStrokeWidth(2);

        Label brand = new Label("BLOOM & DOOM");
        brand.setLayoutX(3);
        brand.setLayoutY(1);
        brand.setFont(Font.font("Impact", FontWeight.BOLD, 7.0));
        brand.setTextFill(Color.web("#14532d"));

        Rectangle artBox = new Rectangle(4, 11, CARD_WIDTH - 8, CARD_HEIGHT * 0.62);
        artBox.setArcWidth(6);
        artBox.setArcHeight(6);
        artBox.setFill(Color.web("#bde4a8"));
        artBox.setStroke(Color.web("#4d8b31"));
        artBox.setStrokeWidth(2);

        Rectangle costPill = new Rectangle(3.5, CARD_HEIGHT * 0.79, CARD_WIDTH * 0.58, CARD_HEIGHT * 0.17);
        costPill.setArcWidth(5);
        costPill.setArcHeight(5);
        costPill.setFill(Color.web("#f8f5ec"));
        costPill.setStroke(Color.web("#78716c"));
        costPill.setStrokeWidth(1.2);

        double cx = CARD_WIDTH * 0.81;
        double cy = CARD_HEIGHT * 0.875;
        Polygon rays = new Polygon();
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0;
            double r = (i % 2 == 0) ? 10.0 : 6.4;
            rays.getPoints().addAll(cx + Math.cos(angle) * r, cy + Math.sin(angle) * r);
        }
        rays.setFill(Color.web("#facc15"));
        rays.setStroke(Color.web("#713f12"));
        rays.setStrokeWidth(1.0);

        Circle core = new Circle(cx, cy, 5.0, Color.web("#fef08a"));

        p.getChildren().addAll(outer, brand, artBox, costPill, rays, core);
        return p;
    }

    private static Image getCardTemplateImage() {
        if (templateSearched) {
            return cachedCardTemplate;
        }
        templateSearched = true;

        String[] assetKeys = {"seed_card", "seed_card.jpeg", "seed_packet", "card"};
        for (String key : assetKeys) {
            Image img = AssetManager.getImage(key);
            if (img != null && !img.isError() && img.getWidth() > 0) {
                cachedCardTemplate = img;
                return cachedCardTemplate;
            }
        }

        // Check both classpath root (NetBeans source package folder) and /images/
        String[] resourcePaths = {
                "/seed_card.jpeg", "/seed_card.jpg", "/seed_card.png",
                "/images/seed_card.jpeg", "/images/seed_card.jpg", "/images/seed_card.png"
        };
        for (String res : resourcePaths) {
            try (InputStream is = SeedCardView.class.getResourceAsStream(res)) {
                if (is != null) {
                    Image img = new Image(is);
                    if (!img.isError() && img.getWidth() > 0) {
                        cachedCardTemplate = img;
                        return cachedCardTemplate;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = SeedCardView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            File cursor = new File(codeUri);
            for (int i = 0; i < 4 && cursor != null; i++) {
                File imgDir = new File(cursor, "images");
                if (imgDir.exists() && imgDir.isDirectory() && !searchDirs.contains(imgDir)) {
                    searchDirs.add(imgDir);
                }
                cursor = cursor.getParentFile();
            }
        } catch (Exception ignored) {
        }
        searchDirs.add(new File("images"));
        searchDirs.add(new File("src/images"));
        searchDirs.add(new File("src/main/resources/images"));

        String[] fileNames = {"seed_card.jpeg", "seed_card.jpg", "seed_card.png"};
        for (File dir : searchDirs) {
            if (dir == null || !dir.exists() || !dir.isDirectory()) continue;
            for (String fileName : fileNames) {
                File f = new File(dir, fileName);
                if (!f.exists()) continue;
                try (FileInputStream fis = new FileInputStream(f)) {
                    Image img = new Image(fis);
                    if (!img.isError() && img.getWidth() > 0) {
                        cachedCardTemplate = img;
                        return cachedCardTemplate;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private static Image loadPlantImage(PlantType type) {
        String key = type.name().toLowerCase(Locale.ROOT);
        Image img = AssetManager.getImage(key);
        if (img != null && !img.isError() && img.getWidth() > 0) {
            return img;
        }

        String[] exts = {".gif", ".png", ".jpg", ".jpeg"};
        for (String ext : exts) {
            try (InputStream is = SeedCardView.class.getResourceAsStream("/" + key + ext)) {
                if (is != null) {
                    Image loaded = new Image(is);
                    if (!loaded.isError() && loaded.getWidth() > 0) {
                        return loaded;
                    }
                }
            } catch (Exception ignored) {
            }

            File f = new File("images/" + key + ext);
            if (f.exists()) {
                try (FileInputStream fis = new FileInputStream(f)) {
                    Image loaded = new Image(fis);
                    if (!loaded.isError() && loaded.getWidth() > 0) {
                        return loaded;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }
}