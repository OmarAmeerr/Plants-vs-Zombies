package com.pvz.model.board;

import com.pvz.model.core.GameConstants;
import com.pvz.model.zombies.ConeZombie;
import com.pvz.model.zombies.DefaultZombie;
import com.pvz.model.zombies.HelmetZombie;
import com.pvz.model.zombies.Zombie;
import com.pvz.model.zombies.ZombieType;

import java.util.List;
import java.util.Random;

public class WaveManager {
    private final List<LevelConfig> waves;
    private final int totalZombiesAllWaves;
    private final Random random = new Random();

    private int currentWaveIndex = 0;
    private int waveSpawned = 0;
    private int totalSpawned = 0;
    private double timer = 0.0;
    private double initialDelay = 5.0;
    private double waveBreakTimer = 0.0;
    private int pendingWaveAnnouncement = -1;

    public WaveManager(LevelConfig config) {
        if (config.isCombinedThreeWaves()) {
            this.waves = List.of(LevelConfig.level1(), LevelConfig.level2(), LevelConfig.level3());
        } else {
            this.waves = List.of(config);
        }
        this.totalZombiesAllWaves = waves.stream().mapToInt(LevelConfig::getTotalZombies).sum();
    }

    public void update(double dt, GameBoard board) {
        if (isFinished()) return;

        if (initialDelay > 0) {
            initialDelay -= dt;
            return;
        }

        LevelConfig activeWave = waves.get(currentWaveIndex);

        // Wait for all zombies of the current wave to be defeated before advancing to the next wave
        if (waveSpawned >= activeWave.getTotalZombies()) {
            if (currentWaveIndex < waves.size() - 1 && board.getZombies().isEmpty()) {
                currentWaveIndex++;
                waveSpawned = 0;
                timer = 0.0;
                waveBreakTimer = 3.5;
                pendingWaveAnnouncement = currentWaveIndex + 1;
            }
            return;
        }

        if (waveBreakTimer > 0) {
            waveBreakTimer -= dt;
            return;
        }

        timer += dt;
        double baseInterval = activeWave.getSpawnInterval();
        double currentInterval = (waveSpawned >= activeWave.getTotalZombies() * 0.75)
                ? baseInterval * 0.65
                : baseInterval;

        if (timer >= currentInterval) {
            timer = 0.0;
            spawnRandomZombie(board, activeWave);
        }
    }

    private void spawnRandomZombie(GameBoard board, LevelConfig activeWave) {
        int row = random.nextInt(GameConstants.ROWS);
        List<ZombieType> allowedTypes = activeWave.getAllowedTypes();
        ZombieType type = allowedTypes.get(random.nextInt(allowedTypes.size()));
        double spawnX = GameConstants.LAWN_WIDTH + 10;

        Zombie zombie = switch (type) {
            case DEFAULT -> new DefaultZombie(spawnX, row);
            case CONE -> new ConeZombie(spawnX, row);
            case HELMET -> new HelmetZombie(spawnX, row);
        };

        board.addZombie(zombie);
        waveSpawned++;
        totalSpawned++;
    }

    public int consumeWaveAnnouncement() {
        int wave = pendingWaveAnnouncement;
        pendingWaveAnnouncement = -1;
        return wave;
    }

    public boolean isFinished() {
        return currentWaveIndex >= waves.size() - 1
                && waveSpawned >= waves.get(currentWaveIndex).getTotalZombies();
    }

    public int getCurrentWave() { return currentWaveIndex + 1; }
    public int getTotalWaves() { return waves.size(); }
    public int getWaveSpawned() { return waveSpawned; }
    public int getWaveTotalZombies() { return waves.get(currentWaveIndex).getTotalZombies(); }

    public int getSpawned() { return totalSpawned; }
    public int getTotalZombies() { return totalZombiesAllWaves; }
    public double getProgress() {
        return totalZombiesAllWaves == 0 ? 1.0 : (double) totalSpawned / totalZombiesAllWaves;
    }
}