package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.board.LevelConfig;
import com.pvz.model.core.GameConstants;
import com.pvz.model.user.User;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.io.File;
import java.io.FileInputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChapterSelectView {

    private record ChapterMeta(
            int chapterNumber,
            String title,
            String subtitle,
            String enemySummary,
            String mapKey,
            String fallbackHex
    ) {}

    private static final List<ChapterMeta> CHAPTERS = List.of(
            new ChapterMeta(
                    1,
                    "CHAPTER 1",
                    "Front Yard",
                    "Classic Zombies • Coneheads • Bucketheads",
                    "pvz",
                    "#3f6212"
            ),
            new ChapterMeta(
                    2,
                    "CHAPTER 2",
                    "Quarantine Zone",
                    "The Infected • Relentless Clicker Swarms",
                    "pvz_tlou",
                    "#1e293b"
            ),
            new ChapterMeta(
                    3,
                    "CHAPTER 3",
                    "Beyond the Wall",
                    "Winterfell Courtyard • White Walkers",
                    "pvz_got",
                    "#172554"
            )
    );

    private static final double PANEL_WIDTH = 960.0;
    private static final double PANEL_HEIGHT = 575.0;
    private static final double CARD_WIDTH = 296.0;
    private static final double CARD_HEIGHT = 228.0;
    private static final double PHOTO_WIDTH = 280.0;
    private static final double PHOTO_HEIGHT = 158.0; // 16:9 widescreen so artwork is large and un-squished

    private final MainApp app;
    private final User currentUser;
    private final Runnable onClose;
    private final Runnable onProgressUpdated;
    private final String pvzFontFamily;

    private int selectedChapter;
    private int selectedStage;

    private final List<VBox> chapterCardNodes = new ArrayList<>();
    private final List<VBox> stageCardNodes = new ArrayList<>();
    private Label chapterHeaderLabel;
    private Label stageDetailLabel;
    private Label playButtonLabel;

    public ChapterSelectView(MainApp app, User currentUser, Runnable onClose, Runnable onProgressUpdated) {
        this.app = app;
        this.currentUser = currentUser;
        this.onClose = onClose;
        this.onProgressUpdated = onProgressUpdated;
        this.pvzFontFamily = resolvePvzFontFamily();
        this.selectedChapter = (currentUser != null) ? currentUser.getCurrentChapter() : 1;
        this.selectedStage = (currentUser != null) ? currentUser.getCurrentStage() : 1;
    }

    public Parent createView() {
        StackPane backdrop = new StackPane();
        backdrop.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        backdrop.setStyle("-fx-background-color: rgba(0, 0, 0, 0.72);");
        backdrop.setOnMouseClicked(e -> {
            if (e.getTarget() == backdrop) {
                SoundManager.playSfx("points");
                if (onClose != null) onClose.run();
            }
        });

        VBox panel = new VBox(10);
        panel.setMaxWidth(PANEL_WIDTH);
        panel.setMaxHeight(PANEL_HEIGHT);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(14, 20, 14, 20));
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #6b3f1d, #3f220d);" +
                "-fx-border-color: #241104; -fx-border-width: 5;" +
                "-fx-background-radius: 18; -fx-border-radius: 18;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.85), 24, 0.4, 0, 8);"
        );

        // 1. Header Row (Title + Saved Progress Badge)
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("CHAPTER SELECT");
        title.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#fef08a"));
        title.setEffect(createOutlineShadow());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String savedText = (currentUser != null)
                ? "LAST SAVED: DAY " + currentUser.getProgressCode()
                : "LAST SAVED: DAY 1-1";
        Label savedBadge = new Label(savedText);
        savedBadge.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 13));
        savedBadge.setTextFill(Color.web("#dcfce7"));
        savedBadge.setPadding(new Insets(4, 12, 4, 12));
        savedBadge.setStyle(
                "-fx-background-color: rgba(20, 83, 45, 0.85);" +
                "-fx-border-color: #4ade80; -fx-border-width: 1.8;" +
                "-fx-background-radius: 8; -fx-border-radius: 8;"
        );

        headerRow.getChildren().addAll(title, spacer, savedBadge);

        // 2. Three Larger Chapter Cards
        HBox chapterRow = new HBox(14);
        chapterRow.setAlignment(Pos.CENTER);
        chapterCardNodes.clear();

        for (ChapterMeta meta : CHAPTERS) {
            VBox card = buildChapterCard(meta);
            chapterCardNodes.add(card);
            chapterRow.getChildren().add(card);
        }

        // 3. Stage Selector Box (1-1..1-5 / 2-1..2-5 / 3-1..3-5)
        VBox stagesContainer = new VBox(8);
        stagesContainer.setAlignment(Pos.CENTER);
        stagesContainer.setPadding(new Insets(10, 14, 10, 14));
        stagesContainer.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #fef3c7, #f3deb0);" +
                "-fx-border-color: #78350f; -fx-border-width: 3;" +
                "-fx-background-radius: 12; -fx-border-radius: 12;"
        );

        chapterHeaderLabel = new Label();
        chapterHeaderLabel.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 18));
        chapterHeaderLabel.setTextFill(Color.web("#5c3310"));

        HBox stageButtonsRow = new HBox(10);
        stageButtonsRow.setAlignment(Pos.CENTER);
        stageCardNodes.clear();

        for (int s = 1; s <= GameConstants.STAGES_PER_CHAPTER; s++) {
            final int stageNum = s;
            VBox stageBtn = new VBox(3);
            stageBtn.setPrefSize(166, 62);
            stageBtn.setAlignment(Pos.CENTER);
            stageBtn.setPadding(new Insets(5));
            stageBtn.setCursor(Cursor.HAND);

            stageBtn.setOnMouseClicked(e -> {
                SoundManager.playSfx("points");
                selectedStage = stageNum;
                refreshSelectionUi();
                if (e.getClickCount() >= 2) {
                    launchSelectedLevel();
                }
            });

            stageCardNodes.add(stageBtn);
            stageButtonsRow.getChildren().add(stageBtn);
        }

        stageDetailLabel = new Label();
        stageDetailLabel.setFont(Font.font("Trebuchet MS", FontWeight.BOLD, 13));
        stageDetailLabel.setTextFill(Color.web("#451a03"));
        stageDetailLabel.setTextAlignment(TextAlignment.CENTER);
        stageDetailLabel.setWrapText(true);

        stagesContainer.getChildren().addAll(chapterHeaderLabel, stageButtonsRow, stageDetailLabel);

        // 4. Footer Action Buttons
        HBox footerRow = new HBox(16);
        footerRow.setAlignment(Pos.CENTER);
        footerRow.setPadding(new Insets(2, 0, 0, 0));

        StackPane backBtn = createWoodButton("BACK TO MENU", "#6b7280", "#374151", "#e5e7eb", 200, () -> {
            SoundManager.playSfx("points");
            if (onClose != null) onClose.run();
        });

        StackPane playBtn = createWoodButton("PLAY DAY 1-1", "#65a30d", "#365314", "#fef08a", 250, this::launchSelectedLevel);
        playButtonLabel = (Label) playBtn.getChildren().get(0);

        footerRow.getChildren().addAll(backBtn, playBtn);

        panel.getChildren().addAll(headerRow, chapterRow, stagesContainer, footerRow);
        backdrop.getChildren().add(panel);

        refreshSelectionUi();

        backdrop.setOpacity(0.0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), backdrop);
        ft.setToValue(1.0);
        ft.play();

        return backdrop;
    }

    private VBox buildChapterCard(ChapterMeta meta) {
        VBox card = new VBox(5);
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(8));
        card.setCursor(Cursor.HAND);

        StackPane previewBox = new StackPane();
        previewBox.setPrefSize(PHOTO_WIDTH, PHOTO_HEIGHT);
        previewBox.setMaxSize(PHOTO_WIDTH, PHOTO_HEIGHT);

        Rectangle clip = new Rectangle(PHOTO_WIDTH, PHOTO_HEIGHT);
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        previewBox.setClip(clip);

        Image mapImg = loadChapterThumbnail(meta.mapKey());
        if (mapImg != null) {
            ImageView iv = new ImageView(mapImg);
            iv.setSmooth(true);
            iv.setPreserveRatio(true);

            // Cover-fit: fills the 280x158 frame cleanly without stretching or squishing faces/logos
            double imgRatio = mapImg.getWidth() / mapImg.getHeight();
            double boxRatio = PHOTO_WIDTH / PHOTO_HEIGHT;
            if (imgRatio > boxRatio) {
                iv.setFitHeight(PHOTO_HEIGHT);
            } else {
                iv.setFitWidth(PHOTO_WIDTH);
            }
            previewBox.getChildren().add(iv);
        } else {
            Rectangle fallback = new Rectangle(PHOTO_WIDTH, PHOTO_HEIGHT, Color.web(meta.fallbackHex()));
            previewBox.getChildren().add(fallback);
        }

        // Top-left pill badge so the bottom artwork/logos in your image stay completely clear
        Label chapterTag = new Label(meta.title());
        chapterTag.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 14));
        chapterTag.setTextFill(Color.web("#fef08a"));
        chapterTag.setEffect(createOutlineShadow());
        chapterTag.setPadding(new Insets(2, 8, 2, 8));
        chapterTag.setStyle(
                "-fx-background-color: rgba(15, 10, 5, 0.68);" +
                "-fx-background-radius: 6;"
        );
        StackPane.setAlignment(chapterTag, Pos.TOP_LEFT);
        StackPane.setMargin(chapterTag, new Insets(6, 0, 0, 6));
        previewBox.getChildren().add(chapterTag);

        Label subtitleLbl = new Label(meta.subtitle());
        subtitleLbl.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 15));
        subtitleLbl.setTextFill(Color.web("#fffbeb"));
        subtitleLbl.setEffect(createOutlineShadow());

        Label enemyLbl = new Label(meta.enemySummary());
        enemyLbl.setFont(Font.font("Trebuchet MS", FontWeight.NORMAL, 11.5));
        enemyLbl.setTextFill(Color.web("#e7e5e4"));
        enemyLbl.setWrapText(true);
        enemyLbl.setTextAlignment(TextAlignment.CENTER);

        card.getChildren().addAll(previewBox, subtitleLbl, enemyLbl);

        card.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            if (selectedChapter != meta.chapterNumber()) {
                selectedChapter = meta.chapterNumber();
                if (currentUser != null && currentUser.getCurrentChapter() == selectedChapter) {
                    selectedStage = currentUser.getCurrentStage();
                } else {
                    selectedStage = 1;
                }
                refreshSelectionUi();
            }
        });

        return card;
    }

    private void refreshSelectionUi() {
        // 1. Style Chapter Cards
        for (int i = 0; i < CHAPTERS.size(); i++) {
            ChapterMeta meta = CHAPTERS.get(i);
            VBox card = chapterCardNodes.get(i);
            boolean active = (meta.chapterNumber() == selectedChapter);
            if (active) {
                card.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #4d7c0f, #365314);" +
                        "-fx-border-color: #facc15; -fx-border-width: 3;" +
                        "-fx-background-radius: 12; -fx-border-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(250,204,21,0.45), 12, 0.3, 0, 0);"
                );
            } else {
                card.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #4b311d, #2d1b0e);" +
                        "-fx-border-color: #855834; -fx-border-width: 2;" +
                        "-fx-background-radius: 12; -fx-border-radius: 12;"
                );
            }
        }

        ChapterMeta activeMeta = CHAPTERS.get(Math.max(0, Math.min(CHAPTERS.size() - 1, selectedChapter - 1)));
        chapterHeaderLabel.setText(activeMeta.title() + ": " + activeMeta.subtitle().toUpperCase(Locale.ROOT));

        int savedCh = (currentUser != null) ? currentUser.getCurrentChapter() : 1;
        int savedSt = (currentUser != null) ? currentUser.getCurrentStage() : 1;

        // 2. Rebuild & Style the 5 Stage Cards for the selected chapter
        for (int i = 0; i < stageCardNodes.size(); i++) {
            int stageNum = i + 1;
            VBox btn = stageCardNodes.get(i);
            btn.getChildren().clear();

            LevelConfig cfg = LevelConfig.forChapterAndStage(selectedChapter, stageNum);
            boolean isSelected = (stageNum == selectedStage);
            boolean isSavedSpot = (selectedChapter == savedCh && stageNum == savedSt);

            Label codeLbl = new Label("DAY " + cfg.getLevelCode());
            codeLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 16));
            codeLbl.setTextFill(isSelected ? Color.web("#fef08a") : Color.WHITE);
            codeLbl.setEffect(createOutlineShadow());

            String shortTitle = cfg.getName();
            int colonIdx = shortTitle.indexOf(':');
            if (colonIdx >= 0 && colonIdx + 1 < shortTitle.length()) {
                shortTitle = shortTitle.substring(colonIdx + 1).trim();
            }

            Label nameLbl = new Label(isSavedSpot ? "★ " + shortTitle : shortTitle);
            nameLbl.setFont(Font.font("Trebuchet MS", FontWeight.BOLD, 10.5));
            nameLbl.setTextFill(isSavedSpot ? Color.web("#fde047") : Color.web("#e5e7eb"));
            nameLbl.setWrapText(true);
            nameLbl.setTextAlignment(TextAlignment.CENTER);

            btn.getChildren().addAll(codeLbl, nameLbl);

            if (isSelected) {
                btn.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #65a30d, #3f6212);" +
                        "-fx-border-color: #facc15; -fx-border-width: 2.8;" +
                        "-fx-background-radius: 10; -fx-border-radius: 10;"
                );
            } else {
                btn.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #57534e, #292524);" +
                        "-fx-border-color: " + (isSavedSpot ? "#4ade80" : "#a8a29e") + "; -fx-border-width: 2;" +
                        "-fx-background-radius: 10; -fx-border-radius: 10;"
                );
            }
        }

        // 3. Update Selected Stage Info & Play Button
        LevelConfig selectedCfg = LevelConfig.forChapterAndStage(selectedChapter, selectedStage);
        int waveCount = selectedCfg.getWaveSpecs().size();
        stageDetailLabel.setText(
                selectedCfg.getName() + "   •   " +
                waveCount + (waveCount == 1 ? " Wave" : " Waves") + "   •   " +
                selectedCfg.getTotalZombies() + " Zombies"
        );
        playButtonLabel.setText("PLAY DAY " + selectedCfg.getLevelCode());
    }

    private void launchSelectedLevel() {
        SoundManager.playSfx("points");
        if (currentUser != null) {
            currentUser.setProgress(selectedChapter, selectedStage);
        }
        if (onProgressUpdated != null) {
            onProgressUpdated.run();
        }
        app.showGame(currentUser, LevelConfig.forChapterAndStage(selectedChapter, selectedStage));
    }

    private StackPane createWoodButton(String text, String topHex, String bottomHex,
                                       String textHex, double width, Runnable onClick) {
        StackPane btn = new StackPane();
        btn.setPrefSize(width, 42);
        btn.setCursor(Cursor.HAND);
        String baseStyle = "-fx-background-color: linear-gradient(to bottom, " + topHex + ", " + bottomHex + ");" +
                "-fx-border-color: #1c1917; -fx-border-width: 3;" +
                "-fx-background-radius: 10; -fx-border-radius: 10;";
        String hoverStyle = "-fx-background-color: linear-gradient(to bottom, " + topHex + ", " + bottomHex + ");" +
                "-fx-border-color: #fef08a; -fx-border-width: 3;" +
                "-fx-background-radius: 10; -fx-border-radius: 10;";
        btn.setStyle(baseStyle);

        Label lbl = new Label(text);
        lbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 18));
        lbl.setTextFill(Color.web(textHex));
        lbl.setEffect(createOutlineShadow());
        btn.getChildren().add(lbl);

        btn.setOnMouseEntered(e -> {
            btn.setStyle(hoverStyle);
            btn.setScaleX(1.03);
            btn.setScaleY(1.03);
        });
        btn.setOnMouseExited(e -> {
            btn.setStyle(baseStyle);
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });
        btn.setOnMouseClicked(e -> onClick.run());
        return btn;
    }

    private Image loadChapterThumbnail(String mapKey) {
        Image registered = AssetManager.getImage(mapKey);
        if (registered != null && !registered.isError() && registered.getWidth() > 0) {
            return registered;
        }

        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = ChapterSelectView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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

        for (File dir : searchDirs) {
            if (!dir.exists() || !dir.isDirectory()) continue;
            for (String ext : new String[]{".png", ".jpg", ".jpeg"}) {
                File f = new File(dir, mapKey + ext);
                if (f.exists() && f.isFile()) {
                    try (FileInputStream fis = new FileInputStream(f)) {
                        Image img = new Image(fis);
                        if (!img.isError() && img.getWidth() > 0) {
                            return img;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return null;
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