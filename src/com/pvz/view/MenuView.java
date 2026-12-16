package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.board.LevelConfig;
import com.pvz.model.core.GameConstants;
import com.pvz.model.user.Role;
import com.pvz.model.user.User;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MenuView {
    private static final double WIDTH = GameConstants.WINDOW_WIDTH;
    private static final double HEIGHT = GameConstants.WINDOW_HEIGHT;

    private final MainApp app;
    private final User currentUser;
    private final String pvzFontFamily;
    private final Font signHandFontSmall;
    private final Font signHandFontLarge;
    private final Font flowerPotFont;

    private StackPane rootStack;
    private Pane mainCanvas;
    private Label toastLabel;
    private PauseTransition toastTimer;

    private Label dayLeftDigit;
    private Label dayRightDigit;
    private Node activeOverlay;

    public MenuView(MainApp app, User currentUser) {
        this.app = app;
        this.currentUser = currentUser;
        this.pvzFontFamily = resolvePvzFontFamily();
        this.signHandFontSmall = loadSignHandFont(12.5);
        this.signHandFontLarge = loadSignHandFont(19.0);
        this.flowerPotFont = loadFlowerPotFont(16.0);
    }

    public Parent createView() {
        rootStack = new StackPane();
        rootStack.setPrefSize(WIDTH, HEIGHT);

        mainCanvas = new Pane();
        mainCanvas.setPrefSize(WIDTH, HEIGHT);

        // 1. Main Menu Artwork (loads images/mm.png first, falls back to existing menu_bg)
        Image bgImg = loadMenuBackground();
        if (bgImg != null) {
            ImageView bgView = new ImageView(bgImg);
            bgView.setFitWidth(WIDTH);
            bgView.setFitHeight(HEIGHT);
            bgView.setPreserveRatio(false);
            mainCanvas.getChildren().add(bgView);
        } else {
            Rectangle fallback = new Rectangle(WIDTH, HEIGHT, Color.web("#365314"));
            mainCanvas.getChildren().add(fallback);
        }

        // 2. Player Name inside the dark brown slot under "WELCOME BACK,"
        String displayName = (currentUser != null && currentUser.getUsername() != null && !currentUser.getUsername().isEmpty())
                ? currentUser.getUsername() + "!"
                : "Player!";
        Label playerNameLabel = new Label(displayName);
        playerNameLabel.setLayoutX(70);
        playerNameLabel.setLayoutY(83);
        playerNameLabel.setPrefSize(295, 30);
        playerNameLabel.setAlignment(Pos.CENTER);
        playerNameLabel.setRotate(-1.0);
        playerNameLabel.setFont(signHandFontLarge);
        playerNameLabel.setTextFill(Color.web("#fffbeb"));
        playerNameLabel.setEffect(createOutlineShadow());
        mainCanvas.getChildren().add(playerNameLabel);

        // 3. Second wooden plank: "iF THiS iS NOT YOU, CLiCK HERE." -> Switch account
        StackPane switchUserPlank = new StackPane();
        switchUserPlank.setLayoutX(56);
        switchUserPlank.setLayoutY(129);
        switchUserPlank.setPrefSize(322, 37);
        switchUserPlank.setRotate(-1.5);
        switchUserPlank.setCursor(Cursor.HAND);

        Label switchUserLabel = new Label("iF THiS iS NOT YOU, CLiCK HERE.");
        switchUserLabel.setFont(signHandFontSmall);
        switchUserLabel.setTextFill(Color.web("#f3ebd3"));
        switchUserLabel.setEffect(createOutlineShadow());
        switchUserPlank.getChildren().add(switchUserLabel);

        switchUserPlank.setOnMouseEntered(e -> switchUserLabel.setTextFill(Color.web("#fde047")));
        switchUserPlank.setOnMouseExited(e -> switchUserLabel.setTextFill(Color.web("#f3ebd3")));
        switchUserPlank.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            app.showLogin();
        });
        mainCanvas.getChildren().add(switchUserPlank);

        // 4. Optional Admin wooden tag (only shown for ADMIN role)
        if (currentUser != null && currentUser.getRole() == Role.ADMIN) {
            StackPane adminTag = new StackPane();
            adminTag.setLayoutX(58);
            adminTag.setLayoutY(186);
            adminTag.setPrefSize(92, 32);
            adminTag.setRotate(-4.0);
            adminTag.setCursor(Cursor.HAND);

            Label adminLbl = new Label("ADMIN");
            adminLbl.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 12));
            adminLbl.setTextFill(Color.web("#93c5fd"));
            adminLbl.setEffect(createOutlineShadow());
            adminTag.getChildren().add(adminLbl);

            adminTag.setOnMouseEntered(e -> adminLbl.setTextFill(Color.WHITE));
            adminTag.setOnMouseExited(e -> adminLbl.setTextFill(Color.web("#93c5fd")));
            adminTag.setOnMouseClicked(e -> {
                SoundManager.playSfx("points");
                app.showAdmin(currentUser);
            });
            mainCanvas.getChildren().add(adminTag);
        }

        // 5. Tombstone Top Arch: "DAY <Chapter> - <Stage>" synced to saved user progress
        dayLeftDigit = new Label("1");
        dayLeftDigit.setLayoutX(732);
        dayLeftDigit.setLayoutY(73);
        dayLeftDigit.setRotate(3.5);
        dayLeftDigit.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 22));
        dayLeftDigit.setTextFill(Color.web("#f3f4f6"));
        dayLeftDigit.setEffect(createOutlineShadow());
        dayLeftDigit.setMouseTransparent(true);

        dayRightDigit = new Label("1");
        dayRightDigit.setLayoutX(763);
        dayRightDigit.setLayoutY(74);
        dayRightDigit.setRotate(3.5);
        dayRightDigit.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 22));
        dayRightDigit.setTextFill(Color.web("#f3f4f6"));
        dayRightDigit.setEffect(createOutlineShadow());
        dayRightDigit.setMouseTransparent(true);

        refreshProgressDisplay();
        mainCanvas.getChildren().addAll(dayLeftDigit, dayRightDigit);

        // 6. Tombstone Slab 1: ADVENTURE (resumes where the user last stopped playing)
        Polygon adventureHotspot = createSlabHotspot(
                new double[]{
                        528.0, 108.0,
                        680.0, 104.0,
                        762.0, 107.0,
                        768.0, 114.0,
                        924.0, 126.0,
                        912.0, 205.0,
                        525.0, 174.0
                },
                Color.rgb(254, 240, 138, 0.16),
                () -> {
                    SoundManager.playSfx("points");
                    app.showGame(currentUser, LevelConfig.forUser(currentUser));
                }
        );

        // 7. Tombstone Slab 2: CHAPTERS (opens Chapter Selection view)
        Polygon chaptersHotspot = createSlabHotspot(
                new double[]{
                        526.0, 185.0,
                        916.0, 225.0,
                        904.0, 300.0,
                        526.0, 259.0
                },
                Color.rgb(254, 240, 138, 0.14),
                () -> {
                    SoundManager.playSfx("points");
                    openChapterSelect();
                }
        );

