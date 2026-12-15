package com.pvz.model.core;

public final class GameConstants {
    private GameConstants() {}

    // Window & Lawn Dimensions
    public static final int WINDOW_WIDTH = 1024;
    public static final int WINDOW_HEIGHT = 640;
    public static final int ROWS = 5;
    public static final int COLS = 9;
    public static final int TILE_WIDTH = 100;
    public static final int TILE_HEIGHT = 100;
    public static final int LAWN_WIDTH = COLS * TILE_WIDTH;
    public static final int LAWN_HEIGHT = ROWS * TILE_HEIGHT;
    public static final double ZOMBIE_SPAWN_X = LAWN_WIDTH + 20.0;

    // Campaign Structure
    public static final int MAX_CHAPTER = 3;
    public static final int STAGES_PER_CHAPTER = 5;

    // Economy & Sun Settings
    public static final int STARTING_SUN = 150;
    public static final int INITIAL_SUN = 150;
    public static final int SUN_VALUE = 25;
    public static final double SKY_SUN_INTERVAL = 8.0;
    public static final double SUN_FALL_SPEED = 45.0;
    public static final double SUN_LIFETIME = 10.0;

    // Projectile & Mower Speeds
    public static final double PEA_SPEED = 320.0;
    public static final int PEA_DAMAGE = 20;
    public static final double LAWNMOWER_SPEED = 450.0;

    // Storage
    public static final String USERS_FILE = "data/users.txt";
    public static final String PROGRESS_FILE = "data/progress.txt";

    // Grid Coordinate Helpers
    public static double colToX(int col) {
        return col * TILE_WIDTH;
    }

    public static double rowToY(int row) {
        return row * TILE_HEIGHT;
    }

    public static int xToCol(double x) {
        return Math.max(0, Math.min(COLS - 1, (int) (x / TILE_WIDTH)));
    }

    public static int yToRow(double y) {
        return Math.max(0, Math.min(ROWS - 1, (int) (y / TILE_HEIGHT)));
    }
}