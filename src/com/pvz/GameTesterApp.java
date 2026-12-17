package com.pvz;

import com.pvz.model.board.GameBoard;
import com.pvz.model.board.LevelConfig;
import com.pvz.model.board.WaveManager;
import com.pvz.model.core.GameConstants;
import com.pvz.model.plants.PlantType;
import com.pvz.model.user.Role;
import com.pvz.model.user.User;
import com.pvz.model.zombies.Zombie;
import com.pvz.view.AssetManager;
import com.pvz.view.GameView;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class GameTesterApp extends MainApp {

    // --- Quick Test Settings ---
    private static final int TEST_CHAPTER = 1;            // 1 = Classic, 2 = Clickers, 3 = White Walkers
    private static final int TEST_STAGE = 3;              // Higher stage = more zombie variety
    private static final int STARTING_SUN = 9900;         // Abundant sun for testing
    private static final double FAST_SPAWN_SECONDS = 1.2; // Lower = faster zombie spawns
    private static final boolean AUTO_START_BATTLE = true;

    private Stage testStage;
    private AnimationTimer sandboxTimer;
    private final Random random = new Random();

    @Override
    public void start(Stage primaryStage) {
        this.testStage = primaryStage;
        syncParentStage(primaryStage);
        AssetManager.loadAll();

        User tester = createTestUser();
        tester.setProgress(TEST_CHAPTER, TEST_STAGE);
        LevelConfig config = LevelConfig.forUser(tester);

        showGame(tester, config);
    }

    @Override
    public void showGame(User user, LevelConfig config) {
        if (sandboxTimer != null) {
            sandboxTimer.stop();
        }

        LevelConfig activeConfig = (config != null) ? config : LevelConfig.forUser(user);
        GameView gameView = new GameView(this, user, activeConfig);
        Parent root = gameView.createView();

        Scene scene = new Scene(root, GameConstants.WINDOW_WIDTH, GameConstants.WINDOW_HEIGHT);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.Z) {
                GameBoard activeBoard = extractBoard(gameView);
                spawnTestZombie(activeBoard);
            }
        });

        testStage.setTitle("PvZ Sandbox Tester — Chapter " + activeConfig.getChapter() + "-" + activeConfig.getStage() + " (Press Z to spawn zombie)");
        testStage.setScene(scene);
        testStage.show();
        root.requestFocus();

        Platform.runLater(() -> {
            if (AUTO_START_BATTLE) {
                autoSelectDeckAndStart(gameView);
            }
            GameBoard board = extractBoard(gameView);
            boostBoard(board);
            startSandboxBooster(gameView);

            // Spawn an immediate test zombie 1s after battle starts
            PauseTransition initialSpawn = new PauseTransition(Duration.seconds(1.0));
            initialSpawn.setOnFinished(ev -> spawnTestZombie(extractBoard(gameView)));
            initialSpawn.play();
        });
    }

    private void autoSelectDeckAndStart(GameView gameView) {
        try {
            Field deckField = GameView.class.getDeclaredField("chosenDeck");
            deckField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<PlantType> deck = (List<PlantType>) deckField.get(gameView);
            deck.clear();

            List<PlantType> ordered = new ArrayList<>();
            ordered.add(PlantType.CHERRY_BOMB);
            for (PlantType pt : PlantType.values()) {
                if (!ordered.contains(pt)) {
                    ordered.add(pt);
                }
            }
            int limit = Math.min(6, ordered.size());
            deck.addAll(ordered.subList(0, limit));

            Method startBattle = GameView.class.getDeclaredMethod("confirmDeckAndStartBattle");
            startBattle.setAccessible(true);
            startBattle.invoke(gameView);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startSandboxBooster(GameView gameView) {
        sandboxTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                GameBoard board = extractBoard(gameView);
                boostBoard(board);
            }
        };
        sandboxTimer.start();
    }

    private void spawnTestZombie(GameBoard board) {
        if (board == null) return;
        int row = random.nextInt(GameConstants.ROWS);
        double spawnX = GameConstants.LAWN_WIDTH - 20;

        String[] candidates = {
                "com.pvz.model.zombies.NormalZombie",
                "com.pvz.model.zombies.BasicZombie",
                "com.pvz.model.zombies.DefaultZombie",
                "com.pvz.model.zombies.RegularZombie",
                "com.pvz.model.zombies.WalkerZombie"
        };

        for (String className : candidates) {
            try {
                Class<?> clazz = Class.forName(className);
                for (Constructor<?> c : clazz.getDeclaredConstructors()) {
                    c.setAccessible(true);
                    Class<?>[] params = c.getParameterTypes();
                    if (params.length == 2 && params[0] == double.class && params[1] == int.class) {
                        board.addZombie((Zombie) c.newInstance(spawnX, row));
                        return;
                    } else if (params.length == 1 && params[0] == int.class) {
                        board.addZombie((Zombie) c.newInstance(row));
                        return;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        System.err.println("[GameTesterApp] Could not find a Zombie subclass constructor to spawn.");
    }

    @SuppressWarnings("unchecked")
    private void boostBoard(GameBoard board) {
        if (board == null) return;
        try {
            if (board.getSunBalance() < STARTING_SUN) {
                try {
                    Method addSun = board.getClass().getMethod("addSun", int.class);
                    addSun.invoke(board, STARTING_SUN - board.getSunBalance());
                } catch (NoSuchMethodException ignored) {
                    try {
                        Method setSun = board.getClass().getMethod("setSunBalance", int.class);
                        setSun.invoke(board, STARTING_SUN);
                    } catch (NoSuchMethodException ignored2) {
                    }
                }
            }

            for (Field f : GameBoard.class.getDeclaredFields()) {
                f.setAccessible(true);
                String name = f.getName().toLowerCase(Locale.ROOT);

                if (f.getType() == int.class && name.contains("sun")) {
                    if (f.getInt(board) < STARTING_SUN) {
                        f.setInt(board, STARTING_SUN);
                    }
                } else if (name.contains("cooldown")) {
                    Object val = f.get(board);
                    if (val instanceof Map<?, ?>) {
                        Map<Object, Object> map = (Map<Object, Object>) val;
                        for (Map.Entry<Object, Object> entry : map.entrySet()) {
                            if (entry.getValue() instanceof Double) {
                                entry.setValue(0.0);
                            } else if (entry.getValue() instanceof Float) {
                                entry.setValue(0.0f);
                            } else if (entry.getValue() instanceof Integer) {
                                entry.setValue(0);
                            }
                        }
                    } else if (val instanceof double[]) {
                        Arrays.fill((double[]) val, 0.0);
                    } else if (val instanceof float[]) {
                        Arrays.fill((float[]) val, 0.0f);
                    } else if (val instanceof int[]) {
                        Arrays.fill((int[]) val, 0);
                    }
                }
            }

            WaveManager wm = board.getWaveManager();
            if (wm != null) {
                for (Field f : WaveManager.class.getDeclaredFields()) {
                    f.setAccessible(true);
                    String name = f.getName().toLowerCase(Locale.ROOT);
                    if (f.getType() == double.class
                            && (name.contains("spawn") || name.contains("interval") || name.contains("delay") || name.contains("timer"))
                            && !name.contains("total") && !name.contains("elapsed")) {
                        double val = f.getDouble(wm);
                        if (val > FAST_SPAWN_SECONDS) {
                            f.setDouble(wm, FAST_SPAWN_SECONDS);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private GameBoard extractBoard(GameView view) {
        try {
            Field f = GameView.class.getDeclaredField("board");
            f.setAccessible(true);
            return (GameBoard) f.get(view);
        } catch (Exception e) {
            return null;
        }
    }

    private User createTestUser() {
        try {
            for (Constructor<?> c : User.class.getDeclaredConstructors()) {
                if (c.getParameterCount() == 0) {
                    c.setAccessible(true);
                    return (User) c.newInstance();
                }
            }
            Constructor<?> c = User.class.getDeclaredConstructors()[0];
            c.setAccessible(true);
            Class<?>[] types = c.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                if (types[i] == String.class) args[i] = "Tester";
                else if (types[i] == Role.class) args[i] = Role.values()[0];
                else if (types[i] == int.class) args[i] = 1;
                else if (types[i] == boolean.class) args[i] = true;
            }
            return (User) c.newInstance(args);
        } catch (Exception e) {
            throw new RuntimeException("Could not instantiate test User", e);
        }
    }

    private void syncParentStage(Stage stage) {
        try {
            for (Field f : MainApp.class.getDeclaredFields()) {
                if (Stage.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    f.set(this, stage);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}