// 8. Tombstone Slab 4: CREDITS (opens Credits view)
        Polygon creditsHotspot = createSlabHotspot(
                new double[]{
                        539.0, 354.0,
                        870.0, 404.0,
                        854.0, 467.0,
                        544.0, 413.0
                },
                Color.rgb(254, 240, 138, 0.14),
                () -> {
                    SoundManager.playSfx("points");
                    openCredits();
                }
        );

        mainCanvas.getChildren().addAll(adventureHotspot, chaptersHotspot, creditsHotspot);

        // 9. Three Flower Pots at bottom-right -> OPTIONS / HELP / QUiT
        mainCanvas.getChildren().addAll(
                createFlowerPotHotspot("OPTIONS", 713, 512, 104, 58, -6.0, () -> {
                    SoundManager.toggleMute();
                    boolean nowMuted = SoundManager.isMuted();
                    if (nowMuted) {
                        SoundManager.pauseMusic();
                    } else {
                        SoundManager.resumeMusic();
                        SoundManager.playSfx("points");
                    }
                    showWoodenToast(nowMuted ? "Audio Muted" : "Audio Enabled!");
                }),
                createFlowerPotHotspot("HELP", 817, 534, 88, 60, 2.0, () -> {
                    SoundManager.playSfx("points");
                    showHelpOverlay();
                }),
                createFlowerPotHotspot("QUiT", 908, 524, 92, 60, -4.0, () -> {
                    SoundManager.playSfx("shovel");
                    Platform.exit();
                })
        );

        // 10. Floating wooden notification banner
        toastLabel = new Label("");
        toastLabel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #7c4d25, #4e2e14);" +
                "-fx-border-color: #261407; -fx-border-width: 3; -fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-text-fill: #fef08a; -fx-font-family: 'Trebuchet MS'; -fx-font-weight: bold; -fx-font-size: 15px;" +
                "-fx-padding: 10 22 10 22;"
        );
        toastLabel.setEffect(new DropShadow(12, Color.rgb(0, 0, 0, 0.65)));
        toastLabel.setVisible(false);
        toastLabel.setMouseTransparent(true);
        StackPane.setAlignment(toastLabel, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toastLabel, new Insets(0, 0, 24, 0));

        rootStack.getChildren().addAll(mainCanvas, toastLabel);
        SoundManager.playMusic("mainmenu");
        return rootStack;
    }

    private Polygon createSlabHotspot(double[] points, Color hoverFill, Runnable onClick) {
        Polygon poly = new Polygon(points);
        poly.setFill(Color.TRANSPARENT);
        poly.setStroke(Color.TRANSPARENT);
        poly.setStrokeWidth(2.0);
        poly.setCursor(Cursor.HAND);

        poly.setOnMouseEntered(e -> {
            poly.setFill(hoverFill);
            poly.setStroke(Color.rgb(254, 240, 138, 0.45));
        });
        poly.setOnMouseExited(e -> {
            poly.setFill(Color.TRANSPARENT);
            poly.setStroke(Color.TRANSPARENT);
        });
        poly.setOnMouseClicked(e -> onClick.run());
        return poly;
    }

    private void refreshProgressDisplay() {
        int ch = (currentUser != null) ? currentUser.getCurrentChapter() : 1;
        int st = (currentUser != null) ? currentUser.getCurrentStage() : 1;
        if (dayLeftDigit != null) {
            dayLeftDigit.setText(String.valueOf(ch));
        }
        if (dayRightDigit != null) {
            dayRightDigit.setText(String.valueOf(st));
        }
    }

    private void openChapterSelect() {
        closeActiveOverlay();
        ChapterSelectView chapterView = new ChapterSelectView(
                app,
                currentUser,
                this::closeActiveOverlay,
                this::refreshProgressDisplay
        );
        activeOverlay = chapterView.createView();
        rootStack.getChildren().add(activeOverlay);
    }

    private void openCredits() {
        closeActiveOverlay();
        CreditsView creditsView = new CreditsView(this::closeActiveOverlay);
        activeOverlay = creditsView.createView();
        rootStack.getChildren().add(activeOverlay);
    }

    private void closeActiveOverlay() {
        if (activeOverlay != null) {
            rootStack.getChildren().remove(activeOverlay);
            activeOverlay = null;
        }
        refreshProgressDisplay();
    }

    private StackPane createFlowerPotHotspot(String text, double x, double y,
                                             double w, double h, double angle,
                                             Runnable onClick) {
        StackPane pot = new StackPane();
        pot.setLayoutX(x);
        pot.setLayoutY(y);
        pot.setPrefSize(w, h);
        pot.setRotate(angle);
        pot.setCursor(Cursor.HAND);
        pot.setStyle("-fx-background-color: transparent;");

        Label lbl = new Label(text);
        lbl.setFont(flowerPotFont);
        lbl.setTextFill(Color.web("#352e22"));
        lbl.setScaleX(0.90);
        lbl.setScaleY(1.18);

        DropShadow ceramicBevel = new DropShadow();
        ceramicBevel.setColor(Color.rgb(240, 238, 208, 0.80));
        ceramicBevel.setRadius(0.8);
        ceramicBevel.setOffsetX(0.5);
        ceramicBevel.setOffsetY(1.0);
        lbl.setEffect(ceramicBevel);

        pot.getChildren().add(lbl);

        pot.setOnMouseEntered(e -> lbl.setTextFill(Color.web("#15803d")));
        pot.setOnMouseExited(e -> lbl.setTextFill(Color.web("#352e22")));
        pot.setOnMouseClicked(e -> onClick.run());
        return pot;
    }

    private void showHelpOverlay() {
        StackPane dim = new StackPane();
        dim.setStyle("-fx-background-color: rgba(0, 0, 0, 0.62);");

        VBox card = new VBox(14);
        card.setMaxWidth(520);
        card.setMaxHeight(360);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(26, 32, 26, 32));
        card.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #fef3c7, #fde68a);" +
                "-fx-border-color: #78350f; -fx-border-width: 5;" +
                "-fx-background-radius: 16; -fx-border-radius: 16;"
        );

        Label title = new Label("HOW TO DEFEND YOUR LAWN");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 22));
        title.setTextFill(Color.web("#78350f"));

        Label body = new Label(
                "• Click ADVENTURE to resume right where you left off.\n" +
                "• Click CHAPTERS to jump into any stage across Chapter 1 (1-1 to 1-5), Chapter 2 (2-1 to 2-5), and Chapter 3 (3-1 to 3-5).\n" +
                "• Click falling Suns and plant Sunflowers to gather Sun energy.\n" +
                "• Place Wall-nuts in front to stall enemies, use Cherry Bombs for crowds, and use the Shovel to rearrange plants."
        );
        body.setFont(Font.font("Trebuchet MS", FontWeight.BOLD, 14));
        body.setTextFill(Color.web("#451a03"));
        body.setWrapText(true);
        body.setTextAlignment(TextAlignment.LEFT);

        StackPane closeBtn = new StackPane();
        closeBtn.setPrefSize(180, 44);
        closeBtn.setMaxWidth(180);
        closeBtn.setCursor(Cursor.HAND);
        closeBtn.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #4d7c0f, #365314);" +
                "-fx-border-color: #1a2e05; -fx-border-width: 3;" +
                "-fx-background-radius: 10; -fx-border-radius: 10;"
        );
        Label closeLbl = new Label("GOT IT!");
        closeLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 18));
        closeLbl.setTextFill(Color.web("#fef08a"));
        closeBtn.getChildren().add(closeLbl);
        closeBtn.setOnMouseClicked(e -> {
            SoundManager.playSfx("points");
            rootStack.getChildren().remove(dim);
        });

        card.getChildren().addAll(title, body, closeBtn);
        dim.getChildren().add(card);
        rootStack.getChildren().add(dim);
    }

    private Image loadMenuBackground() {
        // 1. Check AssetManager for the new menu image first
        Image mmAsset = AssetManager.getImage("mm");
        if (mmAsset != null && !mmAsset.isError() && mmAsset.getWidth() > 0) {
            return mmAsset;
        }

        // 2. Search filesystem folders for mm.png (or mm.jpg) without modifying AssetManager
        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = MenuView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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
        for (String rel : new String[]{"images", "src/images", "src/main/resources/images", "resources/images"}) {
            File dir = new File(rel);
            if (dir.exists() && dir.isDirectory() && !searchDirs.contains(dir)) {
                searchDirs.add(dir);
            }
        }

        for (File dir : searchDirs) {
            for (String fileName : new String[]{"mm.png", "mm.jpg", "mm.jpeg"}) {
                File f = new File(dir, fileName);
                if (f.exists() && f.isFile()) {
                    Image img = new Image(f.toURI().toString());
                    if (!img.isError() && img.getWidth() > 0) {
                        return img;
                    }
                }
            }
        }

        // 3. Check classpath resources for mm.png
        for (String res : new String[]{"/images/mm.png", "/mm.png", "/images/mm.jpg"}) {
            URL url = MenuView.class.getResource(res);
            if (url != null) {
                Image img = new Image(url.toExternalForm());
                if (!img.isError() && img.getWidth() > 0) {
                    return img;
                }
            }
        }

        // 4. Fallback to existing menu_bg so nothing breaks if mm.png is moved
        Image img = AssetManager.getImage("menu_bg");
        if (img != null) return img;

        String[] fallbackCandidates = {
                "images/menu_bg.jpg",
                "images/menu_bg.png",
                "images/main_menu.jpg",
                "images/main_menu.png"
        };
        for (String path : fallbackCandidates) {
            File f = new File(path);
            if (f.exists()) {
                return new Image(f.toURI().toString());
            }
        }
        return null;
    }

    private Font loadSignHandFont(double size) {
        Font custom = findCustomFontFile("brianne", "hand", "comic");
        if (custom != null) {
            return Font.font(custom.getFamily(), FontWeight.BOLD, size);
        }
        return Font.font("Segoe Print", FontWeight.BOLD, size);
    }

    private Font loadFlowerPotFont(double size) {
        Font custom = findCustomFontFile("dwarven", "terror", "pvz", "house");
        if (custom != null) {
            return Font.font(custom.getFamily(), FontWeight.BOLD, size);
        }
        return Font.font("Palatino Linotype", FontWeight.BOLD, size);
    }

    private Font findCustomFontFile(String... keywords) {
        String[] folders = {"fonts", "data", "images"};
        for (String folderName : folders) {
            File dir = new File(folderName);
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> {
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) return false;
                    for (String kw : keywords) {
                        if (lower.contains(kw)) return true;
                    }
                    return false;
                });
                if (files != null && files.length > 0) {
                    Font loaded = Font.loadFont(files[0].toURI().toString(), 20);
                    if (loaded != null) return loaded;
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

    private void showWoodenToast(String message) {
        toastLabel.setText(message);
        toastLabel.setVisible(true);
        toastLabel.setOpacity(1.0);

        if (toastTimer != null) {
            toastTimer.stop();
        }
        toastTimer = new PauseTransition(Duration.seconds(2.2));
        toastTimer.setOnFinished(e -> {
            FadeTransition ft = new FadeTransition(Duration.millis(300), toastLabel);
            ft.setFromValue(1.0);
            ft.setToValue(0.0);
            ft.setOnFinished(ev -> toastLabel.setVisible(false));
            ft.play();
        });
        toastTimer.play();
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