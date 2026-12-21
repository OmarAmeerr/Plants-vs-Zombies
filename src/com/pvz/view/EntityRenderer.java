package com.pvz.view;

import com.pvz.model.board.GameBoard;
import com.pvz.model.core.Character;
import com.pvz.model.core.GameConstants;
import com.pvz.model.core.MainElement;
import com.pvz.model.plants.Plant;
import com.pvz.model.plants.PlantType;
import com.pvz.model.projectiles.LawnMower;
import com.pvz.model.projectiles.Pea;
import com.pvz.model.projectiles.Sun;
import com.pvz.model.zombies.Zombie;
import com.pvz.model.zombies.ZombieType;
import javafx.animation.*;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.util.*;
import java.util.function.Consumer;

public class EntityRenderer {
    // Tile-relative baselines (0.0 = top of tile, 1.0 = bottom of tile)
    public static final double PLANT_FOOT_Y_RATIO = 0.94;

    private static final double ZOMBIE_FOOT_Y_RATIO = 1.00;
    private static final double ZOMBIE_HEIGHT_SCALE = 1.80;
    private static final double ZOMBIE_OFFSET_X_RATIO = 0.0;

    // Compensates for transparent top/bottom padding in clicker_walk_B.gif so size & lane feet match standard zombies
    private static final double CLICKER_FOOT_Y_RATIO = 1.36;
    private static final double CLICKER_HEIGHT_SCALE = 2.20;

    // Compensates for transparent top/bottom padding in ice_zombie_walk_slow_transparent.gif
    private static final double WHITE_WALKER_FOOT_Y_RATIO = 1.08;
    private static final double WHITE_WALKER_HEIGHT_SCALE = 1.95;

    private static final double MOWER_FOOT_Y_RATIO = 0.92;
    private static final double MOWER_HEIGHT_SCALE = 0.80;

    private static final double PEA_MOUTH_Y_RATIO = 0.30;
    private static final double PEA_SIZE_SCALE = 0.30;

    private static final double SUN_VIS_SIZE = 62.0;

    private static final ColorAdjust CHILL_EFFECT = new ColorAdjust(0.55, 0.35, 0.08, 0.0);
    private static final ColorAdjust CHARRED_EFFECT = new ColorAdjust(0.0, -1.0, -0.90, 0.0);
    private static final double CHARRED_HEIGHT_RATIO = 0.80;   // Matches Burnt_Zombie.gif visible height to zombie_default.gif
    private static final double CHARRED_OFFSET_X_RATIO = 0.16; // Shifts charred body right to match zombie_default.gif's left padding
    private static final Map<String, Image> fallbackSpriteCache = new HashMap<>();

    public static double getPlantHeightScale(PlantType type) {
        switch (type) {
            case PEASHOOTER:  return 1.32;
            case SNOW_PEA:    return 0.92;
            case SUNFLOWER:   return 0.90;
            case WALLNUT:     return 0.94;
            case CHERRY_BOMB: return 1.12;
            default:          return 1.00;
        }
    }

    private static class RenderNode {
        final Node root;
        final ImageView imageView;
        final int laneRow;
        final double widthScale;
        final double heightScale;
        final boolean anchorBottom;
        final double anchorYRatio;
        final double offsetXRatio;
        double visWidth;
        double visHeight;
        String spriteKey;
        double lastHealth;
        double lastX;
        boolean mowerSoundPlayed;

        RenderNode(Node root, ImageView imageView, int laneRow,
                   double visWidth, double visHeight,
                   double widthScale, double heightScale,
                   boolean anchorBottom, double anchorYRatio, double offsetXRatio,
                   String spriteKey, double initialHealth, double initialX) {
            this.root = root;
            this.imageView = imageView;
            this.laneRow = laneRow;
            this.visWidth = visWidth;
            this.visHeight = visHeight;
            this.widthScale = widthScale;
            this.heightScale = heightScale;
            this.anchorBottom = anchorBottom;
            this.anchorYRatio = anchorYRatio;
            this.offsetXRatio = offsetXRatio;
            this.spriteKey = spriteKey;
            this.lastHealth = initialHealth;
            this.lastX = initialX;
        }
    }

    private final Pane[] laneLayers = new Pane[GameConstants.ROWS];
    private final Pane fxLayer;
    private final Pane sunLayer;
    private double grassX;
    private double grassY;
    private double grassW;
    private double grassH;
    private final double sunTargetX;
    private final double sunTargetY;
    private final Consumer<Sun> onSunClicked;

