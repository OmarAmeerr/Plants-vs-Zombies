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
import javafx.animation.*;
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

import java.util.*;
import java.util.function.Consumer;

public class EntityRenderer {
    private static class RenderNode {
        final Node root;
        final ImageView imageView;
        final int laneRow;
        final double visWidth;
        final double visHeight;
        final double offsetY;
        String spriteKey;
        double lastHealth;
        double lastX;
        boolean mowerSoundPlayed;

        RenderNode(Node root, ImageView imageView, int laneRow,
                   double visWidth, double visHeight, double offsetY,
                   String spriteKey, double initialHealth, double initialX) {
            this.root = root;
            this.imageView = imageView;
            this.laneRow = laneRow;
            this.visWidth = visWidth;
            this.visHeight = visHeight;
            this.offsetY = offsetY;
            this.spriteKey = spriteKey;
            this.lastHealth = initialHealth;
            this.lastX = initialX;
        }
    }

    private final Pane[] laneLayers = new Pane[GameConstants.ROWS];
    private final Pane fxLayer;
    private final Pane sunLayer;
    private final double grassX;
    private final double grassY;
    private final double grassW;
    private final double grassH;
    private final double sunTargetX;
    private final double sunTargetY;
    private final Consumer<Sun> onSunClicked;

    private final Map<MainElement, RenderNode> entityNodes = new IdentityHashMap<>();
    private final Map<Sun, Node> sunNodes = new IdentityHashMap<>();
    private final Set<Plant> shoveledPlants = Collections.newSetFromMap(new IdentityHashMap<>());

    private static final double SUN_VIS_SIZE = 60.0;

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

