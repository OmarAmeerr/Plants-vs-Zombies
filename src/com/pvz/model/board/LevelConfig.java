package com.pvz.model.board;

import com.pvz.model.zombies.ZombieType;

import java.util.List;

public class LevelConfig {
    private final int levelNumber;
    private final String name;
    private final int totalZombies;
    private final double spawnInterval;
    private final List<ZombieType> allowedTypes;
    private final boolean combinedThreeWaves;

    public LevelConfig(int levelNumber, String name, int totalZombies, double spawnInterval, List<ZombieType> allowedTypes) {
        this(levelNumber, name, totalZombies, spawnInterval, allowedTypes, false);
    }

    public LevelConfig(int levelNumber, String name, int totalZombies, double spawnInterval,
                       List<ZombieType> allowedTypes, boolean combinedThreeWaves) {
        this.levelNumber = levelNumber;
        this.name = name;
        this.totalZombies = totalZombies;
        this.spawnInterval = spawnInterval;
        this.allowedTypes = List.copyOf(allowedTypes);
        this.combinedThreeWaves = combinedThreeWaves;
    }

    public int getLevelNumber() { return levelNumber; }
    public String getName() { return name; }
    public int getTotalZombies() { return totalZombies; }
    public double getSpawnInterval() { return spawnInterval; }
    public List<ZombieType> getAllowedTypes() { return allowedTypes; }
    public boolean isCombinedThreeWaves() { return combinedThreeWaves; }

    public static LevelConfig level1() {
        return new LevelConfig(1, "Level 1: Front Yard", 12, 6.5,
                List.of(ZombieType.DEFAULT));
    }

    public static LevelConfig level2() {
        return new LevelConfig(2, "Level 2: Cone Invasion", 20, 5.2,
                List.of(ZombieType.DEFAULT, ZombieType.CONE));
    }

    public static LevelConfig level3() {
        return new LevelConfig(3, "Level 3: Heavy Siege", 30, 4.2,
                List.of(ZombieType.DEFAULT, ZombieType.CONE, ZombieType.HELMET));
    }

    public static LevelConfig adventureCampaign() {
        return new LevelConfig(1, "Adventure: All 3 Waves", 62, 6.5,
                List.of(ZombieType.DEFAULT, ZombieType.CONE, ZombieType.HELMET), true);
    }
}