    private final Map<MainElement, RenderNode> entityNodes = new IdentityHashMap<>();
    private final Map<Sun, Node> sunNodes = new IdentityHashMap<>();
    private final Set<Plant> shoveledPlants = Collections.newSetFromMap(new IdentityHashMap<>());

    public EntityRenderer(Pane entityLayer, Pane sunLayer,
                          double grassX, double grassY, double grassW, double grassH,
                          double sunTargetX, double sunTargetY,
                          Consumer<Sun> onSunClicked) {
        this.sunLayer = sunLayer;
        this.grassX = grassX;
        this.grassY = grassY;
        this.grassW = grassW;
        this.grassH = grassH;
        this.sunTargetX = sunTargetX;
        this.sunTargetY = sunTargetY;
        this.onSunClicked = onSunClicked;

        for (int r = 0; r < GameConstants.ROWS; r++) {
            laneLayers[r] = new Pane();
            laneLayers[r].setMouseTransparent(true);
            entityLayer.getChildren().add(laneLayers[r]);
        }

        fxLayer = new Pane();
        fxLayer.setMouseTransparent(true);
        entityLayer.getChildren().add(fxLayer);
    }

    public void updateLawnBounds(double grassX, double grassY, double grassW, double grassH) {
        this.grassX = grassX;
        this.grassY = grassY;
        this.grassW = grassW;
        this.grassH = grassH;

        double tileH = getTileH();
        for (RenderNode rn : entityNodes.values()) {
            rn.visHeight = tileH * rn.heightScale;
            rn.visWidth = rn.visHeight;
            if (rn.imageView != null) {
                rn.imageView.setFitWidth(0);
                rn.imageView.setFitHeight(rn.visHeight);
            }
        }
    }

    public void markShoveled(Plant plant) {
        if (plant != null) {
            shoveledPlants.add(plant);
        }
    }

