package com.pvz.model.board;

import com.pvz.model.core.GameConstants;
import com.pvz.model.plants.*;
import com.pvz.model.projectiles.LawnMower;
import com.pvz.model.projectiles.Pea;
import com.pvz.model.projectiles.Sun;
import com.pvz.model.zombies.Zombie;

import java.util.*;

public class GameBoard {
    public enum GameStatus { PLAYING, WON, LOST }

    private final Plant[][] grid = new Plant[GameConstants.ROWS][GameConstants.COLS];
    private final List<Zombie> zombies = new ArrayList<>();
    private final List<Pea> peas = new ArrayList<>();
    private final List<Sun> suns = new ArrayList<>();
    private final LawnMower[] mowers = new LawnMower[GameConstants.ROWS];
    private final Map<PlantType, Double> cooldowns = new EnumMap<>(PlantType.class);

    private final LevelConfig levelConfig;
    private final WaveManager waveManager;
    private final Random random = new Random();

    private int sunBalance = GameConstants.STARTING_SUN;
    private double skySunTimer = 3.0;
    private GameStatus status = GameStatus.PLAYING;

    public GameBoard(LevelConfig levelConfig) {
        this.levelConfig = levelConfig;
        this.waveManager = new WaveManager(levelConfig);
        for (int r = 0; r < GameConstants.ROWS; r++) {
            mowers[r] = new LawnMower(r);
        }
        for (PlantType type : PlantType.values()) {
            cooldowns.put(type, 0.0);
        }
    }

    public void update(double dt) {
        if (status != GameStatus.PLAYING) return;

        // 1. Reduce seed cooldowns
        for (PlantType type : PlantType.values()) {
            double remaining = cooldowns.get(type);
            if (remaining > 0) {
                cooldowns.put(type, Math.max(0.0, remaining - dt));
            }
        }

        // 2. Spawn sky sun according to current level's pacing
        skySunTimer += dt;
        if (skySunTimer >= levelConfig.getSkySunInterval()) {
            skySunTimer = 0.0;
            double x = 60 + random.nextDouble() * (GameConstants.LAWN_WIDTH - 140);
            double targetY = 80 + random.nextDouble() * (GameConstants.LAWN_HEIGHT - 160);
            suns.add(new Sun(x, -40, targetY));
        }

        // 3. Spawn zombie waves
        waveManager.update(dt, this);

        // 4. Plants act
        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                Plant plant = grid[r][c];
                if (plant != null && plant.isAlive()) {
                    plant.action(dt, this);
                }
            }
        }

        // 5. Peas move & collide
        for (Pea pea : peas) {
            pea.move(dt);
            if (!pea.isActive()) continue;
            Zombie hit = firstZombieReachedBy(pea);
            if (hit != null) {
                pea.attack(hit);
            }
        }

        // 6. Suns fall & expire
        for (Sun sun : suns) {
            sun.move(dt);
        }

        // 7. Zombies move, eat plants, or trigger lawnmowers / game over
        for (Zombie zombie : zombies) {
            if (!zombie.isAlive()) continue;

            Plant blocking = findBlockingPlant(zombie);
            zombie.act(dt, blocking);

            if (zombie.getX() <= 0) {
                LawnMower mower = mowers[zombie.getRow()];
                if (mower.isIdle()) {
                    mower.trigger();
                } else if (mower.getState() == LawnMower.State.GONE) {
                    status = GameStatus.LOST;
                    return;
                }
            }
        }

        // 8. Triggered lawnmowers crush zombies in their row
        for (LawnMower mower : mowers) {
            if (mower.isTriggered()) {
                mower.move(dt);
                for (Zombie zombie : zombies) {
                    if (zombie.isAlive() && zombie.getRow() == mower.getRow() && mower.intersects(zombie)) {
                        zombie.disappear();
                    }
                }
            }
        }

        // 9. Remove dead/inactive entities
        cleanup();

        // 10. Check victory
        if (waveManager.isFinished() && zombies.isEmpty()) {
            status = GameStatus.WON;
        }
    }

    public boolean isValidPosition(int row, int col) {
        return row >= 0 && row < GameConstants.ROWS && col >= 0 && col < GameConstants.COLS;
    }

    public boolean canPlace(PlantType type, int row, int col) {
        return isValidPosition(row, col)
                && grid[row][col] == null
                && sunBalance >= type.getCost()
                && getCooldownRemaining(type) <= 0.0;
    }

    public void placePlant(PlantType type, int row, int col) throws InvalidPositionException {
        if (!isValidPosition(row, col)) {
            throw new InvalidPositionException("Out of bounds: (" + row + ", " + col + ")");
        }
        if (grid[row][col] != null) {
            throw new InvalidPositionException("Tile already occupied at (" + row + ", " + col + ")");
        }
        if (sunBalance < type.getCost() || getCooldownRemaining(type) > 0.0) {
            return;
        }

        Plant plant = switch (type) {
            case SUNFLOWER -> new SunFlower(row, col);
            case PEASHOOTER -> new Peashooter(row, col);
            case SNOW_PEA -> new SnowPea(row, col);
            case WALLNUT -> new WallNut(row, col);
            case CHERRY_BOMB -> new CherryBomb(row, col);
        };

        grid[row][col] = plant;
        sunBalance -= type.getCost();
        cooldowns.put(type, type.getCooldown());
    }

    public void removePlant(int row, int col) {
        if (isValidPosition(row, col) && grid[row][col] != null) {
            grid[row][col].disappear();
            grid[row][col] = null;
        }
    }

    public boolean zombieAhead(int row, int col) {
        double plantX = GameConstants.colToX(col);
        for (Zombie z : zombies) {
            if (z.isAlive() && z.getRow() == row && z.getX() >= plantX && z.getX() <= GameConstants.LAWN_WIDTH + 20) {
                return true;
            }
        }
        return false;
    }

    public Zombie firstZombieReachedBy(Pea pea) {
        Zombie closest = null;
        for (Zombie z : zombies) {
            if (z.isAlive() && z.getRow() == pea.getRow() && pea.intersects(z)) {
                if (closest == null || z.getX() < closest.getX()) {
                    closest = z;
                }
            }
        }
        return closest;
    }

