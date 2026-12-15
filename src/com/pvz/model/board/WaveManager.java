package com.pvz.model.board;

import com.pvz.model.core.GameConstants;
import com.pvz.model.zombies.ClickerZombie;
import com.pvz.model.zombies.ConeZombie;
import com.pvz.model.zombies.DefaultZombie;
import com.pvz.model.zombies.HelmetZombie;
import com.pvz.model.zombies.WhiteWalkerZombie;
import com.pvz.model.zombies.Zombie;
import com.pvz.model.zombies.ZombieType;

import java.util.List;
import java.util.Map;
import java.util.Random;

public class WaveManager {
    private final int chapter;
    private final List<LevelConfig.WaveSpec> waves;
    private final int totalZombiesAllWaves;
    private final Random random = new Random();

    private int currentWaveIndex = 0;
    private int waveSpawned = 0;
    private int totalSpawned = 0;
    private double timer = 0.0;
    private double initialDelay;
    private double waveBreakTimer = 0.0;
    private int pendingWaveAnnouncement = -1;
    private String lastAnnouncedWaveBanner = "";

    public WaveManager(LevelConfig config) {
        this.chapter = config.getChapter();
        this.waves = config.getWaveSpecs();
        this.initialDelay = config.getInitialDelay();
        this.totalZombiesAllWaves = waves.stream()
                .mapToInt(LevelConfig.WaveSpec::getTotalZombies)
                .sum();
    }

    public void update(double dt, GameBoard board) {
        if (isFinished()) return;

        if (initialDelay > 0) {
            initialDelay -= dt;
            return;
        }

        LevelConfig.WaveSpec activeWave = waves.get(currentWaveIndex);

        // Wait for all zombies of the current wave to be defeated before advancing
        if (waveSpawned >= activeWave.getTotalZombies()) {
            if (currentWaveIndex < waves.size() - 1 && board.getZombies().isEmpty()) {
                currentWaveIndex++;
                waveSpawned = 0;
                timer = 0.0;
                waveBreakTimer = 3.5;
                pendingWaveAnnouncement = currentWaveIndex + 1;
                lastAnnouncedWaveBanner = waves.get(currentWaveIndex).getBannerTitle();
            }
            return;
        }

        if (waveBreakTimer > 0) {
            waveBreakTimer -= dt;
            return;
        }

        timer += dt;
        double baseInterval = activeWave.getSpawnInterval();
        double currentInterval = (waveSpawned >= activeWave.getTotalZombies() * 0.72)
                ? baseInterval * activeWave.getFinalSurgeMultiplier()
                : baseInterval;

        if (timer >= currentInterval) {
            timer = 0.0;
            int remaining = activeWave.getTotalZombies() - waveSpawned;
            int batchSize = (remaining >= 2 && waveSpawned >= 2 && random.nextDouble() < activeWave.getBurstChance())
                    ? 2
                    : 1;

            int firstRow = random.nextInt(GameConstants.ROWS);
            for (int i = 0; i < batchSize; i++) {
                int row = (i == 0) ? firstRow : (firstRow + 1 + random.nextInt(GameConstants.ROWS - 1)) % GameConstants.ROWS;
                spawnWeightedZombie(board, activeWave, row, i * 26.0);
            }
        }
    }

    private void spawnWeightedZombie(GameBoard board, LevelConfig.WaveSpec activeWave, int row, double xOffset) {
        ZombieType type;
        if (chapter >= 3) {
            type = ZombieType.WHITE_WALKER;
        } else if (chapter == 2) {
            type = ZombieType.CLICKER;
        } else {
            type = pickWeightedType(activeWave.getWeights());
        }
        double spawnX = GameConstants.LAWN_WIDTH + 10.0 + xOffset;

        Zombie zombie = switch (type) {
            case DEFAULT -> new DefaultZombie(spawnX, row);
            case CONE -> new ConeZombie(spawnX, row);
            case HELMET -> new HelmetZombie(spawnX, row);
            case CLICKER -> new ClickerZombie(spawnX, row);
            case WHITE_WALKER -> new WhiteWalkerZombie(spawnX, row);
        };

        board.addZombie(zombie);
        waveSpawned++;
        totalSpawned++;
    }

    private ZombieType pickWeightedType(Map<ZombieType, Integer> weights) {
        int totalWeight = 0;
        for (int w : weights.values()) {
            totalWeight += Math.max(0, w);
        }
        if (totalWeight <= 0) {
            return ZombieType.DEFAULT;
        }
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (Map.Entry<ZombieType, Integer> entry : weights.entrySet()) {
            cumulative += Math.max(0, entry.getValue());
            if (roll < cumulative) {
                return entry.getKey();
            }
        }
        return ZombieType.DEFAULT;
    }

    public int consumeWaveAnnouncement() {
        int wave = pendingWaveAnnouncement;
        pendingWaveAnnouncement = -1;
        return wave;
    }

    public String getLastAnnouncedWaveBanner() {
        return lastAnnouncedWaveBanner;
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