    public void render(GameBoard board) {
        Set<MainElement> aliveEntities = Collections.newSetFromMap(new IdentityHashMap<>());
        Plant[][] grid = board.getGrid();

        // 1. Plants
        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                Plant plant = grid[r][c];
                if (plant != null && plant.isAlive()) {
                    aliveEntities.add(plant);
                    syncEntity(plant);
                }
            }
        }

        // 2. LawnMowers
        for (LawnMower mower : board.getMowers()) {
            if (mower != null && mower.isActive()) {
                aliveEntities.add(mower);
                syncEntity(mower);
            }
        }

        // 3. Zombies
        boolean anyZombieEating = false;
        for (Zombie zombie : board.getZombies()) {
            if (zombie.isAlive()) {
                aliveEntities.add(zombie);
                if (syncZombie(zombie, grid)) {
                    anyZombieEating = true;
                }
            }
        }
        if (anyZombieEating) {
            SoundManager.playSfxThrottled("chomp", 650);
        }

        // 4. Peas
        for (Pea pea : board.getPeas()) {
            if (pea.isActive()) {
                aliveEntities.add(pea);
                syncEntity(pea);
            }
        }

        // Remove dead/inactive nodes and trigger explosion/death effects
        entityNodes.entrySet().removeIf(entry -> {
            MainElement el = entry.getKey();
            if (!aliveEntities.contains(el)) {
                RenderNode rn = entry.getValue();
                laneLayers[rn.laneRow].getChildren().remove(rn.root);

                double tileH = getTileH();
                double rowTopY = grassY + rn.laneRow * tileH;

                if (el instanceof Plant) {
                    Plant plant = (Plant) el;
                    if (plant.getType() == PlantType.CHERRY_BOMB) {
if (!shoveledPlants.remove(plant)) {
                            spawnBoomEffect(toScreenX(plant), rowTopY + tileH * 0.30);
                            SoundManager.playSfx("cherrybomb");
                        }
                    } else {
                        shoveledPlants.remove(plant);
                    }
                } else if (el instanceof Zombie) {
                    Zombie zombie = (Zombie) el;
                    if (zombie.getX() > -40) {
                        double footY = rowTopY + rn.anchorYRatio * tileH;
                        if (zombie.isCharred()) {
                            spawnZombieCharredEffect(toScreenX(zombie), footY, rn);
                        } else {
                            spawnZombieDeathEffect(toScreenX(zombie), footY, rn.visWidth, rn.visHeight);
                        }
                    }
                }
                return true;
            }
            return false;
        });

        // 5. Suns
        Set<Sun> aliveSuns = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Sun sun : board.getSuns()) {
            if (sun.isActive()) {
                aliveSuns.add(sun);
                Node node = sunNodes.computeIfAbsent(sun, this::createSunNode);
                node.setLayoutX(toScreenX(sun) - SUN_VIS_SIZE / 2.0);
                node.setLayoutY(toScreenY(sun) - SUN_VIS_SIZE / 2.0);
            }
        }

        sunNodes.entrySet().removeIf(entry -> {
            if (!aliveSuns.contains(entry.getKey())) {
                sunLayer.getChildren().remove(entry.getValue());
                return true;
            }
            return false;
        });
    }

    public void clear() {
        for (Pane lane : laneLayers) {
            lane.getChildren().clear();
        }
        fxLayer.getChildren().clear();
        sunLayer.getChildren().clear();
        entityNodes.clear();
        sunNodes.clear();
        shoveledPlants.clear();
    }

    private void syncEntity(MainElement element) {
        RenderNode rn = entityNodes.computeIfAbsent(element, this::createEntityNode);
        positionNode(element, rn);

        if (element instanceof Plant) {
            Plant plant = (Plant) element;
            if (plant.getType() == PlantType.WALLNUT) {
                double hpRatio = (double) plant.getHealth() / plant.getMaxHealth();
                String desiredKey = (hpRatio <= 0.33) ? "wallnut_cracked2"
                        : (hpRatio <= 0.66) ? "wallnut_cracked1" : "wallnut";
                swapSpriteIfChanged(rn, desiredKey);
            }
        } else if (element instanceof LawnMower) {
            LawnMower mower = (LawnMower) element;
            if (!rn.mowerSoundPlayed && mower.getX() > rn.lastX + 1.0) {
                rn.mowerSoundPlayed = true;
                SoundManager.playSfx("lawnmower");
            }
            rn.lastX = mower.getX();
        }

        if (element instanceof Character) {
            Character ch = (Character) element;
            if (ch.getHealth() < rn.lastHealth) {
                flashHit(rn.root);
            }
            rn.lastHealth = ch.getHealth();
        }
    }

    private boolean syncZombie(Zombie zombie, Plant[][] grid) {
        RenderNode rn = entityNodes.computeIfAbsent(zombie, z -> {
            SoundManager.playSfxThrottled("groan", 3500);
            return createEntityNode(z);
        });

        boolean eating = isZombieEating(zombie, rn.laneRow, grid);
        boolean armorBroken = (zombie.getType() != ZombieType.CLICKER
                && zombie.getType() != ZombieType.WHITE_WALKER
                && zombie.getMaxHealth() > 150
                && zombie.getHealth() <= 100);
        String baseKey = armorBroken ? "zombie_default" : "zombie_" + zombie.getType().name().toLowerCase();
        String desiredKey = eating ? baseKey + "_eat" : baseKey;

        if (resolveSpriteImage(desiredKey) != null) {
            swapSpriteIfChanged(rn, desiredKey);
        } else {
            swapSpriteIfChanged(rn, baseKey);
        }

        positionNode(zombie, rn);

        if (rn.root.getEffect() == null || rn.root.getEffect() == CHILL_EFFECT) {
            rn.root.setEffect(zombie.isChilled() ? CHILL_EFFECT : null);
        }

        if (zombie.getHealth() < rn.lastHealth) {
            double dmg = rn.lastHealth - zombie.getHealth();
            flashHit(rn.root, zombie.isChilled());
            if (dmg <= 40) {
                SoundManager.playSfxThrottled("splat", 70);
                double tileH = getTileH();
                double splatY = grassY + rn.laneRow * tileH + tileH * PEA_MOUTH_Y_RATIO;
                spawnPeaSplatEffect(toScreenX(zombie) - getTileW() * 0.10, splatY, zombie.isChilled());
            }
            rn.lastHealth = zombie.getHealth();
        }
        return eating;
    }

    private boolean isZombieEating(Zombie zombie, int row, Plant[][] grid) {
        if (row < 0 || row >= GameConstants.ROWS) return false;
        for (int c = 0; c < GameConstants.COLS; c++) {
            Plant plant = grid[row][c];
            if (plant != null && plant.isAlive()) {
                boolean horizontalTouch = zombie.getX() <= plant.getX() + plant.getWidth() + 8
                        && zombie.getX() + zombie.getWidth() >= plant.getX() - 4;
                if (horizontalTouch) {
                    return true;
                }
            }
        }
        return false;
    }

    private int computeRow(MainElement el) {
        int r = (int) ((el.getY() + el.getHeight() / 2.0) / GameConstants.TILE_HEIGHT);
        return Math.max(0, Math.min(GameConstants.ROWS - 1, r));
    }

    private double getTileW() {
        return grassW / GameConstants.COLS;
    }

    private double getTileH() {
        return grassH / GameConstants.ROWS;
    }

    private void positionNode(MainElement element, RenderNode rn) {
        double tileW = getTileW();
        double tileH = getTileH();

        Bounds bounds = rn.root.getLayoutBounds();
        double actualW = (bounds.getWidth() > 0) ? bounds.getWidth() : rn.visWidth;
        double actualH = (bounds.getHeight() > 0) ? bounds.getHeight() : rn.visHeight;

        double anchorX = toScreenX(element) + rn.offsetXRatio * tileW;
        double rowTopY = grassY + rn.laneRow * tileH;

        rn.root.setLayoutX(anchorX - actualW / 2.0);
        if (rn.anchorBottom) {
            double footY = rowTopY + rn.anchorYRatio * tileH;
            rn.root.setLayoutY(footY - actualH);
        } else {
            double centerY = rowTopY + rn.anchorYRatio * tileH;
            rn.root.setLayoutY(centerY - actualH / 2.0);
        }
    }

    private double toScreenX(MainElement el) {
        double scaleX = grassW / GameConstants.LAWN_WIDTH;
        return grassX + (el.getX() + el.getWidth() / 2.0) * scaleX;
    }

    private double toScreenY(MainElement el) {
        double scaleY = grassH / GameConstants.LAWN_HEIGHT;
        return grassY + (el.getY() + el.getHeight() / 2.0) * scaleY;
    }

    private RenderNode createEntityNode(MainElement element) {
        int row = computeRow(element);
        RenderNode rn;
        if (element instanceof Plant) {
            rn = buildPlantNode((Plant) element, row);
        } else if (element instanceof Zombie) {
            rn = buildZombieNode((Zombie) element, row);
        } else if (element instanceof Pea) {
            rn = buildPeaNode((Pea) element, row);
        } else if (element instanceof LawnMower) {
            rn = buildMowerNode((LawnMower) element, row);
        } else {
            rn = new RenderNode(new Rectangle(30, 30, Color.MAGENTA), null, row,
                    30, 30, 0.3, 0.3, false, 0.5, 0.0, "", 0, element.getX());
        }
        laneLayers[rn.laneRow].getChildren().add(rn.root);
        return rn;
    }

    private RenderNode buildPlantNode(Plant plant, int row) {
        boolean isCherry = (plant.getType() == PlantType.CHERRY_BOMB);
        double hScale = isCherry ? 1.30 : getPlantHeightScale(plant.getType());
        double visH = getTileH() * hScale;
        String key = isCherry ? "plants/cherry/explode" : plant.getType().name().toLowerCase();

        ImageView iv;
        if (isCherry) {
            Image freshExplode = AssetManager.getFreshImage(key);
            if (freshExplode != null) {
                iv = new ImageView(freshExplode);
                iv.setFitHeight(visH);
                iv.setPreserveRatio(true);
            } else {
                iv = null;
            }
        } else {
            iv = trySprite(key, visH);
        }

        Node root;
        if (iv != null) {
            root = iv;
        } else {
            StackPane fallback = new StackPane();
            Circle body = new Circle(visH * 0.35);
            body.setStroke(Color.rgb(20, 40, 20));
            body.setStrokeWidth(2);
            String tag;
            switch (plant.getType()) {
                case SUNFLOWER:
                    body.setFill(Color.GOLD);
                    tag = "SUN";
                    break;
                case PEASHOOTER:
                    body.setFill(Color.LIMEGREEN);
                    tag = "PEA";
                    break;
                case SNOW_PEA:
                    body.setFill(Color.DEEPSKYBLUE);
                    tag = "ICE";
                    break;
                case WALLNUT:
                    body.setFill(Color.SADDLEBROWN);
                    tag = "NUT";
                    break;
                case CHERRY_BOMB:
                    body.setFill(Color.CRIMSON);
                    tag = "BOMB";
                    break;
                default:
                    body.setFill(Color.GREEN);
                    tag = "PLT";
                    break;
            }
            Label lbl = new Label(tag);
            lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: white;");
            fallback.getChildren().addAll(body, lbl);
            root = fallback;
        }

        return new RenderNode(root, iv, row, visH, visH, hScale, hScale,
                true, PLANT_FOOT_Y_RATIO, 0.0, key, plant.getHealth(), plant.getX());
    }

    private RenderNode buildZombieNode(Zombie zombie, int row) {
        boolean isClicker = (zombie.getType() == ZombieType.CLICKER);
        boolean isWhiteWalker = (zombie.getType() == ZombieType.WHITE_WALKER);
        double hScale = isClicker ? CLICKER_HEIGHT_SCALE
                : (isWhiteWalker ? WHITE_WALKER_HEIGHT_SCALE : ZOMBIE_HEIGHT_SCALE);
        double footYRatio = isClicker ? CLICKER_FOOT_Y_RATIO
                : (isWhiteWalker ? WHITE_WALKER_FOOT_Y_RATIO : ZOMBIE_FOOT_Y_RATIO);
        double visH = getTileH() * hScale;
        String key = "zombie_" + zombie.getType().name().toLowerCase();
        ImageView iv = trySprite(key, visH);

        Node root;
        if (iv != null) {
            root = iv;
        } else {
            StackPane fallback = new StackPane();
            Color fallbackColor = isWhiteWalker ? Color.STEELBLUE
                    : (isClicker ? Color.SIENNA : Color.OLIVEDRAB);
            Rectangle rect = new Rectangle(42, 68, fallbackColor);
            rect.setArcWidth(10);
            rect.setArcHeight(10);
            rect.setStroke(Color.DARKSLATEGRAY);
            rect.setStrokeWidth(2);
            Label lbl = new Label(zombie.getType().name().substring(0, 1));
            lbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: white;");
            fallback.getChildren().addAll(rect, lbl);
            if (zombie.getType().name().equals("CONE")) {
                Polygon cone = new Polygon(14.0, 0.0, 0.0, 16.0, 28.0, 16.0);
                cone.setFill(Color.DARKORANGE);
                cone.setTranslateY(-40);
                fallback.getChildren().add(cone);
            }
            root = fallback;
        }

        return new RenderNode(root, iv, row, visH, visH, hScale, hScale,
                true, footYRatio, ZOMBIE_OFFSET_X_RATIO, key, zombie.getHealth(), zombie.getX());
    }

    private RenderNode buildPeaNode(Pea pea, int row) {
        double visSize = getTileH() * PEA_SIZE_SCALE;
        String key = pea.isFrozen() ? "frozen_pea" : "pea";
        ImageView iv = trySprite(key, visSize);
        Node root = iv;
        if (root == null) {
            Circle c = new Circle(visSize / 2.0, pea.isFrozen() ? Color.DEEPSKYBLUE : Color.CHARTREUSE);
            c.setStroke(pea.isFrozen() ? Color.DODGERBLUE : Color.DARKGREEN);
            c.setStrokeWidth(2);
            root = c;
        }
        return new RenderNode(root, iv, row, visSize, visSize, PEA_SIZE_SCALE, PEA_SIZE_SCALE,
                false, PEA_MOUTH_Y_RATIO, 0.0, key, 0, pea.getX());
    }

    private RenderNode buildMowerNode(LawnMower mower, int row) {
        double visH = getTileH() * MOWER_HEIGHT_SCALE;
        ImageView iv = trySprite("lawnmower", visH);
        Node root = iv;
        if (root == null) {
            StackPane sp = new StackPane();
            Rectangle body = new Rectangle(visH * 1.1, visH * 0.78, Color.FIREBRICK);
            body.setArcWidth(10);
            body.setArcHeight(10);
            body.setStroke(Color.BLACK);
            body.setStrokeWidth(2);
            Label lbl = new Label("MOW");
            lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: white;");
            sp.getChildren().addAll(body, lbl);
            root = sp;
        }
        return new RenderNode(root, iv, row, visH, visH, MOWER_HEIGHT_SCALE, MOWER_HEIGHT_SCALE,
                true, MOWER_FOOT_Y_RATIO, 0.0, "lawnmower", 0, mower.getX());
    }

    private Node createSunNode(Sun sun) {
        ImageView iv = trySprite("sun", SUN_VIS_SIZE, SUN_VIS_SIZE);
        StackPane container = new StackPane();
        container.setPrefSize(SUN_VIS_SIZE, SUN_VIS_SIZE);
        if (iv != null) {
            container.getChildren().add(iv);
        } else {
            Circle outer = new Circle(SUN_VIS_SIZE / 2.0, Color.GOLD);
            outer.setStroke(Color.ORANGE);
            outer.setStrokeWidth(3);
            Label lbl = new Label("+" + sun.getValue());
            lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #78350f;");
            container.getChildren().addAll(outer, lbl);
        }
        container.setStyle("-fx-cursor: hand;");
        container.setOnMouseClicked(e -> {
            e.consume();
            SoundManager.playSfx("points");
            onSunClicked.accept(sun);

            sunNodes.remove(sun);
            container.setMouseTransparent(true);
            animateSunFlyToCounter(container);
        });
        sunLayer.getChildren().add(container);
        return container;
    }

    private void animateSunFlyToCounter(Node sunNode) {
        double dx = (sunTargetX - SUN_VIS_SIZE / 2.0) - sunNode.getLayoutX();
        double dy = (sunTargetY - SUN_VIS_SIZE / 2.0) - sunNode.getLayoutY();

        TranslateTransition move = new TranslateTransition(Duration.millis(420), sunNode);
        move.setByX(dx);
        move.setByY(dy);
        move.setInterpolator(Interpolator.EASE_IN);

        ScaleTransition shrink = new ScaleTransition(Duration.millis(420), sunNode);
        shrink.setToX(0.45);
        shrink.setToY(0.45);

        FadeTransition fade = new FadeTransition(Duration.millis(420), sunNode);
        fade.setFromValue(1.0);
        fade.setToValue(0.2);

        ParallelTransition anim = new ParallelTransition(move, shrink, fade);
        anim.setOnFinished(ev -> sunLayer.getChildren().remove(sunNode));
        anim.play();
    }

    private void swapSpriteIfChanged(RenderNode rn, String newKey) {
        if (rn.imageView == null || newKey.equals(rn.spriteKey)) return;
        Image img = resolveSpriteImage(newKey);
        if (img != null) {
            rn.imageView.setImage(img);
            rn.spriteKey = newKey;
        }
    }

    private void flashHit(Node node) {
        flashHit(node, false);
    }

    private void flashHit(Node node, boolean keepChill) {
        ColorAdjust flash = new ColorAdjust();
        flash.setBrightness(0.65);
        node.setEffect(flash);

        PauseTransition pt = new PauseTransition(Duration.millis(100));
        pt.setOnFinished(e -> node.setEffect(keepChill ? CHILL_EFFECT : null));
        pt.play();
    }

    private void spawnPeaSplatEffect(double x, double y, boolean frozen) {
        Node fx = trySprite("pea_splat", 34, 34);
        if (fx == null) {
            fx = new Circle(10, frozen ? Color.rgb(56, 189, 248, 0.85) : Color.rgb(163, 230, 53, 0.85));
        } else if (frozen) {
            fx.setEffect(CHILL_EFFECT);
        }
        fx.setLayoutX(x - 16);
        fx.setLayoutY(y - 16);
        fxLayer.getChildren().add(fx);

        FadeTransition fade = new FadeTransition(Duration.millis(180), fx);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        Node ref = fx;
        fade.setOnFinished(e -> fxLayer.getChildren().remove(ref));
        fade.play();
    }

    private void spawnBoomEffect(double x, double y) {
        List<Image> frames = AssetManager.getFolderFrames("effects/explosion");
        if (!frames.isEmpty()) {
            double size = getTileH() * 4.2;
            Image first = frames.get(0);

            ImageView iv = new ImageView(first);
            iv.setFitWidth(size);
            iv.setFitHeight(size);
            iv.setPreserveRatio(true);

            double aspect = (first.getHeight() > 0) ? (first.getWidth() / first.getHeight()) : 1.0;
            double drawW = (aspect >= 1.0) ? size : size * aspect;
            double drawH = (aspect >= 1.0) ? size / aspect : size;
            iv.setLayoutX(x - drawW / 2.0);
            iv.setLayoutY(y - drawH / 2.0);

            fxLayer.getChildren().add(iv);

            Timeline timeline = new Timeline();
            double frameDelayMs = 33.0; // ~30 FPS
            for (int i = 0; i < frames.size(); i++) {
                final Image frame = frames.get(i);
                timeline.getKeyFrames().add(
                        new KeyFrame(Duration.millis(i * frameDelayMs), e -> iv.setImage(frame))
                );
            }
            timeline.getKeyFrames().add(
                    new KeyFrame(Duration.millis(frames.size() * frameDelayMs),
                            e -> fxLayer.getChildren().remove(iv))
            );
            timeline.play();
            return;
        }

        double size = getTileH() * 2.1;
        Node fx = trySprite("boom", size, size);
        if (fx == null) {
            Circle blast = new Circle(size * 0.45, Color.rgb(239, 68, 68, 0.72));
            blast.setStroke(Color.GOLD);
            blast.setStrokeWidth(6);
            fx = blast;
        }
        fx.setLayoutX(x - size / 2.0);
        fx.setLayoutY(y - size / 2.0);
        fxLayer.getChildren().add(fx);

        FadeTransition fade = new FadeTransition(Duration.millis(650), fx);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        Node ref = fx;
        fade.setOnFinished(e -> fxLayer.getChildren().remove(ref));
        fade.play();
    }

    private void spawnZombieDeathEffect(double centerX, double footY, double w, double h) {
        ImageView dieSprite = trySprite("zombie_die", w, h);
        if (dieSprite == null) return;

        Bounds b = dieSprite.getLayoutBounds();
        double actualW = (b.getWidth() > 0) ? b.getWidth() : w;
        double actualH = (b.getHeight() > 0) ? b.getHeight() : h;

        dieSprite.setLayoutX(centerX - actualW / 2.0);
        dieSprite.setLayoutY(footY - actualH);
        fxLayer.getChildren().add(dieSprite);

        FadeTransition fade = new FadeTransition(Duration.millis(800), dieSprite);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setOnFinished(e -> fxLayer.getChildren().remove(dieSprite));
        fade.play();
    }

    
    private double getCharredOffsetX(RenderNode rn) {
        if (rn.imageView == null || rn.imageView.getImage() == null) return 0.0;
        Image zImg = rn.imageView.getImage();
        if (zImg.getHeight() <= 0) return 0.0;
        double zombieDrawW = rn.visHeight * (zImg.getWidth() / zImg.getHeight());
        return zombieDrawW * CHARRED_OFFSET_X_RATIO;
    }
    
    private void spawnZombieCharredEffect(double centerX, double footY, RenderNode rn) {
        boolean isClassicZombie = rn.spriteKey.startsWith("zombie_default")
                || rn.spriteKey.startsWith("zombie_cone")
                || rn.spriteKey.startsWith("zombie_helmet");

if (isClassicZombie) {
            double actualH = rn.visHeight * CHARRED_HEIGHT_RATIO;
            double offsetX = getCharredOffsetX(rn);

            // 1. Frame sequence support (images/effects/charred/*.png) — NO looping, always starts at frame 0
            List<Image> frames = AssetManager.getFolderFrames("effects/charred");
            if (!frames.isEmpty()) {
                Image first = frames.get(0);
                double aspect = (first.getHeight() > 0) ? (first.getWidth() / first.getHeight()) : 1.0;
                double actualW = actualH * aspect;

                ImageView iv = new ImageView(first);
                iv.setFitHeight(actualH);
                iv.setPreserveRatio(true);
                iv.setLayoutX(centerX + offsetX - actualW / 2.0);
                iv.setLayoutY(footY - actualH);
                fxLayer.getChildren().add(iv);

                Timeline timeline = new Timeline();
                double frameDelayMs = 40.0; // Adjust to match the GIF's original frame speed
                for (int i = 0; i < frames.size(); i++) {
                    final Image frame = frames.get(i);
                    timeline.getKeyFrames().add(
                            new KeyFrame(Duration.millis(i * frameDelayMs), e -> iv.setImage(frame))
                    );
                }
                // Holds the final ash frame for one full delay before fading
                timeline.getKeyFrames().add(
                        new KeyFrame(Duration.millis(frames.size() * frameDelayMs))
                );
                timeline.setOnFinished(e -> {
                    PauseTransition ashHold = new PauseTransition(Duration.millis(250));
                    FadeTransition fade = new FadeTransition(Duration.millis(300), iv);
                    fade.setFromValue(1.0);
                    fade.setToValue(0.0);
                    fade.setOnFinished(ev -> fxLayer.getChildren().remove(iv));
                    new SequentialTransition(ashHold, fade).play();
                });
                timeline.play();
                return;
            }

            // 2. Single GIF/PNG fallback (images/zombie_charred.gif)
            Image charredImg = AssetManager.getImage("zombie_charred");
            if (charredImg != null) {
                double aspect = (charredImg.getHeight() > 0) ? (charredImg.getWidth() / charredImg.getHeight()) : 1.0;
                double actualW = actualH * aspect;

                ImageView iv = new ImageView(charredImg);
                iv.setFitHeight(actualH);
                iv.setPreserveRatio(true);
                iv.setLayoutX(centerX + offsetX - actualW / 2.0);
                iv.setLayoutY(footY - actualH);
                fxLayer.getChildren().add(iv);

                PauseTransition hold = new PauseTransition(Duration.millis(1250));
                FadeTransition fade = new FadeTransition(Duration.millis(250), iv);
                fade.setFromValue(1.0);
                fade.setToValue(0.0);

                SequentialTransition seq = new SequentialTransition(hold, fade);
                seq.setOnFinished(e -> fxLayer.getChildren().remove(iv));
                seq.play();
                return;
            }
        }

        // 3. Charred silhouette fallback (works immediately & for Clickers / White Walkers)
        if (rn.imageView == null || rn.imageView.getImage() == null) return;
        Image sprite = rn.imageView.getImage();
        double aspect = (sprite.getHeight() > 0) ? (sprite.getWidth() / sprite.getHeight()) : 1.0;
        double actualH = rn.visHeight;
        double actualW = actualH * aspect;

        ImageView charredView = new ImageView(sprite);
        charredView.setFitHeight(actualH);
        charredView.setPreserveRatio(true);
        charredView.setEffect(CHARRED_EFFECT);
        charredView.setLayoutX(centerX - actualW / 2.0);
        charredView.setLayoutY(footY - actualH);
        fxLayer.getChildren().add(charredView);

        PauseTransition stun = new PauseTransition(Duration.millis(550));

        FadeTransition fade = new FadeTransition(Duration.millis(450), charredView);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);

        TranslateTransition crumble = new TranslateTransition(Duration.millis(450), charredView);
        crumble.setByY(10);

        ParallelTransition ashCollapse = new ParallelTransition(fade, crumble);
        SequentialTransition seq = new SequentialTransition(stun, ashCollapse);
        seq.setOnFinished(e -> fxLayer.getChildren().remove(charredView));
        seq.play();
    }

    private Image resolveSpriteImage(String key) {
        Image img = AssetManager.getImage(key);
        if (img != null && !img.isError() && img.getWidth() > 0) {
            return img;
        }
        if (fallbackSpriteCache.containsKey(key)) {
            return fallbackSpriteCache.get(key);
        }

        if ("zombie_white_walker".equals(key)) {
            Image loaded = loadWhiteWalkerGif();
            fallbackSpriteCache.put(key, loaded);
            return loaded;
        }
        return null;
    }

    private Image loadWhiteWalkerGif() {
        String[] aliases = {
                "white_walker", "ice_zombie", "ice_zombie_walk_slow_transparent", "zombie_white_walker"
        };
        for (String alias : aliases) {
            Image reg = AssetManager.getImage(alias);
            if (reg != null && !reg.isError() && reg.getWidth() > 0) {
                return reg;
            }
        }

        List<File> searchDirs = new ArrayList<>();
        try {
            URI codeUri = EntityRenderer.class.getProtectionDomain().getCodeSource().getLocation().toURI();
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

        String[] exactFiles = {
                "ice_zombie_walk_slow_transparent.gif",
                "zombie_white_walker.gif",
                "white_walker.gif",
                "ice_zombie.gif",
                "ice_zombie_walk_slow_transparent.png",
                "zombie_white_walker.png",
                "white_walker.png",
                "ice_zombie.png"
        };

        for (File dir : searchDirs) {
            for (String fileName : exactFiles) {
                File f = new File(dir, fileName);
                if (f.exists() && f.isFile()) {
                    Image img = new Image(f.toURI().toString());
                    if (!img.isError() && img.getWidth() > 0) {
                        System.out.println("[WhiteWalker] Loaded sprite: " + f.getAbsolutePath());
                        return img;
                    }
                }
            }
            // Fallback wildcard search for any ice_zombie / white_walker GIF or PNG
            File[] matches = dir.listFiles((d, name) -> {
                String lower = name.toLowerCase(Locale.ROOT);
                boolean extOk = lower.endsWith(".gif") || lower.endsWith(".png");
                return extOk && (lower.contains("ice_zombie") || lower.contains("white_walker") || lower.contains("whitewalker"));
            });
            if (matches != null) {
                for (File f : matches) {
                    Image img = new Image(f.toURI().toString());
                    if (!img.isError() && img.getWidth() > 0) {
                        System.out.println("[WhiteWalker] Loaded sprite: " + f.getAbsolutePath());
                        return img;
                    }
                }
            }
        }

        for (String fileName : exactFiles) {
            for (String prefix : new String[]{"/images/", "/"}) {
                URL url = EntityRenderer.class.getResource(prefix + fileName);
                if (url != null) {
                    Image img = new Image(url.toExternalForm());
                    if (!img.isError() && img.getWidth() > 0) {
                        return img;
                    }
                }
            }
        }
        return null;
    }

    private ImageView trySprite(String key, double fitHeight) {
        Image img = resolveSpriteImage(key);
        if (img == null) return null;
        ImageView iv = new ImageView(img);
        iv.setFitHeight(fitHeight);
        iv.setPreserveRatio(true);
        return iv;
    }

    private ImageView trySprite(String key, double w, double h) {
        Image img = resolveSpriteImage(key);
        if (img == null) return null;
        ImageView iv = new ImageView(img);
        iv.setFitWidth(w);
        iv.setFitHeight(h);
        iv.setPreserveRatio(true);
        return iv;
    }
}