public void blast(CherryBomb cherry, int centerRow, int centerCol) {
        int radius = cherry.getBlastRadius();
        double minX = GameConstants.colToX(Math.max(0, centerCol - radius)) - 20;
        double maxX = GameConstants.colToX(Math.min(GameConstants.COLS - 1, centerCol + radius)) + GameConstants.TILE_WIDTH + 20;
        int minRow = Math.max(0, centerRow - radius);
        int maxRow = Math.min(GameConstants.ROWS - 1, centerRow + radius);

        for (Zombie z : zombies) {
            if (z.isAlive() && z.getRow() >= minRow && z.getRow() <= maxRow
                    && z.getX() + z.getWidth() >= minX && z.getX() <= maxX) {
                cherry.attack(z);
                if (!z.isAlive()) {
                    z.setCharred(true);
                }
            }
        }
    }

    private Plant findBlockingPlant(Zombie zombie) {
        int row = zombie.getRow();
        for (int c = GameConstants.COLS - 1; c >= 0; c--) {
            Plant p = grid[row][c];
            if (p != null && p.isAlive() && zombie.intersects(p)) {
                return p;
            }
        }
        return null;
    }

    public void collectSun(Sun sun) {
        sunBalance += sun.collect();
    }

    public void cleanup() {
        for (int r = 0; r < GameConstants.ROWS; r++) {
            for (int c = 0; c < GameConstants.COLS; c++) {
                if (grid[r][c] != null && !grid[r][c].isAlive()) {
                    grid[r][c] = null;
                }
            }
        }
        zombies.removeIf(z -> !z.isAlive());
        peas.removeIf(p -> !p.isActive());
        suns.removeIf(s -> !s.isActive());
    }

    public void addZombie(Zombie z) { zombies.add(z); }
    public void addPea(Pea p) { peas.add(p); }
    public void addSun(Sun s) { suns.add(s); }

    public Plant getPlant(int row, int col) { return isValidPosition(row, col) ? grid[row][col] : null; }
    public Plant[][] getGrid() { return grid; }
    public List<Zombie> getZombies() { return zombies; }
    public List<Pea> getPeas() { return peas; }
    public List<Sun> getSuns() { return suns; }
    public LawnMower[] getMowers() { return mowers; }
    public int getSunBalance() { return sunBalance; }
    public double getCooldownRemaining(PlantType type) { return cooldowns.getOrDefault(type, 0.0); }
    public WaveManager getWaveManager() { return waveManager; }
    public LevelConfig getLevelConfig() { return levelConfig; }
    public GameStatus getStatus() { return status; }
}