                if (el instanceof Plant) {
                    Plant plant = (Plant) el;
                    if (plant.getType() == PlantType.CHERRY_BOMB) {
                        if (!shoveledPlants.remove(plant)) {
                            spawnBoomEffect(toScreenX(plant), toScreenY(plant));
                            SoundManager.playSfx("cherrybomb");
                        }
                    } else {
                        shoveledPlants.remove(plant);
                    }
                } else if (el instanceof Zombie) {
                    Zombie zombie = (Zombie) el;
                    if (zombie.getX() > -40) {
                        spawnZombieDeathEffect(toScreenX(zombie), toScreenY(zombie) + rn.offsetY, rn.visWidth, rn.visHeight);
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
        positionNode(zombie, rn);

        boolean eating = isZombieEating(zombie, rn.laneRow, grid);
        boolean armorBroken = (zombie.getMaxHealth() > 150 && zombie.getHealth() <= 100);
        String baseKey = armorBroken ? "zombie_default" : "zombie_" + zombie.getType().name().toLowerCase();
        String desiredKey = eating ? baseKey + "_eat" : baseKey;

        if (AssetManager.getImage(desiredKey) != null) {
            swapSpriteIfChanged(rn, desiredKey);
        } else {
            swapSpriteIfChanged(rn, baseKey);
        }

        if (zombie.getHealth() < rn.lastHealth) {
            double dmg = rn.lastHealth - zombie.getHealth();
            flashHit(rn.root);
            if (dmg <= 40) {
                SoundManager.playSfxThrottled("splat", 70);
                spawnPeaSplatEffect(toScreenX(zombie) - 10, toScreenY(zombie) - 12);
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

    private void positionNode(MainElement element, RenderNode rn) {
        rn.root.setLayoutX(toScreenX(element) - rn.visWidth / 2.0);
        rn.root.setLayoutY(toScreenY(element) - rn.visHeight / 2.0 + rn.offsetY);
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
            rn = new RenderNode(new Rectangle(30, 30, Color.MAGENTA), null, row, 30, 30, 0, "", 0, element.getX());
        }
        laneLayers[rn.laneRow].getChildren().add(rn.root);
        return rn;
    }

    private RenderNode buildPlantNode(Plant plant, int row) {
        double visW = 70.0;
        double visH = 78.0;
        String key = plant.getType().name().toLowerCase();
        ImageView iv = trySprite(key, visW, visH);

        Node root;
        if (iv != null) {
            root = iv;
        } else {
            StackPane fallback = new StackPane();
            Circle body = new Circle(25);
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

        return new RenderNode(root, iv, row, visW, visH, -4.0, key, plant.getHealth(), plant.getX());
    }

    private RenderNode buildZombieNode(Zombie zombie, int row) {
        double visW = 152.0;
        double visH = 142.0;
        String key = "zombie_" + zombie.getType().name().toLowerCase();
        ImageView iv = trySprite(key, visW, visH);

        Node root;
        if (iv != null) {
            root = iv;
        } else {
            StackPane fallback = new StackPane();
            Rectangle rect = new Rectangle(42, 68, Color.OLIVEDRAB);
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

        return new RenderNode(root, iv, row, visW, visH, -22.0, key, zombie.getHealth(), zombie.getX());
    }

    private RenderNode buildPeaNode(Pea pea, int row) {
        double visW = 24.0;
        double visH = 24.0;
        ImageView iv = trySprite("pea", visW, visH);
        Node root = iv;
        if (root == null) {
            Circle c = new Circle(visW / 2.0, Color.CHARTREUSE);
            c.setStroke(Color.DARKGREEN);
            c.setStrokeWidth(2);
            root = c;
        }
        return new RenderNode(root, iv, row, visW, visH, -6.0, "pea", 0, pea.getX());
    }

    private RenderNode buildMowerNode(LawnMower mower, int row) {
        double visW = 68.0;
        double visH = 58.0;
        ImageView iv = trySprite("lawnmower", visW, visH);
        Node root = iv;
        if (root == null) {
            StackPane sp = new StackPane();
            Rectangle body = new Rectangle(visW - 6, visH - 12, Color.FIREBRICK);
            body.setArcWidth(10);
            body.setArcHeight(10);
            body.setStroke(Color.BLACK);
            body.setStrokeWidth(2);
            Label lbl = new Label("MOW");
            lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: white;");
            sp.getChildren().addAll(body, lbl);
            root = sp;
        }
        return new RenderNode(root, iv, row, visW, visH, 4.0, "lawnmower", 0, mower.getX());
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
        Image img = AssetManager.getImage(newKey);
        if (img != null) {
            rn.imageView.setImage(img);
            rn.spriteKey = newKey;
        }
    }

    private void flashHit(Node node) {
        ColorAdjust flash = new ColorAdjust();
        flash.setBrightness(0.65);
        node.setEffect(flash);

        PauseTransition pt = new PauseTransition(Duration.millis(100));
        pt.setOnFinished(e -> node.setEffect(null));
        pt.play();
    }

    private void spawnPeaSplatEffect(double x, double y) {
        Node fx = trySprite("pea_splat", 34, 34);
        if (fx == null) {
            fx = new Circle(10, Color.rgb(163, 230, 53, 0.85));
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
        Node fx = trySprite("boom", 210, 210);
        if (fx == null) {
            Circle blast = new Circle(95, Color.rgb(239, 68, 68, 0.72));
            blast.setStroke(Color.GOLD);
            blast.setStrokeWidth(6);
            fx = blast;
        }
        fx.setLayoutX(x - 105);
        fx.setLayoutY(y - 105);
        fxLayer.getChildren().add(fx);

        FadeTransition fade = new FadeTransition(Duration.millis(650), fx);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        Node ref = fx;
        fade.setOnFinished(e -> fxLayer.getChildren().remove(ref));
        fade.play();
    }

    private void spawnZombieDeathEffect(double x, double y, double w, double h) {
        ImageView dieSprite = trySprite("zombie_die", w, h);
        if (dieSprite == null) return;

        dieSprite.setLayoutX(x - w / 2.0);
        dieSprite.setLayoutY(y - h / 2.0);
        fxLayer.getChildren().add(dieSprite);

        FadeTransition fade = new FadeTransition(Duration.millis(800), dieSprite);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setOnFinished(e -> fxLayer.getChildren().remove(dieSprite));
        fade.play();
    }

    private ImageView trySprite(String key, double w, double h) {
        Image img = AssetManager.getImage(key);
        if (img == null) return null;
        ImageView iv = new ImageView(img);
        iv.setFitWidth(w);
        iv.setFitHeight(h);
        iv.setPreserveRatio(true);
        return iv;
    }
}