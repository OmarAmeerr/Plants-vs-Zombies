package com.pvz.view;

import com.pvz.MainApp;
import com.pvz.model.board.GameBoard;
import com.pvz.model.board.InvalidPositionException;
import com.pvz.model.board.LevelConfig;
import com.pvz.model.board.WaveManager;
import com.pvz.model.core.GameConstants;
import com.pvz.model.plants.Plant;
import com.pvz.model.plants.PlantType;
import com.pvz.model.user.User;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class GameView {
    // Chapter 1 camera crop: crops out house props on left and asphalt road on right
    private static final double CAM_CROP_X = 0.1414;
    private static final double CAM_CROP_Y = 0.0167;
    private static final double CAM_CROP_W = 0.6105;
    private static final double CAM_CROP_H = 0.9823;

    // Chapter 2 camera crop: frames Firefly house wall, fence, right stone curb & bottom Firefly/FEDRA wall
    private static final double CAM2_CROP_X = 0.0480;
    private static final double CAM2_CROP_Y = 0.0755;
    private static final double CAM2_CROP_W = 0.7318;
    private static final double CAM2_CROP_H = 0.8984;

    // Chapter 3 camera crop: frames Winterfell castle courtyard, 5x9 snow grid & Stark direwolf stone border
    private static final double CAM3_CROP_X = 0.0550;
    private static final double CAM3_CROP_Y = 0.0450;
    private static final double CAM3_CROP_W = 0.7250;
    private static final double CAM3_CROP_H = 0.9200;

    // Chapter 1 (lawn.png) 5x9 checkerboard grass bounds
    private static final double DEFAULT_GRASS_X_RATIO = 0.0610;
    private static final double DEFAULT_GRASS_Y_RATIO = 0.2490;
    private static final double DEFAULT_GRASS_W_RATIO = 0.8710;
    private static final double DEFAULT_GRASS_H_RATIO = 0.6650;

    // Chapter 2 (lawn2.png) calibrated 5x9 checkerboard grass bounds matching CAM2_CROP
    private static final double CH2_GRASS_X_RATIO = 0.0758;
    private static final double CH2_GRASS_Y_RATIO = 0.1998;
    private static final double CH2_GRASS_W_RATIO = 0.8664;
    private static final double CH2_GRASS_H_RATIO = 0.6848;

    // Chapter 3 (lawn3.jpg / lawn3.png) calibrated 5x9 checkerboard snow-grass bounds matching CAM3_CROP
    private static final double CH3_GRASS_X_RATIO = 0.1007;
    private static final double CH3_GRASS_Y_RATIO = 0.2750;
    private static final double CH3_GRASS_W_RATIO = 0.8248;
    private static final double CH3_GRASS_H_RATIO = 0.6380;

    private static final double SUN_COUNTER_CENTER_X = 55.0;
    private static final double SUN_COUNTER_CENTER_Y = 49.0;

    // Bloom & Doom Seed Packet dimensions (matches 832x1187 aspect ratio)
    private static final double SEED_CARD_W = 60.0;
    private static final double SEED_CARD_H = 85.0;

    // Pre-level Seed Chooser 8x5 grid dimensions
    private static final int CHOOSER_COLS = 8;
    private static final int CHOOSER_ROWS = 5;
    private static final int MAX_DECK_SLOTS = 6;

    // PvZ Wave Progress Meter dimensions
    private static final double WAVE_BAR_W = 246.0;
    private static final double WAVE_BAR_H = 26.0;
    private static final double WAVE_TRACK_LEFT = 10.0;
    private static final double WAVE_TRACK_RIGHT = WAVE_BAR_W - 10.0;
    private static final double WAVE_TRACK_W = WAVE_TRACK_RIGHT - WAVE_TRACK_LEFT;
    private static final double WAVE_HEAD_SIZE = 36.0;

    // Clicker zombie audio pacing (capped at 1 to 4 times per level)
    private static final double CLICKER_SPAWN_SOUND_CHANCE = 0.25;
    private static final double CLICKER_SOUND_MIN_INTERVAL = 18.0;

    // Cached custom SFX clips & URI lookup maps
    private static final Map<String, AudioClip> cachedSfxClips = new HashMap<>();
    private static final Map<String, String> resolvedSfxUris = new HashMap<>();
    private static final Set<String> searchedSfxKeys = Collections.newSetFromMap(new HashMap<>());

    // Backup of original Chapter 1 sprites so Chapter 3 White Walker swap can cleanly restore them
    private static final Map<String, Image> originalAssetBackup = new HashMap<>();
    private static boolean assetBackupCaptured = false;

    private final MainApp app;
    private final User currentUser;
    private final LevelConfig levelConfig;
    private final GameBoard board;
    private final String pvzFontFamily;
    private final int maxClickerSoundsThisLevel;
    private final int maxSeedSlots;

    private final Map<PlantType, BloomSeedPacket> seedCards = new EnumMap<>(PlantType.class);
    private final List<PlantType> chosenDeck = new ArrayList<>();
    private final List<StackPane> deckSlotBoxes = new ArrayList<>();
    private final Map<PlantType, BloomSeedPacket> chooserCards = new EnumMap<>(PlantType.class);
    private final StackPane[][] tileCells = new StackPane[GameConstants.ROWS][GameConstants.COLS];
    private final Set<Object> seenClickers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Object, Double> trackedPeas = new IdentityHashMap<>();
    private Method projectileListGetter = null;
    private Field projectileListField = null;
    private boolean projectileSourceResolved = false;

    private PlantType selectedPlant = null;
    private boolean shovelMode = false;
    private boolean paused = false;
    private boolean selectingSeeds = true;
    private boolean firstZombieAnnounced = false;
    private boolean firstClickerHeard = false;
    private int clickerSoundsPlayed = 0;
    private double clickerSoundCooldown = 0.0;

    // Live alignment state (toggled via F2)
    private boolean hasLawnImage = false;
    private boolean debugGridVisible = false;
    private double grassXRatio;
    private double grassYRatio;
    private double grassWRatio;
    private double grassHRatio;
    private double currentGrassW;
    private double currentGrassH;

    private StackPane root;
    private ImageView lawnBgView;
    private double lawnImgW;
    private double lawnImgH;
    private Pane playfieldPane;
    private GridPane gridPane;
    private Label debugReadoutLabel;
    private HBox seedBankTray;
    private Label sunLabel;
    private Pane waveMeterPane;
    private Rectangle waveFillRect;
    private Node waveHeadNode;
    private ToggleButton shovelButton;
    private Label bannerLabel;

    // Pre-level Seed Selection & Zombie Preview nodes
    private Pane seedSelectionLayer;
    private Pane zombiePreviewLayer;
    private Pane chooserBoardPane;
    private StackPane letsRockButton;
    private Label letsRockLabel;
    private Rectangle letsRockDimOverlay;
    private boolean usingCustomChooserArtwork = false;
    private final List<Timeline> previewIdleAnimations = new ArrayList<>();

    // PvZ Tombstone Pause / End Modal Controls
    private StackPane overlayModal;
    private Label endStatusBanner;
    private Label pedestalLabel;
    private Runnable pedestalAction;
    private boolean usingCustomModalArtwork = false;
    private double musicLevel = SoundManager.getMusicVolume();
    private double sfxLevel = SoundManager.isMuted() ? 0.0 : SoundManager.getSfxVolume();
    private boolean accel3DEnabled = true;

    private EntityRenderer renderer;
    private AnimationTimer gameLoop;
    private long lastFrameNanos = 0;

    public GameView(MainApp app, User currentUser, LevelConfig levelConfig) {
        this.app = app;
        this.currentUser = currentUser;
        this.levelConfig = (levelConfig != null) ? levelConfig : LevelConfig.forUser(currentUser);
        if (this.currentUser != null) {
            this.currentUser.setProgress(this.levelConfig.getChapter(), this.levelConfig.getStage());
        }
        this.board = new GameBoard(this.levelConfig);
        this.pvzFontFamily = resolvePvzFontFamily();
        this.maxClickerSoundsThisLevel = ThreadLocalRandom.current().nextInt(1, 5);
        this.maxSeedSlots = Math.max(1, Math.min(MAX_DECK_SLOTS, PlantType.values().length));

        int chapter = this.levelConfig.getChapter();
        if (chapter >= 3) {
            this.grassXRatio = CH3_GRASS_X_RATIO;
            this.grassYRatio = CH3_GRASS_Y_RATIO;
            this.grassWRatio = CH3_GRASS_W_RATIO;
            this.grassHRatio = CH3_GRASS_H_RATIO;
        } else if (chapter == 2) {
            this.grassXRatio = CH2_GRASS_X_RATIO;
            this.grassYRatio = CH2_GRASS_Y_RATIO;
            this.grassWRatio = CH2_GRASS_W_RATIO;
            this.grassHRatio = CH2_GRASS_H_RATIO;
        } else {
            this.grassXRatio = DEFAULT_GRASS_X_RATIO;
            this.grassYRatio = DEFAULT_GRASS_Y_RATIO;
            this.grassWRatio = DEFAULT_GRASS_W_RATIO;
            this.grassHRatio = DEFAULT_GRASS_H_RATIO;
        }
    }

    private double getChapterCropX() {
        int ch = levelConfig.getChapter();
        return (ch >= 3) ? CAM3_CROP_X : (ch == 2 ? CAM2_CROP_X : CAM_CROP_X);
    }

    private double getChapterCropY() {
        int ch = levelConfig.getChapter();
        return (ch >= 3) ? CAM3_CROP_Y : (ch == 2 ? CAM2_CROP_Y : CAM_CROP_Y);
    }

    private double getChapterCropW() {
        int ch = levelConfig.getChapter();
        return (ch >= 3) ? CAM3_CROP_W : (ch == 2 ? CAM2_CROP_W : CAM_CROP_W);
    }

    private double getChapterCropH() {
        int ch = levelConfig.getChapter();
        return (ch >= 3) ? CAM3_CROP_H : (ch == 2 ? CAM2_CROP_H : CAM_CROP_H);
    }

    public Parent createView() {
        root = new StackPane();
        root.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        int chapter = levelConfig.getChapter();
        String bgHex = (chapter >= 3) ? "#0a1626" : (chapter == 2 ? "#0b121c" : "#0e240e");
        root.setStyle("-fx-background-color: " + bgHex + ";");
        root.setFocusTraversable(true);

        root.setOnMousePressed(e -> {
            root.requestFocus();
            if (e.getButton() == MouseButton.SECONDARY && !selectingSeeds) {
                clearAllSelections();
            }
        });

        root.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);

        StackPane lawnLayer = buildFullScreenLawn();
        Pane floatingHud = buildFloatingHud();
        seedSelectionLayer = buildSeedSelectionOverlay();

        bannerLabel = new Label();
        bannerLabel.setMouseTransparent(true);
        bannerLabel.setVisible(false);
        bannerLabel.setWrapText(true);
        bannerLabel.setAlignment(Pos.CENTER);

        debugReadoutLabel = new Label();
        debugReadoutLabel.setMouseTransparent(true);
        debugReadoutLabel.setVisible(false);
        debugReadoutLabel.setStyle("-fx-background-color: rgba(0, 0, 0, 0.82); -fx-text-fill: #fef08a;"
                + "-fx-font-family: monospace; -fx-font-size: 12px; -fx-padding: 6 10 6 10; -fx-background-radius: 6;");
        StackPane.setAlignment(debugReadoutLabel, Pos.BOTTOM_LEFT);
        StackPane.setMargin(debugReadoutLabel, new Insets(0, 0, 12, 14));

        overlayModal = buildOverlayModal();

        // Lock all game layers inside a fixed-ratio viewport so resizing / Full Screen never shifts alignment
        StackPane viewport = new StackPane();
        viewport.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        viewport.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        viewport.setMaxSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        viewport.getChildren().addAll(lawnLayer, seedSelectionLayer, floatingHud, bannerLabel, debugReadoutLabel, overlayModal);

        Runnable updateScale = () -> {
            double w = root.getWidth();
            double h = root.getHeight();
            if (w > 0 && h > 0) {
                double scale = Math.min(w / GameConstants.WINDOW_WIDTH, h / GameConstants.WINDOW_HEIGHT);
                viewport.setScaleX(scale);
                viewport.setScaleY(scale);
            }
        };
        root.widthProperty().addListener((obs, oldV, newV) -> updateScale.run());
        root.heightProperty().addListener((obs, oldV, newV) -> updateScale.run());

        root.getChildren().add(viewport);

        SoundManager.playMusic(levelConfig.getMusicKey());
        enterSeedSelectionPhase();
        return root;
    }

    private void handleKeyPressed(KeyEvent e) {
        if (e.getCode() == KeyCode.ESCAPE) {
            togglePause();
            e.consume();
            return;
        }
        if (selectingSeeds) return;

        if (e.getCode() == KeyCode.F2) {
            debugGridVisible = !debugGridVisible;
            debugReadoutLabel.setVisible(debugGridVisible);
            applyLawnBounds();
            e.consume();
            return;
        }
        if (!debugGridVisible) return;

        double step = e.isShiftDown() ? 0.001 : 0.005;
        boolean changed = true;
        switch (e.getCode()) {
            case LEFT:  grassXRatio -= step; break;
            case RIGHT: grassXRatio += step; break;
            case UP:    grassYRatio -= step; break;
            case DOWN:  grassYRatio += step; break;
            case A:     grassWRatio -= step; break;
            case D:     grassWRatio += step; break;
            case W:     grassHRatio -= step; break;
            case S:     grassHRatio += step; break;
            default:    changed = false; break;
        }
        if (changed) {
            applyLawnBounds();
            System.out.printf(Locale.US,
                    "GRID RATIOS -> X=%.4f, Y=%.4f, W=%.4f, H=%.4f%n",
                    grassXRatio, grassYRatio, grassWRatio, grassHRatio);
            e.consume();
        }
    }

    private StackPane buildFullScreenLawn() {
        StackPane lawnStack = new StackPane();
        lawnStack.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        lawnStack.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        lawnStack.setMaxSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);

        Image lawnImg = loadLawnImage(levelConfig.getMapImageKey());
        hasLawnImage = (lawnImg != null);
        if (hasLawnImage) {
            lawnBgView = new ImageView(lawnImg);
            lawnImgW = lawnImg.getWidth();
            lawnImgH = lawnImg.getHeight();
            lawnBgView.setViewport(new Rectangle2D(
                    lawnImgW * getChapterCropX(),
                    lawnImgH * getChapterCropY(),
                    lawnImgW * getChapterCropW(),
                    lawnImgH * getChapterCropH()
            ));
            lawnBgView.setFitWidth(GameConstants.WINDOW_WIDTH);
            lawnBgView.setFitHeight(GameConstants.WINDOW_HEIGHT);
            lawnBgView.setPreserveRatio(false);
            lawnStack.getChildren().add(lawnBgView);
        }

        double gx = computeGrassX();
        double gy = computeGrassY();
        double gw = computeGrassW();
        double gh = computeGrassH();
        currentGrassW = gw;
        currentGrassH = gh;
        double tileW = gw / GameConstants.COLS;
        double tileH = gh / GameConstants.ROWS;

        playfieldPane = new Pane();
        playfieldPane.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        playfieldPane.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        playfieldPane.setMaxSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        playfieldPane.setPickOnBounds(false);

        gridPane = new GridPane();
        gridPane.setLayoutX(gx);
        gridPane.setLayoutY(gy);

        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                final int row = r;
                final int col = c;
                StackPane tile = new StackPane();
                tile.setPrefSize(tileW, tileH);
                tile.setMinSize(tileW, tileH);
                tile.setMaxSize(tileW, tileH);
                tileCells[r][c] = tile;

                tile.setStyle(getIdleTileStyle(row, col));

                tile.setOnMouseEntered(e -> {
                    if (selectingSeeds || paused || board.getStatus() != GameBoard.GameStatus.PLAYING) return;
                    if (selectedPlant != null && board.getPlant(row, col) == null) {
                        showGhostPreview(tile, selectedPlant);
                        tile.setStyle("-fx-background-color: rgba(255, 255, 255, 0.16); -fx-border-color: rgba(254, 240, 138, 0.50); -fx-border-width: 1.5;");
                    } else if (shovelMode && board.getPlant(row, col) != null) {
                        tile.setStyle("-fx-background-color: rgba(239, 68, 68, 0.30); -fx-border-color: #ef4444; -fx-border-width: 2;");
                    }
                });

                tile.setOnMouseExited(e -> {
                    tile.getChildren().clear();
                    tile.setStyle(getIdleTileStyle(row, col));
                });

                tile.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY) {
                        handleTileClick(row, col, tile);
                    }
                });
                gridPane.add(tile, c, r);
            }
        }

        Pane entityLayer = new Pane();
        entityLayer.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        entityLayer.setMouseTransparent(true);

        Pane sunLayer = new Pane();
        sunLayer.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        sunLayer.setPickOnBounds(false);

        renderer = new EntityRenderer(
                entityLayer, sunLayer,
                gx, gy, gw, gh,
                SUN_COUNTER_CENTER_X, SUN_COUNTER_CENTER_Y,
                sun -> {
                    playSunPickupSound();
                    board.collectSun(sun);
                }
        );

        playfieldPane.getChildren().addAll(gridPane, entityLayer, sunLayer);
        lawnStack.getChildren().add(playfieldPane);
        return lawnStack;
    }

    // =========================================================================
    // PRE-LEVEL SEED SELECTION ("CHOOSE YOUR PLANTS!") & ZOMBIE PREVIEW SCENE
    // =========================================================================

    private Pane buildSeedSelectionOverlay() {
        Pane layer = new Pane();
        layer.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        layer.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        layer.setMaxSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        layer.setPickOnBounds(false);

        // 1. Right-side street preview of zombie types appearing in this level
        zombiePreviewLayer = new Pane();
        zombiePreviewLayer.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        zombiePreviewLayer.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        zombiePreviewLayer.setPickOnBounds(false);
        populateZombiePreviewSquad();

        // 2. Left-side "CHOOSE YOUR PLANTS!" wooden board below the top Seed Bank
        double boardY = 104.0;
        double boardH = GameConstants.WINDOW_HEIGHT - boardY - 12.0;
        double boardW = Math.round(boardH * 1.074);

        chooserBoardPane = new Pane();
        chooserBoardPane.setLayoutX(14.0);
        chooserBoardPane.setLayoutY(boardY);
        chooserBoardPane.setPrefSize(boardW, boardH);
        chooserBoardPane.setMinSize(boardW, boardH);
        chooserBoardPane.setMaxSize(boardW, boardH);

        Image rawBoardImg = loadSeedChooserArtwork();
        usingCustomChooserArtwork = (rawBoardImg != null);

        if (usingCustomChooserArtwork) {
            Image cleanBoard = cropTransparentMargins(stripBlackBackground(rawBoardImg));
            ImageView boardView = new ImageView(cleanBoard);
            boardView.setFitWidth(boardW);
            boardView.setFitHeight(boardH);
            boardView.setPreserveRatio(false);
            boardView.setSmooth(true);
            boardView.setEffect(new DropShadow(18, 0, 5, Color.rgb(0, 0, 0, 0.72)));
            chooserBoardPane.getChildren().add(boardView);
        } else {
            chooserBoardPane.getChildren().add(drawVectorSeedChooserBoard(boardW, boardH));
        }

        // Populate available PlantTypes into the 8x5 recessed grid slots
        double gridX = boardW * 0.040;
        double gridY = boardH * 0.114;
        double gridW = boardW * 0.920;
        double gridH = boardH * 0.680;
        double colPitch = gridW / CHOOSER_COLS;
        double rowPitch = gridH / CHOOSER_ROWS;
        double slotCardW = Math.floor(colPitch * 0.88);
        double slotCardH = Math.floor(rowPitch * 0.92);

        Image packetTemplate = loadSeedCardTemplate();
        PlantType[] allPlants = PlantType.values();

        for (int i = 0; i < allPlants.length && i < CHOOSER_COLS * CHOOSER_ROWS; i++) {
            final PlantType type = allPlants[i];
            int col = i % CHOOSER_COLS;
            int row = i / CHOOSER_COLS;

            double cellCenterX = gridX + (col + 0.5) * colPitch;
            double cellCenterY = gridY + (row + 0.5) * rowPitch;

            BloomSeedPacket packet = new BloomSeedPacket(type, packetTemplate, slotCardW, slotCardH);
            packet.setLayoutX(cellCenterX - slotCardW * 0.5);
            packet.setLayoutY(cellCenterY - slotCardH * 0.5);

            packet.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && selectingSeeds) {
                    togglePlantInChosenDeck(type);
                }
            });

            chooserCards.put(type, packet);
            chooserBoardPane.getChildren().add(packet);
        }

        // "LET'S ROCK!" button aligned onto the bottom plaque of the board
        double btnX = boardW * 0.332;
        double btnY = boardH * 0.868;
        double btnW = boardW * 0.336;
        double btnH = boardH * 0.090;

        letsRockButton = new StackPane();
        letsRockButton.setLayoutX(btnX);
        letsRockButton.setLayoutY(btnY);
        letsRockButton.setPrefSize(btnW, btnH);
        letsRockButton.setMinSize(btnW, btnH);
        letsRockButton.setMaxSize(btnW, btnH);

        if (!usingCustomChooserArtwork) {
            letsRockButton.setStyle("-fx-background-color: linear-gradient(to bottom, #9c5223, #69310f);"
                    + "-fx-border-color: #361704; -fx-border-width: 2.5; -fx-background-radius: 6; -fx-border-radius: 6;"
                    + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 6, 0, 0, 2);");
        } else {
            letsRockButton.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
        }

        letsRockLabel = new Label("LET'S ROCK!");
        letsRockLabel.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 22));
        letsRockLabel.setTextFill(Color.web("#facc15"));
        letsRockLabel.setEffect(createTextOutline());
        letsRockLabel.setVisible(!usingCustomChooserArtwork);

        letsRockDimOverlay = new Rectangle(btnW, btnH, Color.rgb(24, 12, 4, 0.52));
        letsRockDimOverlay.setArcWidth(8);
        letsRockDimOverlay.setArcHeight(8);
        letsRockDimOverlay.setMouseTransparent(true);

        letsRockButton.getChildren().addAll(letsRockLabel, letsRockDimOverlay);

        letsRockButton.setOnMouseEntered(e -> {
            if (chosenDeck.size() >= maxSeedSlots) {
                letsRockButton.setScaleX(1.04);
                letsRockButton.setScaleY(1.04);
                if (usingCustomChooserArtwork) {
                    letsRockButton.setStyle("-fx-background-color: rgba(250, 204, 21, 0.18); -fx-background-radius: 6;");
                }
            }
        });
        letsRockButton.setOnMouseExited(e -> {
            letsRockButton.setScaleX(1.0);
            letsRockButton.setScaleY(1.0);
            if (usingCustomChooserArtwork) {
                letsRockButton.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
            }
        });
        letsRockButton.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && selectingSeeds) {
                if (chosenDeck.size() >= maxSeedSlots) {
                    confirmDeckAndStartBattle();
                } else {
                    SoundManager.playSfx("buzzer");
                }
            }
        });

        chooserBoardPane.getChildren().add(letsRockButton);
        layer.getChildren().addAll(zombiePreviewLayer, chooserBoardPane);
        return layer;
    }

    private void enterSeedSelectionPhase() {
        selectingSeeds = true;
        playfieldPane.setVisible(false);
        shovelButton.setVisible(false);
        shovelButton.setManaged(false);
        waveMeterPane.setVisible(false);
        seedSelectionLayer.setVisible(true);

        // Pan camera right to frame the street/road where the level's zombies stand
        if (hasLawnImage && lawnBgView != null) {
            double cropW = getChapterCropW();
            double cropY = getChapterCropY();
            double cropH = getChapterCropH();
            double previewCropX = Math.max(0.0, 1.0 - cropW);

            lawnBgView.setViewport(new Rectangle2D(
                    lawnImgW * previewCropX,
                    lawnImgH * cropY,
                    lawnImgW * cropW,
                    lawnImgH * cropH
            ));
        }

        // Slide the "CHOOSE YOUR PLANTS!" board smoothly up from bottom-left
        double targetY = chooserBoardPane.getLayoutY();
        chooserBoardPane.setTranslateY(GameConstants.WINDOW_HEIGHT - targetY + 40);
        TranslateTransition slideUp = new TranslateTransition(Duration.millis(420), chooserBoardPane);
        slideUp.setToY(0);
        slideUp.setInterpolator(Interpolator.EASE_OUT);
        slideUp.play();

        refreshDeckSelectionUi();
    }

    private void togglePlantInChosenDeck(PlantType type) {
        int existingIdx = chosenDeck.indexOf(type);
        if (existingIdx >= 0) {
            chosenDeck.remove(existingIdx);
            SoundManager.playSfx("points");
        } else {
            if (chosenDeck.size() >= maxSeedSlots) {
                SoundManager.playSfx("buzzer");
                return;
            }
            chosenDeck.add(type);
            SoundManager.playSfx("points");
        }
        refreshDeckSelectionUi();
    }

    private void refreshDeckSelectionUi() {
        Image packetTemplate = loadSeedCardTemplate();

        for (int i = 0; i < deckSlotBoxes.size(); i++) {
            StackPane slotBox = deckSlotBoxes.get(i);
            slotBox.getChildren().clear();

            if (i < chosenDeck.size()) {
                final PlantType chosenType = chosenDeck.get(i);
                BloomSeedPacket topCard = new BloomSeedPacket(chosenType, packetTemplate, SEED_CARD_W, SEED_CARD_H);
                topCard.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY && selectingSeeds) {
                        togglePlantInChosenDeck(chosenType);
                    }
                });
                slotBox.getChildren().add(topCard);
            }
        }

        for (Map.Entry<PlantType, BloomSeedPacket> entry : chooserCards.entrySet()) {
            boolean alreadyPicked = chosenDeck.contains(entry.getKey());
            entry.getValue().setChosenInDeck(alreadyPicked);
        }

        boolean ready = chosenDeck.size() >= maxSeedSlots;
        letsRockButton.setCursor(ready ? Cursor.HAND : Cursor.DEFAULT);
        letsRockDimOverlay.setVisible(!ready);
        if (!usingCustomChooserArtwork) {
            letsRockLabel.setTextFill(ready ? Color.web("#4ade80") : Color.web("#78350f"));
        }
        letsRockButton.setEffect(ready ? new DropShadow(14, Color.web("#facc15")) : null);
    }

    private void confirmDeckAndStartBattle() {
        selectingSeeds = false;
        SoundManager.playSfx("points");

        for (Timeline tl : previewIdleAnimations) {
            tl.stop();
        }
        previewIdleAnimations.clear();

        TranslateTransition slideDown = new TranslateTransition(Duration.millis(340), chooserBoardPane);
        slideDown.setToY(GameConstants.WINDOW_HEIGHT);
        slideDown.setInterpolator(Interpolator.EASE_IN);

        TranslateTransition zombiesOut = new TranslateTransition(Duration.millis(520), zombiePreviewLayer);
        zombiesOut.setToX(520);
        zombiesOut.setInterpolator(Interpolator.EASE_IN);

        double targetCropX = getChapterCropX();
        double cropY = getChapterCropY();
        double cropW = getChapterCropW();
        double cropH = getChapterCropH();
        double startCropX = Math.max(0.0, 1.0 - cropW);

        Timeline cameraPanLeft = new Timeline();
        if (hasLawnImage && lawnBgView != null) {
            int steps = 45;
            double totalMs = 780.0;
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                double eased = t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
                double curX = startCropX + (targetCropX - startCropX) * eased;
                final Rectangle2D vp = new Rectangle2D(
                        lawnImgW * curX,
                        lawnImgH * cropY,
                        lawnImgW * cropW,
                        lawnImgH * cropH
                );
                cameraPanLeft.getKeyFrames().add(
                        new KeyFrame(Duration.millis(t * totalMs), ev -> lawnBgView.setViewport(vp))
                );
            }
        }

        ParallelTransition transition = new ParallelTransition(slideDown, zombiesOut, cameraPanLeft);
        transition.setOnFinished(e -> {
            seedSelectionLayer.setVisible(false);
            activateChosenDeckInHud();
            playfieldPane.setVisible(true);
            shovelButton.setVisible(true);
            shovelButton.setManaged(true);
            waveMeterPane.setVisible(true);

            playReadySetPlantBanner();
            startLoop();
        });
        transition.play();
    }

    private void activateChosenDeckInHud() {
        seedCards.clear();
        Image packetTemplate = loadSeedCardTemplate();

        for (int i = 0; i < deckSlotBoxes.size(); i++) {
            StackPane slotBox = deckSlotBoxes.get(i);
            slotBox.getChildren().clear();

            if (i < chosenDeck.size()) {
                final PlantType type = chosenDeck.get(i);
                BloomSeedPacket activeCard = new BloomSeedPacket(type, packetTemplate, SEED_CARD_W, SEED_CARD_H);
                activeCard.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY && !selectingSeeds) {
                        selectPlant(type);
                    }
                });
                seedCards.put(type, activeCard);
                slotBox.getChildren().add(activeCard);
            }
        }
    }

    private static class ZombiePreviewEntry {
        final String displayName;
        final Image sprite;
        final boolean animatedGif;

        ZombiePreviewEntry(String displayName, Image sprite, boolean animatedGif) {
            this.displayName = displayName;
            this.sprite = sprite;
            this.animatedGif = animatedGif;
        }
    }

    private void populateZombiePreviewSquad() {
        zombiePreviewLayer.getChildren().clear();
        List<ZombiePreviewEntry> types = resolveLevelZombieTypes();
        if (types.isEmpty()) return;

        // Build a natural street crowd of 5 zombies representing all zombie types in this level
        List<ZombiePreviewEntry> crowd = new ArrayList<>(types);
        while (crowd.size() < 5) {
            crowd.add(types.get(crowd.size() % types.size()));
        }
        if (crowd.size() > 6) {
            crowd = new ArrayList<>(crowd.subList(0, 6));
        }

        // Proportional spots on the visible right-hand street/curb so none clip off-screen
        double[][] streetSpotRatios = {
                {0.66, 0.16},
                {0.82, 0.23},
                {0.67, 0.42},
                {0.78, 0.50},
                {0.64, 0.65},
                {0.84, 0.68}
        };

        for (int i = 0; i < crowd.size(); i++) {
            ZombiePreviewEntry entry = crowd.get(i);
            double spotX = streetSpotRatios[i % streetSpotRatios.length][0] * GameConstants.WINDOW_WIDTH;
            double spotY = streetSpotRatios[i % streetSpotRatios.length][1] * GameConstants.WINDOW_HEIGHT;

            StackPane zNode = new StackPane();
            zNode.setPrefSize(136, 148);
            zNode.setLayoutX(spotX);
            zNode.setLayoutY(spotY);
            zNode.setCursor(Cursor.HAND);

            // Ground shadow aligned to the bottom of the sprite's feet
            Ellipse shadow = new Ellipse(34, 10);
            shadow.setFill(Color.rgb(0, 0, 0, 0.46));
            StackPane.setAlignment(shadow, Pos.BOTTOM_CENTER);
            shadow.setTranslateY(5);

            Node visual;
            if (entry.sprite != null) {
                ImageView iv = new ImageView(entry.sprite);
                iv.setFitHeight(138);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                iv.setEffect(new DropShadow(8, 0, 4, Color.rgb(0, 0, 0, 0.55)));
                visual = iv;
            } else {
                VBox dummy = new VBox(2);
                dummy.setAlignment(Pos.CENTER);
                Circle head = new Circle(18, Color.web("#8fa389"));
                head.setStroke(Color.web("#1c241b"));
                head.setStrokeWidth(2);
                Rectangle body = new Rectangle(32, 48, Color.web("#5c4033"));
                body.setArcWidth(8);
                body.setArcHeight(8);
                body.setStroke(Color.web("#1c241b"));
                body.setStrokeWidth(2);
                dummy.getChildren().addAll(head, body);
                visual = dummy;
            }
            StackPane.setAlignment(visual, Pos.BOTTOM_CENTER);

            // Hover nameplate showing the zombie type name
            Label nameTag = new Label(entry.displayName);
            nameTag.setFont(Font.font("Trebuchet MS", FontWeight.BOLD, 12));
            nameTag.setTextFill(Color.web("#fef08a"));
            nameTag.setStyle("-fx-background-color: rgba(15, 23, 42, 0.88); -fx-padding: 3 8 3 8;"
                    + "-fx-background-radius: 6; -fx-border-color: #facc15; -fx-border-radius: 6; -fx-border-width: 1.2;");
            StackPane.setAlignment(nameTag, Pos.TOP_CENTER);
            nameTag.setTranslateY(-22);
            nameTag.setVisible(false);
            nameTag.setMouseTransparent(true);

            zNode.getChildren().addAll(shadow, visual, nameTag);

            zNode.setOnMouseEntered(e -> {
                nameTag.setVisible(true);
                zNode.toFront();
            });
            zNode.setOnMouseExited(e -> nameTag.setVisible(false));

            // Add subtle sway only for static sprites; animated GIFs already animate natively
            if (!entry.animatedGif) {
                double phaseOffset = (i * 230.0) % 900.0;
                Timeline sway = new Timeline(
                        new KeyFrame(Duration.ZERO,
                                new KeyValue(visual.rotateProperty(), -2.2),
                                new KeyValue(visual.translateYProperty(), 0.0)),
                        new KeyFrame(Duration.millis(650),
                                new KeyValue(visual.rotateProperty(), 2.2),
                                new KeyValue(visual.translateYProperty(), -3.0)),
                        new KeyFrame(Duration.millis(1300),
                                new KeyValue(visual.rotateProperty(), -2.2),
                                new KeyValue(visual.translateYProperty(), 0.0))
                );
                sway.setCycleCount(Animation.INDEFINITE);
                sway.playFrom(Duration.millis(phaseOffset));
                previewIdleAnimations.add(sway);
            }

            zombiePreviewLayer.getChildren().add(zNode);
        }
    }

    private List<ZombiePreviewEntry> resolveLevelZombieTypes() {
        Map<String, ZombiePreviewEntry> found = new LinkedHashMap<>();
        int chapter = levelConfig.getChapter();

        if (chapter >= 3) {
            // Chapter 3 (Beyond the Wall / Winterfell): White Walker / Ice Zombie is the main zombie of the map
            LoadedSprite iceWalker = loadZombieSprite(
                    "ice_zombie_walk_slow_transparent",
                    "IceZombieIdle", "ice_zombie_idle", "ice_zombie_walk", "ice_zombie", "IceZombie",
                    "white_walker", "WhiteWalker", "frost_zombie", "winter_zombie"
            );
            LoadedSprite frostArmored = loadZombieSprite(
                    "IceBucketIdle", "ice_bucket", "frost_guard", "wight_armored", "ice_zombie_walk_slow_transparent", "ice_zombie"
            );

            syncChapter3SpritesToAssetManager(iceWalker, frostArmored);

            if (iceWalker != null) {
                found.put("WHITE_WALKER", new ZombiePreviewEntry("White Walker", iceWalker.image, iceWalker.isGif));
            }
            if (frostArmored != null && frostArmored != iceWalker && levelConfig.getStage() >= 3) {
                found.put("FROST_WIGHT", new ZombiePreviewEntry("Frost Wight", frostArmored.image, frostArmored.isGif));
            }
        } else if (chapter == 2) {
            restoreOriginalAssetManagerSprites();

            // Chapter 2 infected roster (checks chooser-specific & idle GIFs first)
            addZombiePreviewIfAvailable(found, "CLICKER", "Clicker",
                    "ClickerChoose", "clicker_choose", "ClickerIdle", "clicker_idle", "clicker", "zombie_clicker");
            addZombiePreviewIfAvailable(found, "RUNNER", "Runner",
                    "RunnerChoose", "runner_choose", "RunnerIdle", "runner_idle", "runner", "zombie_runner", "stalker");
            if (levelConfig.getStage() >= 2) {
                addZombiePreviewIfAvailable(found, "SHAMBLER", "Shambler",
                        "ShamblerIdle", "shambler", "conehead", "zombie_conehead");
            }
            if (levelConfig.getStage() >= 3) {
                addZombiePreviewIfAvailable(found, "BLOATER", "Bloater",
                        "BloaterIdle", "bloater", "buckethead", "zombie_buckethead");
            }
        } else {
            restoreOriginalAssetManagerSprites();

            // Chapter 1: load ZombieIdle & BucketIdle GIFs first and sync them into AssetManager
            LoadedSprite basicSprite = loadZombieSprite(
                    "ZombieChoose", "zombie_choose", "ZombieIdle", "zombie_idle", "zombieidle", "ZombieWalk", "zombie", "basic_zombie", "normal_zombie");
            LoadedSprite bucketSprite = loadZombieSprite(
                    "BucketChoose", "bucket_choose", "BucketIdle", "bucket_idle", "bucketidle", "BucketheadIdle", "BucketWalk", "buckethead", "bucket", "zombie_buckethead");
            LoadedSprite coneSprite = loadZombieSprite(
                    "ConeChoose", "cone_choose", "ConeIdle", "cone_idle", "coneidle", "ConeheadIdle", "ConeWalk", "conehead", "cone", "zombie_conehead");
            LoadedSprite flagSprite = loadZombieSprite(
                    "FlagChoose", "flag_choose", "FlagIdle", "flag_idle", "flagidle", "FlagZombie", "flag_zombie", "flag");

            syncZombieSpritesToAssetManager(basicSprite, bucketSprite, coneSprite, flagSprite);

            Set<String> configuredNames = new LinkedHashSet<>();
            extractZombieTypeNames(levelConfig, configuredNames);
            extractZombieTypeNames(board.getWaveManager(), configuredNames);

            for (String rawName : configuredNames) {
                String upper = rawName.toUpperCase(Locale.ROOT);
                if (upper.contains("BUCKET")) {
                    if (bucketSprite != null) {
                        found.put("BUCKETHEAD", new ZombiePreviewEntry("Buckethead Zombie", bucketSprite.image, bucketSprite.isGif));
                    }
                } else if (upper.contains("CONE")) {
                    if (coneSprite != null) {
                        found.put("CONEHEAD", new ZombiePreviewEntry("Conehead Zombie", coneSprite.image, coneSprite.isGif));
                    }
                } else if (upper.contains("FLAG")) {
                    if (flagSprite != null) {
                        found.put("FLAG", new ZombiePreviewEntry("Flag Zombie", flagSprite.image, flagSprite.isGif));
                    }
                } else if (basicSprite != null) {
                    found.put("BASIC", new ZombiePreviewEntry("Zombie", basicSprite.image, basicSprite.isGif));
                }
            }

            if (basicSprite != null && !found.containsKey("BASIC")) {
                found.put("BASIC", new ZombiePreviewEntry("Zombie", basicSprite.image, basicSprite.isGif));
            }
            if (coneSprite != null && !found.containsKey("CONEHEAD") && levelConfig.getStage() >= 2) {
                found.put("CONEHEAD", new ZombiePreviewEntry("Conehead Zombie", coneSprite.image, coneSprite.isGif));
            }
            if (bucketSprite != null && !found.containsKey("BUCKETHEAD")) {
                found.put("BUCKETHEAD", new ZombiePreviewEntry("Buckethead Zombie", bucketSprite.image, bucketSprite.isGif));
            }
            if (flagSprite != null && !found.containsKey("FLAG") && levelConfig.getStage() >= 4) {
                found.put("FLAG", new ZombiePreviewEntry("Flag Zombie", flagSprite.image, flagSprite.isGif));
            }
        }

        if (found.isEmpty()) {
            LoadedSprite fallback = loadZombieSprite("ice_zombie_walk_slow_transparent", "ClickerIdle", "ZombieIdle", "zombie", "clicker");
            found.put("ZOMBIE", new ZombiePreviewEntry(
                    chapter >= 3 ? "White Walker" : "Zombie",
                    fallback != null ? fallback.image : null,
                    fallback != null && fallback.isGif
            ));
        }

        return new ArrayList<>(found.values());
    }

    private void addZombiePreviewIfAvailable(Map<String, ZombiePreviewEntry> out, String key, String displayName, String... candidates) {
        LoadedSprite loaded = loadZombieSprite(candidates);
        if (loaded != null && loaded.image != null) {
            out.put(key, new ZombiePreviewEntry(displayName, loaded.image, loaded.isGif));
        }
    }

    private static class LoadedSprite {
        final Image image;
        final boolean isGif;

        LoadedSprite(Image image, boolean isGif) {
            this.image = image;
            this.isGif = isGif;
        }
    }

    private LoadedSprite loadZombieSprite(String... baseNames) {
        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = GameView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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
        for (String rel : new String[]{"images", "src/images", "src/main/resources/images", "resources/images", "assets"}) {
            File d = new File(rel);
            if (d.exists() && d.isDirectory() && !searchDirs.contains(d)) {
                searchDirs.add(d);
            }
        }

        String[] extensions = {".gif", ".png", ".jpg", ".jpeg"};

        // 1. Search filesystem images/ folders first so newly dropped GIFs override stale cached sprites
        for (String base : baseNames) {
            String targetLower = base.toLowerCase(Locale.ROOT);
            for (File dir : searchDirs) {
                File[] files = dir.listFiles();
                if (files == null) continue;
                for (String ext : extensions) {
                    String expectedName = targetLower + ext;
                    for (File f : files) {
                        if (!f.isFile()) continue;
                        if (f.getName().toLowerCase(Locale.ROOT).equals(expectedName)) {
                            LoadedSprite sprite = decodeSpriteFromUri(f.toURI().toString(), ".gif".equals(ext));
                            if (sprite != null) {
                                System.out.println("[ZombieSprite] Loaded " + f.getAbsolutePath());
                                return sprite;
                            }
                        }
                    }
                }
            }
        }

        // 2. Search classpath resources (/images/...)
        for (String base : baseNames) {
            for (String ext : extensions) {
                for (String prefix : new String[]{"/images/", "/"}) {
                    URL url = GameView.class.getResource(prefix + base + ext);
                    if (url != null) {
                        LoadedSprite sprite = decodeSpriteFromUri(url.toExternalForm(), ".gif".equals(ext));
                        if (sprite != null) {
                            return sprite;
                        }
                    }
                }
            }
        }

        // 3. Fallback to AssetManager
        for (String base : baseNames) {
            Image img = AssetManager.getImage(base.toLowerCase(Locale.ROOT));
            if (img != null && !img.isError() && img.getWidth() > 0) {
                boolean isGif = img.getUrl() != null && img.getUrl().toLowerCase(Locale.ROOT).endsWith(".gif");
                return new LoadedSprite(img, isGif);
            }
        }

        return null;
    }

    private LoadedSprite decodeSpriteFromUri(String uri, boolean isGif) {
        try {
            Image raw = new Image(uri);
            if (raw.isError() || raw.getWidth() <= 0) {
                return null;
            }
            if (isGif) {
                // Return native multi-frame GIF directly so animation plays smoothly
                return new LoadedSprite(raw, true);
            }
            // Strip solid black background on static JPG/PNG sprites
            Image clean = cropTransparentMargins(stripBlackBackground(raw));
            return new LoadedSprite(clean, false);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Image> getAssetManagerMap() {
        try {
            for (Field f : AssetManager.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && Map.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object obj = f.get(null);
                    if (obj instanceof Map<?, ?>) {
                        Map<String, Image> map = (Map<String, Image>) obj;
                        if (!assetBackupCaptured) {
                            assetBackupCaptured = true;
                            originalAssetBackup.putAll(map);
                        }
                        return map;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void restoreOriginalAssetManagerSprites() {
        Map<String, Image> map = getAssetManagerMap();
        if (map != null && !originalAssetBackup.isEmpty()) {
            for (String key : new String[]{
                    "zombie", "basic_zombie", "normal_zombie", "conehead", "cone",
                    "zombie_conehead", "buckethead", "bucket", "zombie_buckethead", "clicker"
            }) {
                if (originalAssetBackup.containsKey(key)) {
                    map.put(key, originalAssetBackup.get(key));
                }
            }
        }
    }

    private void syncChapter3SpritesToAssetManager(LoadedSprite mainIceWalker, LoadedSprite secondaryWight) {
        Map<String, Image> map = getAssetManagerMap();
        if (map == null || mainIceWalker == null || mainIceWalker.image == null) return;

        Image mainImg = mainIceWalker.image;
        Image secImg = (secondaryWight != null && secondaryWight.image != null) ? secondaryWight.image : mainImg;

        map.put("ice_zombie", mainImg);
        map.put("white_walker", mainImg);
        map.put("ice_zombie_walk_slow_transparent", mainImg);
        map.put("zombie", mainImg);
        map.put("basic_zombie", mainImg);
        map.put("normal_zombie", mainImg);
        map.put("conehead", secImg);
        map.put("cone", secImg);
        map.put("zombie_conehead", secImg);
        map.put("buckethead", secImg);
        map.put("bucket", secImg);
        map.put("zombie_buckethead", secImg);
    }

    private void syncZombieSpritesToAssetManager(LoadedSprite basic, LoadedSprite bucket, LoadedSprite cone, LoadedSprite flag) {
        Map<String, Image> map = getAssetManagerMap();
        if (map == null) return;

        if (basic != null && basic.image != null) {
            map.put("zombie", basic.image);
            map.put("basic_zombie", basic.image);
            map.put("normal_zombie", basic.image);
            map.put("zombieidle", basic.image);
        }
        if (bucket != null && bucket.image != null) {
            map.put("buckethead", bucket.image);
            map.put("bucket", bucket.image);
            map.put("bucket_zombie", bucket.image);
            map.put("zombie_buckethead", bucket.image);
            map.put("bucketidle", bucket.image);
        }
        if (cone != null && cone.image != null) {
            map.put("conehead", cone.image);
            map.put("cone", cone.image);
            map.put("cone_zombie", cone.image);
            map.put("zombie_conehead", cone.image);
            map.put("coneidle", cone.image);
        }
        if (flag != null && flag.image != null) {
            map.put("flag_zombie", flag.image);
            map.put("flag", flag.image);
            map.put("flagidle", flag.image);
        }
    }

    private void extractZombieTypeNames(Object target, Set<String> outNames) {
        if (target == null) return;
        Class<?> cls = target.getClass();

        for (Method m : cls.getMethods()) {
            if (m.getParameterCount() != 0) continue;
            String nameLower = m.getName().toLowerCase(Locale.ROOT);
            if (!nameLower.contains("zombie") && !nameLower.contains("enemy") && !nameLower.contains("spawn")) {
                continue;
            }
            try {
                collectNamesFromValue(m.invoke(target), outNames);
            } catch (Exception ignored) {
            }
        }

        for (Field f : cls.getDeclaredFields()) {
            String nameLower = f.getName().toLowerCase(Locale.ROOT);
            if (!nameLower.contains("zombie") && !nameLower.contains("enemy") && !nameLower.contains("spawn")) {
                continue;
            }
            try {
                f.setAccessible(true);
                collectNamesFromValue(f.get(target), outNames);
            } catch (Exception ignored) {
            }
        }
    }

    private void collectNamesFromValue(Object val, Set<String> outNames) {
        if (val == null) return;
        if (val instanceof Collection<?>) {
            for (Object item : (Collection<?>) val) {
                if (item != null && !item.toString().contains("@")) {
                    outNames.add(item.toString().trim());
                }
            }
        } else if (val.getClass().isArray()) {
            int len = Array.getLength(val);
            for (int i = 0; i < len; i++) {
                Object item = Array.get(val, i);
                if (item != null && !item.toString().contains("@")) {
                    outNames.add(item.toString().trim());
                }
            }
        }
    }

    private Image loadSeedChooserArtwork() {
        String[] keys = {"choose_your_plants", "choose_plants", "seed_chooser", "plant_chooser", "chooser"};
        for (String key : keys) {
            Image img = AssetManager.getImage(key);
            if (img != null && !img.isError() && img.getWidth() > 0) {
                return img;
            }
        }

        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = GameView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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
            if (dir == null || !dir.exists() || !dir.isDirectory()) continue;
            File[] matches = dir.listFiles((d, name) -> {
                String lower = name.toLowerCase(Locale.ROOT);
                return lower.contains("choose") || lower.contains("chooser") || lower.contains("seed_select");
            });
            if (matches == null) continue;
            for (File f : matches) {
                try (FileInputStream fis = new FileInputStream(f)) {
                    Image img = new Image(fis);
                    if (!img.isError() && img.getWidth() > 0) {
                        return img;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private Pane drawVectorSeedChooserBoard(double w, double h) {
        Pane board = new Pane();
        Canvas canvas = new Canvas(w, h);
        GraphicsContext g = canvas.getGraphicsContext2D();

        g.setFill(Color.web("#7a3e16"));
        g.setStroke(Color.web("#2b1103"));
        g.setLineWidth(4.0);
        g.fillRoundRect(2, 2, w - 4, h - 4, 24, 24);
        g.strokeRoundRect(2, 2, w - 4, h - 4, 24, 24);

        g.setFill(Color.web("#9c5223"));
        g.fillRoundRect(8, 6, w - 16, h * 0.088, 16, 16);
        g.strokeRoundRect(8, 6, w - 16, h * 0.088, 16, 16);

        g.setFill(Color.web("#54280d"));
        g.fillRoundRect(12, h * 0.098, w - 24, h * 0.885, 16, 16);
        g.strokeRoundRect(12, h * 0.098, w - 24, h * 0.885, 16, 16);

        double gridX = w * 0.040;
        double gridY = h * 0.114;
        double gridW = w * 0.920;
        double gridH = h * 0.680;
        double colPitch = gridW / CHOOSER_COLS;
        double rowPitch = gridH / CHOOSER_ROWS;

        g.setFill(Color.web("#663414"));
        for (int r = 0; r < CHOOSER_ROWS; r++) {
            for (int c = 0; c < CHOOSER_COLS; c++) {
                double sx = gridX + c * colPitch + 4;
                double sy = gridY + r * rowPitch + 4;
                g.fillRoundRect(sx, sy, colPitch - 8, rowPitch - 8, 8, 8);
            }
        }

        board.getChildren().add(canvas);

        Label title = new Label("❖   CHOOSE YOUR PLANTS!   ❖");
        title.setLayoutX(0);
        title.setLayoutY(8);
        title.setPrefWidth(w);
        title.setAlignment(Pos.CENTER);
        title.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 25));
        title.setTextFill(Color.web("#facc15"));
        title.setEffect(createTextOutline());
        board.getChildren().add(title);

        return board;
    }

    // =========================================================================
    // CUSTOM SFX PLAYBACK
    // =========================================================================

    private void playSunPickupSound() {
        playCustomSfx("sun",
                "sun.mp3", "sun_pickup.mp3", "sun pickup.mp3", "sunpickup.mp3",
                "sun.wav", "sun_pickup.wav", "sun pickup.wav");
    }

    public static void playPeashooterShootSound() {
        playCustomSfx("peashooter shoots",
                "peashooter shoots.mp3", "peashooter_shoots.mp3", "peashootershoots.mp3",
                "peashooter_shoot.mp3", "peashooter shoot.mp3", "pea_shoot.mp3", "pea shoot.mp3", "shoot.mp3",
                "peashooter shoots.wav", "peashooter_shoots.wav");
    }

    public static void playPeaHitZombieSound() {
        playCustomSfx("pea hits zombie",
                "pea hits zombie.mp3", "pea_hits_zombie.mp3", "peahitszombie.mp3",
                "pea_hit.mp3", "pea hit.mp3", "peahit.mp3",
                "hit_zombie.mp3", "zombie_hit.mp3", "splat.mp3",
                "pea hits zombie.wav", "pea_hits_zombie.wav");
    }

    private static void playCustomSfx(String cacheKey, String... candidateNames) {
        if (SoundManager.isMuted()) return;

        double vol = SoundManager.getSfxVolume();
        if (vol <= 0.01) {
            vol = 0.85;
        }

        String uri = findCustomSfxUri(cacheKey, candidateNames);
        if (uri == null) {
            SoundManager.playSfx(cacheKey);
            return;
        }

        try {
            AudioClip clip = cachedSfxClips.get(cacheKey);
            if (clip == null) {
                clip = new AudioClip(uri);
                cachedSfxClips.put(cacheKey, clip);
            }
            clip.play(vol);
        } catch (Exception clipErr) {
            try {
                final double playVol = vol;
                Media media = new Media(uri);
                MediaPlayer player = new MediaPlayer(media);
                player.setVolume(playVol);
                player.setOnEndOfMedia(player::dispose);
                player.play();
            } catch (Exception mediaErr) {
                System.err.println("[CustomSfx] Failed to play " + uri + " -> " + mediaErr.getMessage());
            }
        }
    }

    private static String findCustomSfxUri(String cacheKey, String... names) {
        if (searchedSfxKeys.contains(cacheKey)) {
            return resolvedSfxUris.get(cacheKey);
        }
        searchedSfxKeys.add(cacheKey);

        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = GameView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            File cursor = new File(codeUri);
            for (int i = 0; i < 4 && cursor != null; i++) {
                for (String sub : new String[]{"sounds", "audio", "sfx", "music", "images"}) {
                    File dir = new File(cursor, sub);
                    if (dir.exists() && dir.isDirectory() && !searchDirs.contains(dir)) {
                        searchDirs.add(dir);
                    }
                }
                cursor = cursor.getParentFile();
            }
        } catch (Exception ignored) {
        }

        String[] folders = {
                "sounds", "audio", "sfx", "music", "data", "assets", "images",
                "src/sounds", "src/audio", "src/main/resources/sounds", "resources/sounds"
        };
        for (String folder : folders) {
            File dir = new File(folder);
            if (dir.exists() && dir.isDirectory() && !searchDirs.contains(dir)) {
                searchDirs.add(dir);
            }
        }
        searchDirs.add(new File("."));

        for (File dir : searchDirs) {
            for (String name : names) {
                File f = new File(dir, name);
                if (f.exists() && f.isFile()) {
                    String uri = f.toURI().toString();
                    resolvedSfxUris.put(cacheKey, uri);
                    System.out.println("[CustomSfx] Loaded '" + cacheKey + "' from: " + f.getAbsolutePath());
                    return uri;
                }
            }
        }

        for (String name : names) {
            for (String prefix : new String[]{"/sounds/", "/audio/", "/sfx/", "/images/", "/"}) {
                URL url = GameView.class.getResource(prefix + name);
                if (url != null) {
                    String uri = url.toExternalForm();
                    resolvedSfxUris.put(cacheKey, uri);
                    System.out.println("[CustomSfx] Loaded resource '" + cacheKey + "': " + uri);
                    return uri;
                }
            }
        }

        System.err.println("[CustomSfx] File not found for '" + cacheKey + "' (expected in sounds/: "
                + Arrays.toString(names) + ")");
        return null;
    }

    private Image loadLawnImage(String mapKey) {
        Image defaultLawn = AssetManager.getImage("lawn");
        int chapter = levelConfig.getChapter();

        // Priority lookup for Chapter 3 map (lawn3.jpg / lawn3.png) even before LevelConfig is updated
        if (chapter >= 3) {
            Image ch3Registered = AssetManager.getImage("lawn3");
            if (ch3Registered != null && !ch3Registered.isError() && ch3Registered.getWidth() > 0) {
                return ch3Registered;
            }
            Image ch3File = searchLawnFileByTokens("lawn3", "winterfell", "snow_lawn", "ice_lawn");
            if (ch3File != null) {
                return ch3File;
            }
        }

        if (mapKey != null && !mapKey.isEmpty() && !"lawn".equalsIgnoreCase(mapKey)) {
            Image registered = AssetManager.getImage(mapKey);
            if (registered != null && !registered.isError() && registered.getWidth() > 0) {
                return registered;
            }

            Image byKey = searchLawnFileByTokens(mapKey.toLowerCase(Locale.ROOT), "lawn2");
            if (byKey != null) {
                return byKey;
            }
        }

        if (defaultLawn != null) return defaultLawn;

        File f = new File("images/lawn.png");
        return f.exists() ? new Image(f.toURI().toString()) : null;
    }

    private Image searchLawnFileByTokens(String... tokens) {
        Image defaultLawn = AssetManager.getImage("lawn");
        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = GameView.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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

        if (defaultLawn != null && defaultLawn.getUrl() != null) {
            try {
                File lawnFile = new File(new URI(defaultLawn.getUrl()));
                File parent = lawnFile.getParentFile();
                if (parent != null && !searchDirs.contains(parent)) {
                    searchDirs.add(parent);
                }
            } catch (Exception ignored) {
            }
        }
        searchDirs.add(new File("images"));

        for (File dir : searchDirs) {
            if (dir == null || !dir.exists() || !dir.isDirectory()) continue;
            File[] matches = dir.listFiles((d, name) -> {
                String lower = name.toLowerCase(Locale.ROOT);
                for (String token : tokens) {
                    if (lower.contains(token)) return true;
                }
                return false;
            });
            if (matches == null) continue;

            for (File f : matches) {
                try (FileInputStream fis = new FileInputStream(f)) {
                    Image img = new Image(fis);
                    if (!img.isError() && img.getWidth() > 0) {
                        System.out.println("[Chapter Map Loaded] " + f.getAbsolutePath());
                        return img;
                    }
                    String reason = (img.getException() != null) ? img.getException().getMessage() : "unknown decode error";
                    System.err.println("[Chapter Map Decode Error] " + f.getAbsolutePath()
                            + " (" + inspectImageHeader(f) + ") -> " + reason);
                } catch (Exception ex) {
                    System.err.println("[Chapter Map IO Error] " + f.getAbsolutePath() + " -> " + ex.getMessage());
                }
            }
        }
        return null;
    }

    private String inspectImageHeader(File f) {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] header = new byte[12];
            int read = fis.read(header);
            if (read >= 12) {
                String riff = new String(header, 0, 4, StandardCharsets.US_ASCII);
                String webp = new String(header, 8, 4, StandardCharsets.US_ASCII);
                if ("RIFF".equals(riff) && "WEBP".equals(webp)) {
                    return "WebP container - open in MS Paint and Save As PNG";
                }
            }
            if (read >= 4 && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
                return "PNG header";
            }
            if (read >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8) {
                return "JPEG header";
            }
        } catch (Exception ignored) {
        }
        return "unrecognized header";
    }

    private double computeGrassX() {
        return hasLawnImage ? grassXRatio * GameConstants.WINDOW_WIDTH : 120.0;
    }

    private double computeGrassY() {
        return hasLawnImage ? grassYRatio * GameConstants.WINDOW_HEIGHT : 105.0;
    }

    private double computeGrassW() {
        return hasLawnImage ? grassWRatio * GameConstants.WINDOW_WIDTH : 783.0;
    }

    private double computeGrassH() {
        return hasLawnImage ? grassHRatio * GameConstants.WINDOW_HEIGHT : 495.0;
    }

    private String getIdleTileStyle(int r, int c) {
        if (debugGridVisible) {
            return "-fx-background-color: rgba(255, 0, 0, 0.08); -fx-border-color: rgba(255, 50, 50, 0.90); -fx-border-width: 1.5;";
        }
        return hasLawnImage
                ? "-fx-background-color: transparent;"
                : "-fx-background-color: " + (((r + c) % 2 == 0) ? "#59b327" : "#499c1d")
                  + "; -fx-border-color: rgba(255,255,255,0.08);";
    }

    private void applyLawnBounds() {
        double gx = computeGrassX();
        double gy = computeGrassY();
        double gw = computeGrassW();
        double gh = computeGrassH();
        currentGrassW = gw;
        currentGrassH = gh;

        double tileW = gw / GameConstants.COLS;
        double tileH = gh / GameConstants.ROWS;

        gridPane.setLayoutX(gx);
        gridPane.setLayoutY(gy);
        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                StackPane tile = tileCells[r][c];
                if (tile != null) {
                    tile.setPrefSize(tileW, tileH);
                    tile.setMinSize(tileW, tileH);
                    tile.setMaxSize(tileW, tileH);
                    tile.setStyle(getIdleTileStyle(r, c));
                }
            }
        }
        if (renderer != null) {
            renderer.updateLawnBounds(gx, gy, gw, gh);
        }
        if (debugReadoutLabel != null) {
            debugReadoutLabel.setText(String.format(Locale.US,
                    "GRID CALIBRATOR (F2 hide | Arrows: Move | A/D: Width | W/S: Height | Shift: Fine)%n"
                            + "X=%.4f  Y=%.4f  W=%.4f  H=%.4f",
                    grassXRatio, grassYRatio, grassWRatio, grassHRatio));
        }
    }

    private Pane buildFloatingHud() {
        Pane hudPane = new Pane();
        hudPane.setMinSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        hudPane.setPrefSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        hudPane.setMaxSize(GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        hudPane.setPickOnBounds(false);

        // 1. Floating Top-Left Seed Bank + Attached Shovel Slot
        HBox topLeftCluster = new HBox(0);
        topLeftCluster.setAlignment(Pos.CENTER_LEFT);
        topLeftCluster.setLayoutX(14);
        topLeftCluster.setLayoutY(6);

        seedBankTray = new HBox(6);
        seedBankTray.setAlignment(Pos.CENTER_LEFT);
        seedBankTray.setPadding(new Insets(5, 8, 5, 8));
        seedBankTray.setStyle("-fx-background-color: linear-gradient(to bottom, #9c5d27, #6d3a12);"
                + "-fx-background-radius: 10; -fx-border-color: #3d1e06; -fx-border-width: 3; -fx-border-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 10, 0, 0, 4);");

        VBox sunBox = new VBox(2);
        sunBox.setAlignment(Pos.CENTER);
        sunBox.setPrefSize(66, SEED_CARD_H);
        sunBox.setStyle("-fx-background-color: #f7ecd5; -fx-background-radius: 6;"
                + "-fx-border-color: #5c3a21; -fx-border-width: 2; -fx-border-radius: 6;");

        Image sunImg = AssetManager.getImage("sun");
        if (sunImg != null) {
            ImageView sunIcon = new ImageView(sunImg);
            sunIcon.setFitWidth(40);
            sunIcon.setFitHeight(40);
            sunIcon.setPreserveRatio(true);
            sunBox.getChildren().add(sunIcon);
        } else {
            Circle sunCircle = new Circle(15, Color.GOLD);
            sunCircle.setStroke(Color.DARKORANGE);
            sunCircle.setStrokeWidth(2.5);
            sunBox.getChildren().add(sunCircle);
        }

        sunLabel = new Label(String.valueOf(board.getSunBalance()));
        sunLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1c1917;");
        sunBox.getChildren().add(sunLabel);
        seedBankTray.getChildren().add(sunBox);

        deckSlotBoxes.clear();
        for (int i = 0; i < maxSeedSlots; i++) {
            StackPane slotBox = new StackPane();
            slotBox.setPrefSize(SEED_CARD_W, SEED_CARD_H);
            slotBox.setMinSize(SEED_CARD_W, SEED_CARD_H);
            slotBox.setMaxSize(SEED_CARD_W, SEED_CARD_H);
            slotBox.setStyle("-fx-background-color: #572c0e; -fx-background-radius: 6;"
                    + "-fx-border-color: #3a1a05; -fx-border-width: 1.5; -fx-border-radius: 6;");
            deckSlotBoxes.add(slotBox);
            seedBankTray.getChildren().add(slotBox);
        }

        shovelButton = new ToggleButton();
        shovelButton.setPrefSize(68, 78);
        Image shovelImg = AssetManager.getImage("shovel");
        if (shovelImg != null) {
            ImageView shovelIcon = new ImageView(shovelImg);
            shovelIcon.setFitWidth(46);
            shovelIcon.setFitHeight(46);
            shovelIcon.setPreserveRatio(true);
            shovelButton.setGraphic(shovelIcon);
        } else {
            shovelButton.setText("SHOVEL");
        }
        styleShovelButton(false);
        shovelButton.setOnAction(e -> {
            shovelMode = shovelButton.isSelected();
            if (shovelMode) clearPlantSelection();
            styleShovelButton(shovelMode);
        });

        topLeftCluster.getChildren().addAll(seedBankTray, shovelButton);

        // 2. Floating Top-Right PvZ Stone MENU Button
        Node menuButton = buildStoneMenuButton();
        menuButton.setLayoutX(GameConstants.WINDOW_WIDTH - 154);
        menuButton.setLayoutY(8);

        // 3. Floating Bottom-Right PvZ Wave Progress Meter
        waveMeterPane = buildPvzWaveMeter();
        waveMeterPane.setLayoutX(GameConstants.WINDOW_WIDTH - WAVE_BAR_W - 24);
        waveMeterPane.setLayoutY(GameConstants.WINDOW_HEIGHT - WAVE_BAR_H - 16);

        hudPane.getChildren().addAll(topLeftCluster, menuButton, waveMeterPane);
        return hudPane;
    }

    private Image loadSeedCardTemplate() {
        String[] keys = {"seed_card", "seed_packet", "card"};
        for (String key : keys) {
            Image img = AssetManager.getImage(key);
            if (img != null && !img.isError() && img.getWidth() > 0) {
                return img;
            }
        }

        String[] resPaths = {
                "/seed_card.jpeg", "/seed_card.jpg", "/seed_card.png",
                "/images/seed_card.jpeg", "/images/seed_card.jpg", "/images/seed_card.png"
        };
        for (String res : resPaths) {
            try (InputStream is = GameView.class.getResourceAsStream(res)) {
                if (is != null) {
                    Image img = new Image(is);
                    if (!img.isError() && img.getWidth() > 0) {
                        return img;
                    }
                }
            } catch (Exception ignored) {
            }
        }

        String[] filePaths = {
                "images/seed_card.jpeg", "images/seed_card.jpg", "images/seed_card.png",
                "src/images/seed_card.jpeg", "src/main/resources/images/seed_card.jpeg"
        };
        for (String path : filePaths) {
            File f = new File(path);
            if (f.exists()) {
                try (FileInputStream fis = new FileInputStream(f)) {
                    Image img = new Image(fis);
                    if (!img.isError() && img.getWidth() > 0) {
                        return img;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private static class BloomSeedPacket extends StackPane {
        private final PlantType plantType;
        private final double cardW;
        private final double cardH;
        private final Label costLabel;
        private final Rectangle dimOverlay;
        private final Rectangle cooldownCurtain;
        private final Rectangle selectionBorder;
        private final ColorAdjust hoverAdjust = new ColorAdjust();

        private boolean selected = false;
        private boolean affordable = true;
        private boolean onCooldown = false;
        private boolean chosenInDeck = false;
        private double maxCooldownSeen = 0.0;

        BloomSeedPacket(PlantType plantType, Image templateImg) {
            this(plantType, templateImg, SEED_CARD_W, SEED_CARD_H);
        }

        BloomSeedPacket(PlantType plantType, Image templateImg, double cardW, double cardH) {
            this.plantType = plantType;
            this.cardW = cardW;
            this.cardH = cardH;

            setPrefSize(cardW, cardH);
            setMinSize(cardW, cardH);
            setMaxSize(cardW, cardH);
            setCursor(Cursor.HAND);

            Rectangle clip = new Rectangle(cardW, cardH);
            clip.setArcWidth(8);
            clip.setArcHeight(8);
            setClip(clip);

            Pane cardCanvas = new Pane();
            cardCanvas.setPrefSize(cardW, cardH);
            cardCanvas.setMinSize(cardW, cardH);
            cardCanvas.setMaxSize(cardW, cardH);

            if (templateImg != null) {
                ImageView bgView = new ImageView(templateImg);
                bgView.setFitWidth(cardW);
                bgView.setFitHeight(cardH);
                bgView.setPreserveRatio(false);
                bgView.setSmooth(true);
                cardCanvas.getChildren().add(bgView);
            } else {
                Rectangle fallbackBg = new Rectangle(0, 0, cardW, cardH);
                fallbackBg.setFill(Color.web("#f3eedc"));
                fallbackBg.setStroke(Color.web("#4b6036"));
                fallbackBg.setStrokeWidth(2);
                cardCanvas.getChildren().add(fallbackBg);
            }

            double frameX = cardW * 0.065;
            double frameY = cardH * 0.125;
            double frameW = cardW * 0.870;
            double frameH = cardH * 0.625;

            StackPane plantSlot = new StackPane();
            plantSlot.setLayoutX(frameX);
            plantSlot.setLayoutY(frameY);
            plantSlot.setPrefSize(frameW, frameH);
            plantSlot.setAlignment(Pos.CENTER);

            Image plantImg = AssetManager.getImage(plantType.name().toLowerCase(Locale.ROOT));
            if (plantImg != null) {
                ImageView plantView = new ImageView(plantImg);
                String upper = plantType.name().toUpperCase(Locale.ROOT);
                double scale = upper.contains("WALLNUT") ? 0.78 : (upper.contains("PEASHOOTER") ? 0.82 : 0.85);
                plantView.setFitWidth(frameW * scale);
                plantView.setFitHeight(frameH * scale);
                plantView.setPreserveRatio(true);
                plantView.setSmooth(true);
                plantView.setEffect(new DropShadow(3, 0, 1.5, Color.rgb(0, 0, 0, 0.35)));
                plantSlot.getChildren().add(plantView);
            }
            cardCanvas.getChildren().add(plantSlot);

            StackPane costBox = new StackPane();
            costBox.setLayoutX(cardW * 0.06);
            costBox.setLayoutY(cardH * 0.79);
            costBox.setPrefSize(cardW * 0.57, cardH * 0.17);
            costBox.setAlignment(Pos.CENTER);

            costLabel = new Label(String.valueOf(plantType.getCost()));
            costLabel.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, Math.max(10.0, cardH * 0.14)));
            costLabel.setTextFill(Color.web("#1c1917"));
            costBox.getChildren().add(costLabel);
            cardCanvas.getChildren().add(costBox);

            dimOverlay = new Rectangle(cardW, cardH, Color.rgb(12, 14, 18, 0.52));
            dimOverlay.setVisible(false);
            dimOverlay.setMouseTransparent(true);

            cooldownCurtain = new Rectangle(cardW, 0, Color.rgb(0, 0, 0, 0.52));
            cooldownCurtain.setVisible(false);
            cooldownCurtain.setMouseTransparent(true);

            selectionBorder = new Rectangle(1.25, 1.25, cardW - 2.5, cardH - 2.5);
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
                if (affordable && !onCooldown && !chosenInDeck) {
                    hoverAdjust.setBrightness(0.10);
                }
            });
            setOnMouseExited(e -> hoverAdjust.setBrightness(0.0));
        }

        void setChosenInDeck(boolean chosen) {
            this.chosenInDeck = chosen;
            dimOverlay.setVisible(chosen);
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            selectionBorder.setVisible(selected);
            setTranslateY(selected ? -3.0 : 0.0);
            setEffect(selected ? new DropShadow(10, Color.web("#facc15")) : null);
        }

        boolean isSelected() {
            return selected;
        }

        void updateState(int sunBalance, double cooldownRemaining) {
            affordable = sunBalance >= plantType.getCost();
            onCooldown = cooldownRemaining > 0.001;

            if (onCooldown) {
                if (cooldownRemaining > maxCooldownSeen) {
                    maxCooldownSeen = cooldownRemaining;
                }
                double ratio = (maxCooldownSeen > 0.0)
                        ? Math.max(0.0, Math.min(1.0, cooldownRemaining / maxCooldownSeen))
                        : 0.0;
                cooldownCurtain.setHeight(cardH * ratio);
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
    }

    private Pane buildPvzWaveMeter() {
        Pane meterPane = new Pane();
        meterPane.setPrefSize(WAVE_BAR_W, WAVE_BAR_H);
        meterPane.setMouseTransparent(true);

        Rectangle trough = new Rectangle(4, 3, WAVE_BAR_W - 8, WAVE_BAR_H - 6);
        trough.setArcWidth(14);
        trough.setArcHeight(14);
        trough.setFill(Color.rgb(22, 20, 14, 0.88));
        trough.setStroke(Color.web("#4d4430"));
        trough.setStrokeWidth(3.0);
        trough.setEffect(new DropShadow(8, 0, 2, Color.rgb(0, 0, 0, 0.75)));

        waveFillRect = new Rectangle(0, WAVE_BAR_H - 10);
        waveFillRect.setLayoutX(WAVE_TRACK_RIGHT);
        waveFillRect.setLayoutY(5);
        waveFillRect.setArcWidth(4);
        waveFillRect.setArcHeight(4);
        waveFillRect.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#2ec928")),
                new Stop(0.28, Color.web("#b8ff5c")),
                new Stop(0.50, Color.web("#ffff99")),
                new Stop(0.75, Color.web("#45e03e")),
                new Stop(1.0, Color.web("#189c1e"))
        ));

        Node frameNode = buildWaveFrameOverlay();

        waveHeadNode = buildWaveZombieHead();
        waveHeadNode.setLayoutY((WAVE_BAR_H - WAVE_HEAD_SIZE) * 0.5);

        meterPane.getChildren().addAll(trough, waveFillRect, frameNode, waveHeadNode);
        updateWaveMeter(0.0);
        return meterPane;
    }

    private Node buildWaveFrameOverlay() {
        Image rawFrame = loadWaveAsset(
                new String[]{"wave_frame", "progress_bar", "wave_bar"},
                new String[]{"images/wave_frame.jpg", "images/wave_frame.png", "images/progress_bar.jpg", "images/progress_bar.png"}
        );
        if (rawFrame != null) {
            Image cleanFrame = cropTransparentMargins(stripAllBlackPixels(rawFrame, 0.045));
            ImageView frameView = new ImageView(cleanFrame);
            frameView.setFitWidth(WAVE_BAR_W);
            frameView.setFitHeight(WAVE_BAR_H);
            frameView.setPreserveRatio(false);
            frameView.setSmooth(true);
            return frameView;
        }

        Pane fallback = new Pane();
        fallback.setPrefSize(WAVE_BAR_W, WAVE_BAR_H);

        Rectangle border = new Rectangle(1, 1, WAVE_BAR_W - 2, WAVE_BAR_H - 2);
        border.setArcWidth(16);
        border.setArcHeight(16);
        border.setFill(Color.TRANSPARENT);
        border.setStroke(Color.web("#6b6248"));
        border.setStrokeWidth(3.5);

        Rectangle pole = new Rectangle(11, 4, 2.5, WAVE_BAR_H - 7);
        pole.setFill(Color.web("#a8a29e"));

        Polygon flag = new Polygon(13.5, 5.0, 29.0, 6.5, 28.0, 16.0, 13.5, 14.5);
        flag.setFill(Color.web("#dc2626"));
        flag.setStroke(Color.web("#7f1d1d"));
        flag.setStrokeWidth(1.0);

        fallback.getChildren().addAll(border, pole, flag);
        return fallback;
    }

    private Node buildWaveZombieHead() {
        Image rawHead = loadWaveAsset(
                new String[]{"wave_head", "zombie_head", "head"},
                new String[]{"images/wave_head.jpg", "images/wave_head.png", "images/zombie_head.jpg", "images/zombie_head.png"}
        );
        if (rawHead != null) {
            Image cleanHead = cropTransparentMargins(stripBlackBackground(rawHead));
            ImageView headView = new ImageView(cleanHead);
            headView.setFitWidth(WAVE_HEAD_SIZE);
            headView.setFitHeight(WAVE_HEAD_SIZE);
            headView.setPreserveRatio(true);
            headView.setSmooth(true);
            headView.setEffect(new DropShadow(5, 0, 2, Color.rgb(0, 0, 0, 0.85)));
            return headView;
        }

        StackPane fallbackHead = new StackPane();
        fallbackHead.setPrefSize(WAVE_HEAD_SIZE, WAVE_HEAD_SIZE);
        Circle skull = new Circle(13, Color.web("#8fa389"));
        skull.setStroke(Color.web("#1c241b"));
        skull.setStrokeWidth(2.0);
        fallbackHead.getChildren().add(skull);
        return fallbackHead;
    }

    private Image loadWaveAsset(String[] assetKeys, String[] filePaths) {
        for (String key : assetKeys) {
            Image img = AssetManager.getImage(key);
            if (img != null) return img;
        }
        for (String path : filePaths) {
            File f = new File(path);
            if (f.exists()) {
                return new Image(f.toURI().toString());
            }
        }
        return null;
    }

    private WritableImage stripAllBlackPixels(Image src, double threshold) {
        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        PixelReader reader = src.getPixelReader();
        WritableImage out = new WritableImage(w, h);
        if (reader == null || w <= 0 || h <= 0) return out;

        PixelWriter writer = out.getPixelWriter();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color c = reader.getColor(x, y);
                if (c.getOpacity() < 0.1 || (c.getRed() < threshold && c.getGreen() < threshold && c.getBlue() < threshold)) {
                    writer.setColor(x, y, Color.TRANSPARENT);
                } else {
                    writer.setColor(x, y, c);
                }
            }
        }
        return out;
    }

    private void updateWaveMeter(double progress) {
        if (waveFillRect == null || waveHeadNode == null) return;
        double clamped = Math.max(0.0, Math.min(1.0, progress));
        double fillW = clamped * WAVE_TRACK_W;
        double frontX = WAVE_TRACK_RIGHT - fillW;

        waveFillRect.setWidth(fillW);
        waveFillRect.setLayoutX(frontX);
        waveHeadNode.setLayoutX(frontX - (WAVE_HEAD_SIZE * 0.5));
    }

    private Node buildStoneMenuButton() {
        Image rawMenuImg = loadMenuButtonArtwork();
        if (rawMenuImg != null) {
            Image cleanImg = cropTransparentMargins(stripBlackBackground(rawMenuImg));
            ImageView btnView = new ImageView(cleanImg);
            btnView.setFitWidth(140);
            btnView.setFitHeight(50);
            btnView.setPreserveRatio(true);
            btnView.setSmooth(true);
            btnView.setCursor(Cursor.HAND);

            DropShadow shadow = new DropShadow(8, 0, 3, Color.rgb(0, 0, 0, 0.65));
            ColorAdjust hoverAdjust = new ColorAdjust();
            hoverAdjust.setInput(shadow);
            btnView.setEffect(hoverAdjust);

            btnView.setOnMouseEntered(e -> {
                hoverAdjust.setBrightness(0.14);
                btnView.setScaleX(1.03);
                btnView.setScaleY(1.03);
            });
            btnView.setOnMouseExited(e -> {
                hoverAdjust.setBrightness(0.0);
                btnView.setScaleX(1.0);
                btnView.setScaleY(1.0);
            });
            btnView.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    togglePause();
                }
            });
            return btnView;
        }

        StackPane fallbackBtn = new StackPane();
        fallbackBtn.setPrefSize(134, 46);
        fallbackBtn.setCursor(Cursor.HAND);
        fallbackBtn.setStyle("-fx-background-color: linear-gradient(to bottom, #8c92b0, #5c627d);"
                + "-fx-border-color: #1c1e29; -fx-border-width: 3; -fx-background-radius: 10; -fx-border-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.65), 8, 0, 0, 3);");

        Label lbl = new Label("Menu");
        lbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 24));
        lbl.setTextFill(Color.web("#4ade80"));
        lbl.setEffect(createTextOutline());
        fallbackBtn.getChildren().add(lbl);

        fallbackBtn.setOnMouseEntered(e -> lbl.setTextFill(Color.web("#86efac")));
        fallbackBtn.setOnMouseExited(e -> lbl.setTextFill(Color.web("#4ade80")));
        fallbackBtn.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                togglePause();
            }
        });
        return fallbackBtn;
    }

    private Image loadMenuButtonArtwork() {
        Image img = AssetManager.getImage("menu_btn");
        if (img != null) return img;
        img = AssetManager.getImage("menu");
        if (img != null) return img;

        String[] candidates = {
                "images/menu_btn.jpg",
                "images/menu_btn.png",
                "images/menu.jpg",
                "images/menu.png"
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists()) {
                return new Image(f.toURI().toString());
            }
        }
        return null;
    }

    private WritableImage stripBlackBackground(Image src) {
        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        PixelReader reader = src.getPixelReader();
        WritableImage out = new WritableImage(w, h);
        if (reader == null || w <= 0 || h <= 0) return out;

        PixelWriter writer = out.getPixelWriter();
        if (reader.getColor(0, 0).getOpacity() < 0.1) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    writer.setColor(x, y, reader.getColor(x, y));
                }
            }
            return out;
        }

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
            boolean isBlackBg = c.getRed() < 0.08 && c.getGreen() < 0.08 && c.getBlue() < 0.08;

            if (isBlackBg) {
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

    private Image cropTransparentMargins(WritableImage img) {
        int w = (int) img.getWidth();
        int h = (int) img.getHeight();
        PixelReader reader = img.getPixelReader();
        if (reader == null || w <= 0 || h <= 0) return img;

        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (reader.getColor(x, y).getOpacity() > 0.05) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX >= minX && maxY >= minY) {
            return new WritableImage(reader, minX, minY, maxX - minX + 1, maxY - minY + 1);
        }
        return img;
    }

    private void showGhostPreview(StackPane tile, PlantType type) {
        tile.getChildren().clear();
        double tileH = currentGrassH / GameConstants.ROWS;

        Image img = AssetManager.getImage(type.name().toLowerCase());
        if (img != null) {
            double hScale = EntityRenderer.getPlantHeightScale(type);
            ImageView ghost = new ImageView(img);
            ghost.setFitHeight(tileH * hScale);
            ghost.setPreserveRatio(true);
            ghost.setOpacity(0.52);
            ghost.setMouseTransparent(true);

            StackPane.setAlignment(ghost, Pos.BOTTOM_CENTER);
            StackPane.setMargin(ghost, new Insets(0, 0, tileH * (1.0 - EntityRenderer.PLANT_FOOT_Y_RATIO), 0));
            tile.getChildren().add(ghost);
        } else {
            Circle ghost = new Circle(tileH * 0.28, Color.rgb(134, 239, 172, 0.55));
            ghost.setMouseTransparent(true);
            tile.getChildren().add(ghost);
        }
    }

    private void clearAllGhostPreviews() {
        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                if (tileCells[r][c] != null) {
                    tileCells[r][c].getChildren().clear();
                }
            }
        }
    }

    private void styleShovelButton(boolean active) {
        if (active) {
            shovelButton.setStyle("-fx-background-color: linear-gradient(to bottom, #fca5a5, #ef4444);"
                    + "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 11px;"
                    + "-fx-border-color: #facc15; -fx-border-width: 3; -fx-background-radius: 0 10 10 0; -fx-border-radius: 0 10 10 0; -fx-cursor: hand;");
        } else {
            shovelButton.setStyle("-fx-background-color: linear-gradient(to bottom, #8c5220, #5c3310);"
                    + "-fx-text-fill: #fef3c7; -fx-font-weight: bold; -fx-font-size: 11px;"
                    + "-fx-border-color: #3d1e06; -fx-border-width: 3; -fx-background-radius: 0 10 10 0; -fx-border-radius: 0 10 10 0; -fx-cursor: hand;");
        }
    }

    private StackPane buildOverlayModal() {
        StackPane backdrop = new StackPane();
        backdrop.setStyle("-fx-background-color: rgba(0, 0, 0, 0.68);");
        backdrop.setVisible(false);

        final double modalW = 460.0;
        final double modalH = 476.0;

        Pane tombstoneCanvas = new Pane();
        tombstoneCanvas.setPrefSize(modalW, modalH);
        tombstoneCanvas.setMinSize(modalW, modalH);
        tombstoneCanvas.setMaxSize(modalW, modalH);

        Image menuArt = loadPauseMenuArtwork();
        usingCustomModalArtwork = (menuArt != null);

        if (usingCustomModalArtwork) {
            ImageView artView = new ImageView(stripCheckerboardBackground(menuArt));
            artView.setFitWidth(modalW);
            artView.setFitHeight(modalH);
            artView.setPreserveRatio(false);
            artView.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.85)));
            tombstoneCanvas.getChildren().add(artView);
        } else {
            tombstoneCanvas.getChildren().add(drawVectorPvzTombstone(modalW, modalH));
        }

        endStatusBanner = new Label("");
        endStatusBanner.setLayoutX(20);
        endStatusBanner.setLayoutY(-34);
        endStatusBanner.setPrefWidth(modalW - 40);
        endStatusBanner.setAlignment(Pos.CENTER);
        endStatusBanner.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 24));
        endStatusBanner.setTextFill(Color.web("#fef08a"));
        endStatusBanner.setEffect(createTextOutline());
        endStatusBanner.setVisible(false);
        tombstoneCanvas.getChildren().add(endStatusBanner);

        tombstoneCanvas.getChildren().add(createTombstoneSlider(
                224, 131, 138, musicLevel, !usingCustomModalArtwork,
                val -> {
                    musicLevel = val;
                    SoundManager.setMusicVolume(val);
                    if (musicLevel <= 0.02) {
                        SoundManager.pauseMusic();
                    } else if (!paused) {
                        SoundManager.resumeMusic();
                    }
                }
        ));

        tombstoneCanvas.getChildren().add(createTombstoneSlider(
                224, 159, 138, sfxLevel, !usingCustomModalArtwork,
                val -> {
                    sfxLevel = val;
                    SoundManager.setSfxVolume(val);
                    boolean shouldMute = (sfxLevel <= 0.02);
                    if (shouldMute != SoundManager.isMuted()) {
                        SoundManager.toggleMute();
                    }
                }
        ));

        tombstoneCanvas.getChildren().add(createStoneCheckbox(
                315, 174, 29, 28, accel3DEnabled, !usingCustomModalArtwork,
                checked -> {
                    accel3DEnabled = checked;
                    SoundManager.playSfx("points");
                }
        ));

        tombstoneCanvas.getChildren().add(createStoneCheckbox(
                315, 205, 29, 28, false, !usingCustomModalArtwork,
                checked -> {
                    SoundManager.playSfx("points");
                    if (root.getScene() != null && root.getScene().getWindow() instanceof Stage) {
                        ((Stage) root.getScene().getWindow()).setFullScreen(checked);
                    }
                }
        ));

        tombstoneCanvas.getChildren().addAll(
                createTombstoneActionButton("View Almanac", 125, 241, 210, 34, 18, usingCustomModalArtwork, () -> {
                    SoundManager.playSfx("points");
                    showAlmanacOverlay();
                }),
                createTombstoneActionButton("Restart Level", 125, 279, 210, 34, 18, usingCustomModalArtwork, () -> {
                    stopLoop();
                    app.showGame(currentUser, levelConfig);
                }),
                createTombstoneActionButton("Main Menu", 125, 318, 210, 34, 18, usingCustomModalArtwork, () -> {
                    stopLoop();
                    app.showMenu(currentUser);
                })
        );

        StackPane pedestalBtn = new StackPane();
        pedestalBtn.setLayoutX(62);
        pedestalBtn.setLayoutY(375);
        pedestalBtn.setPrefSize(336, 66);
        pedestalBtn.setCursor(Cursor.HAND);
        pedestalBtn.setStyle("-fx-background-color: transparent; -fx-background-radius: 12;");

        pedestalLabel = new Label("Back To Game");
        pedestalLabel.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 34));
        pedestalLabel.setTextFill(Color.web("#22ff22"));
        pedestalLabel.setEffect(createTextOutline());
        pedestalLabel.setVisible(!usingCustomModalArtwork);
        pedestalBtn.getChildren().add(pedestalLabel);

        pedestalAction = this::togglePause;

        pedestalBtn.setOnMouseEntered(e -> {
            pedestalBtn.setStyle("-fx-background-color: rgba(74, 222, 128, 0.14); -fx-background-radius: 12;");
            pedestalLabel.setTextFill(Color.web("#86efac"));
        });
        pedestalBtn.setOnMouseExited(e -> {
            pedestalBtn.setStyle("-fx-background-color: transparent; -fx-background-radius: 12;");
            pedestalLabel.setTextFill(Color.web("#22ff22"));
        });
        pedestalBtn.setOnMouseClicked(e -> {
            if (pedestalAction != null) pedestalAction.run();
        });

        tombstoneCanvas.getChildren().add(pedestalBtn);
        backdrop.getChildren().add(tombstoneCanvas);
        return backdrop;
    }

    private Pane createTombstoneSlider(double x, double centerY, double width, double initialVal,
                                       boolean drawTrack, java.util.function.DoubleConsumer onChange) {
        Pane sliderPane = new Pane();
        sliderPane.setLayoutX(x - 10);
        sliderPane.setLayoutY(centerY - 14);
        sliderPane.setPrefSize(width + 20, 28);
        sliderPane.setCursor(Cursor.HAND);

        if (drawTrack) {
            Rectangle groove = new Rectangle(10, 11, width, 6);
            groove.setArcWidth(6);
            groove.setArcHeight(6);
            groove.setFill(Color.web("#1e2029"));
            groove.setStroke(Color.web("#8b91a8"));
            groove.setStrokeWidth(1.2);
            sliderPane.getChildren().add(groove);
        }

        Polygon knob = new Polygon(
                0.0, -11.0,
                8.0, 2.0,
                6.0, 10.0,
                0.0, 12.0,
                -6.0, 10.0,
                -8.0, 2.0
        );
        knob.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#a5add1")),
                new Stop(1, Color.web("#5b6285"))));
        knob.setStroke(Color.web("#171923"));
        knob.setStrokeWidth(2.0);
        knob.setLayoutY(14);
        knob.setLayoutX(10 + initialVal * width);
        sliderPane.getChildren().add(knob);

        java.util.function.Consumer<Double> updateAt = mouseX -> {
            double clamped = Math.max(0.0, Math.min(width, mouseX - 10));
            knob.setLayoutX(10 + clamped);
            onChange.accept(clamped / width);
        };

        sliderPane.setOnMousePressed(e -> updateAt.accept(e.getX()));
        sliderPane.setOnMouseDragged(e -> updateAt.accept(e.getX()));
        return sliderPane;
    }

    private StackPane createStoneCheckbox(double x, double y, double width, double height, boolean initialChecked,
                                          boolean drawBox, java.util.function.Consumer<Boolean> onToggle) {
        StackPane box = new StackPane();
        box.setLayoutX(x);
        box.setLayoutY(y);
        box.setPrefSize(width, height);
        box.setAlignment(Pos.CENTER);
        box.setCursor(Cursor.HAND);
        if (drawBox) {
            box.setStyle("-fx-background-color: #252834; -fx-border-color: #8b91a8; -fx-border-width: 2.5; -fx-background-radius: 4; -fx-border-radius: 4;");
        } else {
            box.setStyle("-fx-background-color: transparent;");
        }

        Label checkMark = new Label("✓");
        checkMark.setPadding(new Insets(-2, 0, 0, 0));
        checkMark.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 19));
        checkMark.setTextFill(Color.web("#4ade80"));
        checkMark.setEffect(createTextOutline());
        checkMark.setVisible(initialChecked);
        box.getChildren().add(checkMark);

        box.setOnMouseClicked(e -> {
            boolean next = !checkMark.isVisible();
            checkMark.setVisible(next);
            onToggle.accept(next);
        });
        return box;
    }

    private StackPane createTombstoneActionButton(String text, double x, double y, double w, double h,
                                                  int fontSize, boolean usingArtwork, Runnable onClick) {
        StackPane btn = new StackPane();
        btn.setLayoutX(x);
        btn.setLayoutY(y);
        btn.setPrefSize(w, h);
        btn.setCursor(Cursor.HAND);

        if (usingArtwork) {
            btn.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
        } else {
            btn.setStyle("-fx-background-color: linear-gradient(to bottom, #7a819e, #545a73);"
                    + "-fx-border-color: #181a24; -fx-border-width: 2.2; -fx-background-radius: 6; -fx-border-radius: 6;");
        }

        Label lbl = new Label(text);
        lbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, fontSize));
        lbl.setTextFill(Color.web("#22ff22"));
        lbl.setEffect(createTextOutline());
        lbl.setVisible(!usingArtwork);
        btn.getChildren().add(lbl);

        btn.setOnMouseEntered(e -> {
            if (usingArtwork) {
                btn.setStyle("-fx-background-color: rgba(74, 222, 128, 0.16); -fx-background-radius: 6;");
            } else {
                btn.setStyle("-fx-background-color: linear-gradient(to bottom, #8d95b5, #636a87);"
                        + "-fx-border-color: #fef08a; -fx-border-width: 2.2; -fx-background-radius: 6; -fx-border-radius: 6;");
            }
            lbl.setTextFill(Color.web("#bbf7d0"));
        });
        btn.setOnMouseExited(e -> {
            if (usingArtwork) {
                btn.setStyle("-fx-background-color: transparent; -fx-background-radius: 6;");
            } else {
                btn.setStyle("-fx-background-color: linear-gradient(to bottom, #7a819e, #545a73);"
                        + "-fx-border-color: #181a24; -fx-border-width: 2.2; -fx-background-radius: 6; -fx-border-radius: 6;");
            }
            lbl.setTextFill(Color.web("#22ff22"));
        });
        btn.setOnMouseClicked(e -> onClick.run());
        return btn;
    }

    private void showAlmanacOverlay() {
        StackPane almanacDim = new StackPane();
        almanacDim.setStyle("-fx-background-color: rgba(0, 0, 0, 0.72);");

        VBox book = new VBox(12);
        book.setMaxWidth(560);
        book.setMaxHeight(440);
        book.setAlignment(Pos.CENTER);
        book.setPadding(new Insets(22, 28, 22, 28));
        book.setStyle("-fx-background-color: linear-gradient(to bottom, #fef3c7, #f5deb3);"
                + "-fx-border-color: #5c3310; -fx-border-width: 6;"
                + "-fx-background-radius: 16; -fx-border-radius: 16;"
                + "-fx-effect: dropshadow(gaussian, black, 20, 0.6, 0, 6);");

        Label title = new Label("SUBURBAN ALMANAC — PLANTS");
        title.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 24));
        title.setTextFill(Color.web("#5c3310"));

        VBox entries = new VBox(8);
        entries.getChildren().addAll(
                createAlmanacRow("sunflower", "Sunflower (50 Sun)", "Produces extra Sun energy every few seconds to fund your defense."),
                createAlmanacRow("peashooter", "Peashooter (100 Sun)", "Your frontline defender—fires peas down its lane whenever a zombie appears."),
                createAlmanacRow("wallnut", "Wall-nut (50 Sun)", "High-durability shell that blocks and stalls advancing zombies."),
                createAlmanacRow("cherry_bomb", "Cherry Bomb (150 Sun)", "Detonates on contact, blasting all zombies in a 3×3 area.")
        );

        Button closeBtn = new Button("CLOSE ALMANAC");
        closeBtn.setPrefWidth(200);
        closeBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #fef08a; -fx-font-weight: bold; -fx-font-size: 14px;"
                + "-fx-border-color: #14532d; -fx-border-width: 2.5; -fx-background-radius: 8; -fx-border-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> {
            SoundManager.playSfx("points");
            overlayModal.getChildren().remove(almanacDim);
        });

        book.getChildren().addAll(title, entries, closeBtn);
        almanacDim.getChildren().add(book);
        overlayModal.getChildren().add(almanacDim);
    }

    private HBox createAlmanacRow(String imageKey, String name, String desc) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 10, 6, 10));
        row.setStyle("-fx-background-color: rgba(120, 53, 15, 0.10); -fx-background-radius: 8; -fx-border-color: #b45309; -fx-border-radius: 8;");

        Image img = AssetManager.getImage(imageKey);
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(42);
            iv.setFitHeight(42);
            iv.setPreserveRatio(true);
            row.getChildren().add(iv);
        }

        VBox textCol = new VBox(2);
        Label nameLbl = new Label(name);
        nameLbl.setFont(Font.font("Trebuchet MS", FontWeight.EXTRA_BOLD, 13));
        nameLbl.setTextFill(Color.web("#451a03"));

        Label descLbl = new Label(desc);
        descLbl.setFont(Font.font("Trebuchet MS", FontWeight.NORMAL, 12));
        descLbl.setTextFill(Color.web("#78350f"));
        descLbl.setWrapText(true);

        textCol.getChildren().addAll(nameLbl, descLbl);
        row.getChildren().add(textCol);
        return row;
    }

    private Pane drawVectorPvzTombstone(double w, double h) {
        Pane p = new Pane();
        Canvas c = new Canvas(w, h);
        GraphicsContext g = c.getGraphicsContext2D();

        g.setFill(Color.web("#666c85"));
        g.setStroke(Color.web("#181a24"));
        g.setLineWidth(4.0);
        g.fillPolygon(new double[]{20, 440, 415, 45}, new double[]{456, 456, 362, 362}, 4);
        g.strokePolygon(new double[]{20, 440, 415, 45}, new double[]{456, 456, 362, 362}, 4);

        g.setFill(Color.web("#717791"));
        g.fillRoundRect(68, 62, 324, 304, 52, 52);
        g.strokeRoundRect(68, 62, 324, 304, 52, 52);

        g.fillOval(162, 12, 136, 86);
        g.strokeOval(162, 12, 136, 86);

        g.setFill(Color.web("#323645"));
        g.fillRoundRect(98, 114, 264, 242, 24, 24);
        g.strokeRoundRect(98, 114, 264, 242, 24, 24);

        p.getChildren().add(c);

        Label menuHeader = new Label("MENU");
        menuHeader.setLayoutX(130);
        menuHeader.setLayoutY(64);
        menuHeader.setPrefWidth(200);
        menuHeader.setAlignment(Pos.CENTER);
        menuHeader.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 34));
        menuHeader.setTextFill(Color.web("#9ca3bf"));
        menuHeader.setEffect(createTextOutline());

        Label musicLbl = new Label("Music");
        musicLbl.setLayoutX(112);
        musicLbl.setLayoutY(119);
        musicLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 17));
        musicLbl.setTextFill(Color.web("#c7cde0"));
        musicLbl.setEffect(createTextOutline());

        Label sfxLbl = new Label("Sound FX");
        sfxLbl.setLayoutX(112);
        sfxLbl.setLayoutY(147);
        sfxLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 17));
        sfxLbl.setTextFill(Color.web("#c7cde0"));
        sfxLbl.setEffect(createTextOutline());

        Label accelLbl = new Label("3D Acceleration");
        accelLbl.setLayoutX(132);
        accelLbl.setLayoutY(183);
        accelLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 16));
        accelLbl.setTextFill(Color.web("#c7cde0"));
        accelLbl.setEffect(createTextOutline());

        Label fullLbl = new Label("Full Screen");
        fullLbl.setLayoutX(168);
        fullLbl.setLayoutY(212);
        fullLbl.setFont(Font.font(pvzFontFamily, FontWeight.BOLD, 16));
        fullLbl.setTextFill(Color.web("#c7cde0"));
        fullLbl.setEffect(createTextOutline());

        p.getChildren().addAll(menuHeader, musicLbl, sfxLbl, accelLbl, fullLbl);
        return p;
    }

    private Image loadPauseMenuArtwork() {
        Image img = AssetManager.getImage("pause_menu");
        if (img != null) return img;

        String[] candidates = {
                "images/pause_menu.png",
                "images/pause_menu.jpg",
                "images/menu_modal.png",
                "images/menu_modal.jpg"
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists()) {
                return new Image(f.toURI().toString());
            }
        }
        return null;
    }

    private Image stripCheckerboardBackground(Image src) {
        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        PixelReader reader = src.getPixelReader();
        if (reader == null || w <= 0 || h <= 0) return src;

        if (reader.getColor(0, 0).getOpacity() < 0.1) return src;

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
            double maxC = Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()));
            double minC = Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue()));
            boolean isNeutralChecker = (maxC - minC) < 0.08 && minC > 0.72;

            if (isNeutralChecker) {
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

    private String resolvePvzFontFamily() {
        String[] folders = {"fonts", "data", "images"};
        for (String folderName : folders) {
            File dir = new File(folderName);
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> {
                    String lower = name.toLowerCase();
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

    private DropShadow createTextOutline() {
        DropShadow ds = new DropShadow();
        ds.setColor(Color.rgb(10, 12, 16, 0.95));
        ds.setRadius(2.0);
        ds.setSpread(0.85);
        ds.setOffsetX(1.2);
        ds.setOffsetY(1.5);
        return ds;
    }

    private void selectPlant(PlantType type) {
        if (board.getSunBalance() < type.getCost() || board.getCooldownRemaining(type) > 0.0) {
            SoundManager.playSfx("buzzer");
            return;
        }
        shovelMode = false;
        shovelButton.setSelected(false);
        styleShovelButton(false);

        if (selectedPlant == type) {
            clearPlantSelection();
        } else {
            selectedPlant = type;
            seedCards.forEach((t, card) -> card.setSelected(t == type));
        }
    }

    private void clearPlantSelection() {
        selectedPlant = null;
        seedCards.values().forEach(card -> card.setSelected(false));
        clearAllGhostPreviews();
    }

    private void clearAllSelections() {
        clearPlantSelection();
        shovelMode = false;
        shovelButton.setSelected(false);
        styleShovelButton(false);
    }

    private void handleTileClick(int row, int col, StackPane tile) {
        if (selectingSeeds || paused || board.getStatus() != GameBoard.GameStatus.PLAYING) return;

        if (shovelMode) {
            Plant existing = board.getPlant(row, col);
            if (existing != null) {
                renderer.markShoveled(existing);
                board.removePlant(row, col);
                SoundManager.playSfx("shovel");
                tile.setStyle(getIdleTileStyle(row, col));
                clearAllSelections();
            }
            return;
        }

        if (selectedPlant != null) {
            if (board.canPlace(selectedPlant, row, col)) {
                try {
                    board.placePlant(selectedPlant, row, col);
                    SoundManager.playSfx("plant");
                    tile.getChildren().clear();
                    tile.setStyle(getIdleTileStyle(row, col));
                    clearPlantSelection();
                } catch (InvalidPositionException ignored) {
                    SoundManager.playSfx("buzzer");
                }
            } else {
                SoundManager.playSfx("buzzer");
            }
        }
    }

    private void playReadySetPlantBanner() {
        SequentialTransition seq = new SequentialTransition(
                buildBannerStep("READY...", "#fef08a", 46, 550),
                buildBannerStep("SET...", "#fdba74", 52, 550),
                buildBannerStep("DAY " + levelConfig.getLevelCode() + ": PLANT!", "#ef4444", 54, 900)
        );
        seq.setOnFinished(e -> bannerLabel.setVisible(false));
        seq.play();
    }

    private void showWaveBanner(String message) {
        SoundManager.playSfx("hugewave");
        PauseTransition step = buildBannerStep(message, "#ef4444", 34, 2600);
        step.setOnFinished(e -> bannerLabel.setVisible(false));
        step.play();
    }

    private PauseTransition buildBannerStep(String text, String colorHex, int fontSize, int durationMs) {
        PauseTransition pt = new PauseTransition(Duration.millis(durationMs));
        pt.statusProperty().addListener((obs, oldStatus, newStatus) -> {
            if (newStatus == Animation.Status.RUNNING) {
                bannerLabel.setText(text);
                bannerLabel.setStyle("-fx-font-size: " + fontSize + "px; -fx-font-weight: bold; -fx-text-fill: " + colorHex + ";"
                        + "-fx-effect: dropshadow(gaussian, black, 10, 0.9, 0, 3);");
                bannerLabel.setVisible(true);
                bannerLabel.setScaleX(0.75);
                bannerLabel.setScaleY(0.75);
                ScaleTransition pop = new ScaleTransition(Duration.millis(180), bannerLabel);
                pop.setToX(1.0);
                pop.setToY(1.0);
                pop.play();
            }
        });
        return pt;
    }

    private void togglePause() {
        if (board.getStatus() != GameBoard.GameStatus.PLAYING) return;
        paused = !paused;
        lastFrameNanos = 0;
        if (paused) {
            SoundManager.pauseMusic();
            SoundManager.playSfx("pause");
        } else {
            SoundManager.playSfx("points");
            if (musicLevel > 0.02) {
                SoundManager.resumeMusic();
            }
        }
        endStatusBanner.setVisible(false);
        pedestalLabel.setText("Back To Game");
        pedestalLabel.setVisible(!usingCustomModalArtwork);
        pedestalAction = this::togglePause;
        overlayModal.setVisible(paused);
    }

 private void showVictoryModal() {
        stopLoop();
        clearAllSelections();

        LevelConfig nextLevel = LevelConfig.nextLevel(levelConfig);
        if (currentUser != null) {
            currentUser.setProgress(nextLevel.getChapter(), nextLevel.getStage());
        }
        SoundManager.playSfx("winmusic");

        int ch = levelConfig.getChapter();
        int st = levelConfig.getStage();
        String bannerText;
        if (ch == 1 && st == 5) {
            bannerText = "CHAPTER 1 COMPLETE! NEXT: DAY 2-1";
        } else if (ch == 2 && st == 5) {
            bannerText = "CHAPTER 2 COMPLETE! NEXT: DAY 3-1";
        } else if (ch == 3 && st == 5) {
            bannerText = "CHAPTER 3 COMPLETE! THE LONG NIGHT IS OVER!";
        } else {
            bannerText = "DAY " + levelConfig.getLevelCode() + " COMPLETED!";
        }

        endStatusBanner.setText(bannerText);
        endStatusBanner.setVisible(true);
        pedestalLabel.setText("Back To Game");
        pedestalLabel.setVisible(!usingCustomModalArtwork);
        pedestalAction = () -> app.showGame(currentUser, nextLevel);
        overlayModal.setVisible(true);
    }

    private void showDefeatModal() {
        stopLoop();
        clearAllSelections();
        SoundManager.playSfx("losemusic");

        endStatusBanner.setText("THE ZOMBIES ATE YOUR BRAINS!");
        endStatusBanner.setVisible(true);
        pedestalLabel.setText("Back To Game");
        pedestalLabel.setVisible(!usingCustomModalArtwork);
        pedestalAction = () -> app.showGame(currentUser, levelConfig);
        overlayModal.setVisible(true);
    }

    private void startLoop() {
        lastFrameNanos = 0;
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (paused || selectingSeeds) return;
                if (lastFrameNanos == 0) {
                    lastFrameNanos = now;
                    return;
                }
                double dt = Math.min((now - lastFrameNanos) / 1_000_000_000.0, 0.05);
                lastFrameNanos = now;

                board.update(dt);
                renderer.render(board);
                updateHud();
                updatePeaAudio();
                updateClickerAudio(dt);

                int announcedWave = board.getWaveManager().consumeWaveAnnouncement();
                if (announcedWave > 1) {
                    String banner = board.getWaveManager().getLastAnnouncedWaveBanner();
                    showWaveBanner(banner.isEmpty() ? ("WAVE " + announcedWave + "!") : banner);
                }

                if (board.getStatus() == GameBoard.GameStatus.WON) {
                    showVictoryModal();
                } else if (board.getStatus() == GameBoard.GameStatus.LOST) {
                    showDefeatModal();
                }
            }
        };
        gameLoop.start();
    }

    private void updatePeaAudio() {
        List<?> projectiles = getBoardProjectiles();
        if (projectiles == null) return;

        Set<Object> currentFrameSet = Collections.newSetFromMap(new IdentityHashMap<>());
        boolean shootPlayedThisFrame = false;

        for (Object proj : projectiles) {
            if (proj == null) continue;
            currentFrameSet.add(proj);
            double x = extractProjectileX(proj);

            if (!trackedPeas.containsKey(proj)) {
                if (!shootPlayedThisFrame) {
                    playPeashooterShootSound();
                    shootPlayedThisFrame = true;
                }
            }
            trackedPeas.put(proj, x);
        }

        boolean hitPlayedThisFrame = false;
        for (Map.Entry<Object, Double> entry : new ArrayList<>(trackedPeas.entrySet())) {
            Object proj = entry.getKey();
            if (!currentFrameSet.contains(proj)) {
                double lastX = entry.getValue();
                boolean hitOnLawn = Double.isNaN(lastX)
                        || ((lastX <= 15.0)
                        ? (lastX < GameConstants.COLS - 0.15)
                        : (lastX < GameConstants.WINDOW_WIDTH - 15.0));
                if (hitOnLawn && !hitPlayedThisFrame) {
                    playPeaHitZombieSound();
                    hitPlayedThisFrame = true;
                }
                trackedPeas.remove(proj);
            }
        }
    }

    private List<?> getBoardProjectiles() {
        if (!projectileSourceResolved) {
            projectileSourceResolved = true;
            Class<?> boardClass = board.getClass();

            for (String methodName : new String[]{
                    "getProjectiles", "getPeas", "getBullets", "getShots",
                    "getActiveProjectiles", "getActivePeas"
            }) {
                try {
                    projectileListGetter = boardClass.getMethod(methodName);
                    break;
                } catch (NoSuchMethodException ignored) {
                }
            }

            if (projectileListGetter == null) {
                for (Method m : boardClass.getDeclaredMethods()) {
                    if (m.getParameterCount() == 0 && List.class.isAssignableFrom(m.getReturnType())) {
                        String lower = m.getName().toLowerCase(Locale.ROOT);
                        if (lower.contains("pea") || lower.contains("proj") || lower.contains("bullet") || lower.contains("shot")) {
                            m.setAccessible(true);
                            projectileListGetter = m;
                            break;
                        }
                    }
                }
            }

            if (projectileListGetter == null) {
                for (Field f : boardClass.getDeclaredFields()) {
                    if (List.class.isAssignableFrom(f.getType())) {
                        String lower = f.getName().toLowerCase(Locale.ROOT);
                        if (lower.contains("pea") || lower.contains("proj") || lower.contains("bullet") || lower.contains("shot")) {
                            f.setAccessible(true);
                            projectileListField = f;
                            break;
                        }
                    }
                }
            }

            if (projectileListGetter == null && projectileListField == null) {
                System.err.println("[PeaAudio] Could not find projectile list on GameBoard.");
            }
        }

        try {
            Object res = null;
            if (projectileListGetter != null) {
                res = projectileListGetter.invoke(board);
            } else if (projectileListField != null) {
                res = projectileListField.get(board);
            }
            if (res instanceof List<?>) {
                return (List<?>) res;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private double extractProjectileX(Object proj) {
        Class<?> cls = proj.getClass();
        for (String getter : new String[]{"getX", "getCol", "getPosX", "getPositionX"}) {
            try {
                Object val = cls.getMethod(getter).invoke(proj);
                if (val instanceof Number) {
                    return ((Number) val).doubleValue();
                }
            } catch (Exception ignored) {
            }
        }
        for (String fieldName : new String[]{"x", "col", "posX"}) {
            try {
                Field f = cls.getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(proj);
                if (val instanceof Number) {
                    return ((Number) val).doubleValue();
                }
            } catch (Exception ignored) {
            }
        }
        return Double.NaN;
    }

    private void updateClickerAudio(double dt) {
        if (levelConfig.getChapter() != 2 || clickerSoundsPlayed >= maxClickerSoundsThisLevel) {
            return;
        }

        clickerSoundCooldown = Math.max(0.0, clickerSoundCooldown - dt);
        boolean activeClickerPresent = false;

        for (Object z : board.getZombies()) {
            if (!isClickerZombie(z)) continue;
            activeClickerPresent = true;

            if (seenClickers.add(z)) {
                boolean shouldPlay = !firstClickerHeard
                        || (clickerSoundCooldown <= 0.0
                        && ThreadLocalRandom.current().nextDouble() < CLICKER_SPAWN_SOUND_CHANCE);
                if (shouldPlay) {
                    firstClickerHeard = true;
                    clickerSoundsPlayed++;
                    clickerSoundCooldown = CLICKER_SOUND_MIN_INTERVAL;
                    SoundManager.playSfx("clicker");
                }
            }
        }

        seenClickers.retainAll(board.getZombies());

        if (activeClickerPresent
                && clickerSoundsPlayed < maxClickerSoundsThisLevel
                && clickerSoundCooldown <= 0.0
                && ThreadLocalRandom.current().nextDouble() < dt * 0.025) {
            clickerSoundsPlayed++;
            clickerSoundCooldown = CLICKER_SOUND_MIN_INTERVAL;
            SoundManager.playSfx("clicker");
        }
    }

    private boolean isClickerZombie(Object zombie) {
        if (zombie == null) return false;
        String className = zombie.getClass().getSimpleName().toUpperCase(Locale.ROOT);
        if (className.contains("CLICKER")) {
            return true;
        }
        try {
            Object typeObj = zombie.getClass().getMethod("getType").invoke(zombie);
            if (typeObj != null) {
                String typeName = typeObj.toString().toUpperCase(Locale.ROOT);
                if (typeName.contains("CLICKER")) {
                    return true;
                }
                if (levelConfig.getChapter() == 2
                        && (typeName.contains("BASIC") || typeName.contains("NORMAL") || typeName.contains("REGULAR"))) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return levelConfig.getChapter() == 2 && "ZOMBIE".equals(className);
    }

    private void updateHud() {
        WaveManager wm = board.getWaveManager();
        if (!firstZombieAnnounced && wm.getWaveSpawned() > 0) {
            firstZombieAnnounced = true;
            SoundManager.playSfx("zombies_coming");
        }

        sunLabel.setText(String.valueOf(board.getSunBalance()));
        updateWaveMeter(wm.getProgress());

        for (Map.Entry<PlantType, BloomSeedPacket> entry : seedCards.entrySet()) {
            PlantType type = entry.getKey();
            entry.getValue().updateState(board.getSunBalance(), board.getCooldownRemaining(type));
            if (selectedPlant == type && !entry.getValue().isSelected()) {
                selectedPlant = null;
            }
        }
    }

    public void stopLoop() {
        SoundManager.stopMusic();
        for (Timeline tl : previewIdleAnimations) {
            tl.stop();
        }
        previewIdleAnimations.clear();
        if (gameLoop != null) {
            gameLoop.stop();
        }
    }
}