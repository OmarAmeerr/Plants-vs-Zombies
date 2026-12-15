package com.pvz.model.board;

import com.pvz.model.core.GameConstants;
import com.pvz.model.user.User;
import com.pvz.model.zombies.ZombieType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LevelConfig {

    public static final class WaveSpec {
        private final String bannerTitle;
        private final int totalZombies;
        private final double spawnInterval;
        private final double finalSurgeMultiplier;
        private final double burstChance;
        private final Map<ZombieType, Integer> weights;

        public WaveSpec(String bannerTitle,
                        int totalZombies,
                        double spawnInterval,
                        double finalSurgeMultiplier,
                        double burstChance,
                        Map<ZombieType, Integer> weights) {
            this.bannerTitle = bannerTitle;
            this.totalZombies = totalZombies;
            this.spawnInterval = spawnInterval;
            this.finalSurgeMultiplier = finalSurgeMultiplier;
            this.burstChance = burstChance;
            this.weights = Collections.unmodifiableMap(new LinkedHashMap<>(weights));
        }

        public String getBannerTitle() { return bannerTitle; }
        public int getTotalZombies() { return totalZombies; }
        public double getSpawnInterval() { return spawnInterval; }
        public double getFinalSurgeMultiplier() { return finalSurgeMultiplier; }
        public double getBurstChance() { return burstChance; }
        public Map<ZombieType, Integer> getWeights() { return weights; }
    }

    private final int chapter;
    private final int stage;
    private final int levelNumber;
    private final String name;
    private final String mapImageKey;
    private final String musicKey;
    private final double initialDelay;
    private final double skySunInterval;
    private final List<WaveSpec> waveSpecs;
    private final int totalZombies;
    private final double spawnInterval;
    private final List<ZombieType> allowedTypes;
    private final boolean combinedThreeWaves;

    public LevelConfig(int levelNumber, String name, int totalZombies, double spawnInterval, List<ZombieType> allowedTypes) {
        this(levelNumber, name, totalZombies, spawnInterval, allowedTypes, false);
    }

    public LevelConfig(int levelNumber, String name, int totalZombies, double spawnInterval,
                       List<ZombieType> allowedTypes, boolean combinedThreeWaves) {
        this.chapter = 1;
        this.stage = Math.max(1, levelNumber);
        this.levelNumber = levelNumber;
        this.name = name;
        this.mapImageKey = "lawn";
        this.musicKey = "grasswalk";
        this.initialDelay = 6.0;
        this.skySunInterval = GameConstants.SKY_SUN_INTERVAL;
        this.allowedTypes = List.copyOf(allowedTypes);
        this.combinedThreeWaves = combinedThreeWaves;

        Map<ZombieType, Integer> equalWeights = new LinkedHashMap<>();
        for (ZombieType t : this.allowedTypes) {
            equalWeights.put(t, 1);
        }
        this.waveSpecs = List.of(new WaveSpec("WAVE 1", totalZombies, spawnInterval, 0.65, 0.0, equalWeights));
        this.totalZombies = totalZombies;
        this.spawnInterval = spawnInterval;
    }

    public LevelConfig(int chapter,
                       int stage,
                       String name,
                       String mapImageKey,
                       String musicKey,
                       double initialDelay,
                       double skySunInterval,
                       List<WaveSpec> waveSpecs) {
        this.chapter = chapter;
        this.stage = stage;
        this.levelNumber = (chapter - 1) * 5 + stage;
        this.name = name;
        this.mapImageKey = mapImageKey;
        this.musicKey = musicKey;
        this.initialDelay = initialDelay;
        this.skySunInterval = skySunInterval;
        this.waveSpecs = List.copyOf(waveSpecs);
        this.combinedThreeWaves = waveSpecs.size() > 1;

        int sum = 0;
        List<ZombieType> types = new ArrayList<>();
        for (WaveSpec spec : this.waveSpecs) {
            sum += spec.getTotalZombies();
            for (ZombieType t : spec.getWeights().keySet()) {
                if (!types.contains(t)) {
                    types.add(t);
                }
            }
        }
        this.totalZombies = sum;
        this.spawnInterval = this.waveSpecs.isEmpty() ? 6.5 : this.waveSpecs.get(0).getSpawnInterval();
        this.allowedTypes = Collections.unmodifiableList(types);
    }

    public int getChapter() { return chapter; }
    public int getStage() { return stage; }
    public String getLevelCode() { return chapter + "-" + stage; }
    public int getLevelNumber() { return levelNumber; }
    public String getName() { return name; }
    public String getMapImageKey() { return mapImageKey; }
    public String getMusicKey() { return musicKey; }
    public double getInitialDelay() { return initialDelay; }
    public double getSkySunInterval() { return skySunInterval; }
    public List<WaveSpec> getWaveSpecs() { return waveSpecs; }
    public int getTotalZombies() { return totalZombies; }
    public double getSpawnInterval() { return spawnInterval; }
    public List<ZombieType> getAllowedTypes() { return allowedTypes; }
    public boolean isCombinedThreeWaves() { return combinedThreeWaves; }

    // ================= CHAPTER 1: DAY 1-1 THROUGH DAY 1-5 =================

    public static LevelConfig day1_1() {
        return new LevelConfig(
                1, 1, "Day 1-1: Front Yard Dawn",
                "lawn", "grasswalk",
                12.0, 8.5,
                List.of(
                        new WaveSpec("WAVE 1: FIRST SCOUTS", 10, 10.5, 0.78, 0.0,
                                Map.of(ZombieType.DEFAULT, 100))
                )
        );
    }

    public static LevelConfig day1_2() {
        return new LevelConfig(
                1, 2, "Day 1-2: Morning Patrol",
                "lawn", "grasswalk",
                10.0, 9.0,
                List.of(
                        new WaveSpec("WAVE 1: MORNING PATROL", 8, 9.5, 0.75, 0.0,
                                Map.of(ZombieType.DEFAULT, 80, ZombieType.CONE, 20)),
                        new WaveSpec("FINAL WAVE: CONEHEAD SCOUTS!", 10, 8.2, 0.70, 0.0,
                                Map.of(ZombieType.DEFAULT, 65, ZombieType.CONE, 35))
                )
        );
    }

    public static LevelConfig day1_3() {
        return new LevelConfig(
                1, 3, "Day 1-3: Conehead Rush",
                "lawn", "grasswalk",
                8.5, 9.5,
                List.of(
                        new WaveSpec("WAVE 1: FRONT YARD CLASH", 12, 8.0, 0.70, 0.0,
                                Map.of(ZombieType.DEFAULT, 55, ZombieType.CONE, 45)),
                        new WaveSpec("FINAL WAVE: CONEHEAD RUSH!", 16, 6.8, 0.62, 0.15,
                                Map.of(ZombieType.DEFAULT, 40, ZombieType.CONE, 60))
                )
        );
    }

    public static LevelConfig day1_4() {
        return new LevelConfig(
                1, 4, "Day 1-4: Armored Advance",
                "lawn", "grasswalk",
                7.5, 10.0,
                List.of(
                        new WaveSpec("WAVE 1: VANGUARD", 10, 7.2, 0.68, 0.0,
                                Map.of(ZombieType.DEFAULT, 50, ZombieType.CONE, 50)),
                        new WaveSpec("WAVE 2: ARMORED ADVANCE!", 14, 6.2, 0.60, 0.15,
                                Map.of(ZombieType.DEFAULT, 35, ZombieType.CONE, 50, ZombieType.HELMET, 15)),
                        new WaveSpec("FINAL WAVE: HEAVY PLATOON!", 18, 5.2, 0.55, 0.25,
                                Map.of(ZombieType.DEFAULT, 25, ZombieType.CONE, 50, ZombieType.HELMET, 25))
                )
        );
    }

    public static LevelConfig day1_5() {
        return new LevelConfig(
                1, 5, "Day 1-5: Backyard Onslaught",
                "lawn", "grasswalk",
                6.5, 10.5,
                List.of(
                        new WaveSpec("WAVE 1: OPENING ASSAULT", 14, 6.2, 0.65, 0.10,
                                Map.of(ZombieType.DEFAULT, 35, ZombieType.CONE, 50, ZombieType.HELMET, 15)),
                        new WaveSpec("WAVE 2: IRON BRIGADE!", 20, 5.0, 0.58, 0.25,
                                Map.of(ZombieType.DEFAULT, 20, ZombieType.CONE, 50, ZombieType.HELMET, 30)),
                        new WaveSpec("FINAL WAVE: BACKYARD ONSLAUGHT!", 26, 4.0, 0.50, 0.35,
                                Map.of(ZombieType.DEFAULT, 15, ZombieType.CONE, 45, ZombieType.HELMET, 40))
                )
        );
    }

    // ================= CHAPTER 2: DAY 2-1 THROUGH DAY 2-5 (CLICKERS ONLY) =================

    public static LevelConfig day2_1() {
        return new LevelConfig(
                2, 1, "Day 2-1: Quarantine Perimeter",
                "lawn2", "grasswalk",
                10.0, 9.2,
                List.of(
                        new WaveSpec("WAVE 1: CLICKER INCURSION", 6, 9.5, 0.72, 0.0,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("FINAL WAVE: PERIMETER BREACH!", 8, 8.0, 0.65, 0.15,
                                Map.of(ZombieType.CLICKER, 100))
                )
        );
    }

    public static LevelConfig day2_2() {
        return new LevelConfig(
                2, 2, "Day 2-2: Outpost Ambush",
                "lawn2", "grasswalk",
                9.0, 9.5,
                List.of(
                        new WaveSpec("WAVE 1: NIGHT STALKERS", 8, 8.5, 0.68, 0.10,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("FINAL WAVE: OUTPOST AMBUSH!", 10, 7.2, 0.60, 0.20,
                                Map.of(ZombieType.CLICKER, 100))
                )
        );
    }

    public static LevelConfig day2_3() {
        return new LevelConfig(
                2, 3, "Day 2-3: Firefly Frontline",
                "lawn2", "grasswalk",
                8.5, 9.5,
                List.of(
                        new WaveSpec("WAVE 1: FIRST WAVE", 8, 8.0, 0.68, 0.10,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("WAVE 2: SPORE HORDE!", 10, 6.8, 0.60, 0.20,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("FINAL WAVE: FIRELIGHT SIEGE!", 12, 5.8, 0.55, 0.25,
                                Map.of(ZombieType.CLICKER, 100))
                )
        );
    }

    public static LevelConfig day2_4() {
        return new LevelConfig(
                2, 4, "Day 2-4: FEDRA Sector Surge",
                "lawn2", "grasswalk",
                8.0, 9.8,
                List.of(
                        new WaveSpec("WAVE 1: SECTOR ADVANCE", 10, 7.4, 0.65, 0.15,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("WAVE 2: HEAVY VANGUARD!", 12, 6.2, 0.58, 0.25,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("FINAL WAVE: QUARANTINE OVERRUN!", 15, 5.2, 0.52, 0.30,
                                Map.of(ZombieType.CLICKER, 100))
                )
        );
    }

    public static LevelConfig day2_5() {
        return new LevelConfig(
                2, 5, "Day 2-5: Midnight Reckoning",
                "lawn2", "grasswalk",
                7.0, 10.0,
                List.of(
                        new WaveSpec("WAVE 1: DARKNESS FALLS", 12, 6.8, 0.62, 0.20,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("WAVE 2: RELENTLESS SWARM!", 15, 5.6, 0.55, 0.30,
                                Map.of(ZombieType.CLICKER, 100)),
                        new WaveSpec("FINAL WAVE: MIDNIGHT RECKONING!", 18, 4.6, 0.50, 0.35,
                                Map.of(ZombieType.CLICKER, 100))
                )
        );
    }

    // ================= CHAPTER 3: DAY 3-1 THROUGH DAY 3-5 (WHITE WALKERS ONLY) =================

    public static LevelConfig day3_1() {
        return new LevelConfig(
                3, 1, "Day 3-1: Winterfell Courtyard",
                "lawn3", "grasswalk",
                10.0, 9.2,
                List.of(
                        new WaveSpec("WAVE 1: FROST SCOUTS", 6, 9.5, 0.72, 0.0,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("FINAL WAVE: BEYOND THE WALL!", 8, 8.0, 0.65, 0.15,
                                Map.of(ZombieType.WHITE_WALKER, 100))
                )
        );
    }

    public static LevelConfig day3_2() {
        return new LevelConfig(
                3, 2, "Day 3-2: Northern Bastion",
                "lawn3", "grasswalk",
                9.0, 9.5,
                List.of(
                        new WaveSpec("WAVE 1: CHILL VANGUARD", 8, 8.5, 0.68, 0.10,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("FINAL WAVE: FROZEN MARCH!", 10, 7.2, 0.60, 0.20,
                                Map.of(ZombieType.WHITE_WALKER, 100))
                )
        );
    }

    public static LevelConfig day3_3() {
        return new LevelConfig(
                3, 3, "Day 3-3: Direwolf Gate",
                "lawn3", "grasswalk",
                8.5, 9.5,
                List.of(
                        new WaveSpec("WAVE 1: FIRST WAVE", 8, 8.0, 0.68, 0.10,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("WAVE 2: GLACIAL HORDE!", 10, 6.8, 0.60, 0.20,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("FINAL WAVE: WINTER'S WRATH!", 12, 5.8, 0.55, 0.25,
                                Map.of(ZombieType.WHITE_WALKER, 100))
                )
        );
    }

    public static LevelConfig day3_4() {
        return new LevelConfig(
                3, 4, "Day 3-4: Blizzard Siege",
                "lawn3", "grasswalk",
                8.0, 9.8,
                List.of(
                        new WaveSpec("WAVE 1: SNOWFALL ADVANCE", 10, 7.4, 0.65, 0.15,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("WAVE 2: ICE SPEAR LEGION!", 12, 6.2, 0.58, 0.25,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("FINAL WAVE: BREACH AT THE WALL!", 15, 5.2, 0.52, 0.30,
                                Map.of(ZombieType.WHITE_WALKER, 100))
                )
        );
    }

    public static LevelConfig day3_5() {
        return new LevelConfig(
                3, 5, "Day 3-5: The Long Night",
                "lawn3", "grasswalk",
                7.0, 10.0,
                List.of(
                        new WaveSpec("WAVE 1: DEAD OF WINTER", 12, 6.8, 0.62, 0.20,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("WAVE 2: ARMY OF THE DEAD!", 15, 5.6, 0.55, 0.30,
                                Map.of(ZombieType.WHITE_WALKER, 100)),
                        new WaveSpec("FINAL WAVE: THE LONG NIGHT!", 18, 4.6, 0.50, 0.35,
                                Map.of(ZombieType.WHITE_WALKER, 100))
                )
        );
    }

    public static LevelConfig chapter1Level(int stage) {
        return switch (stage) {
            case 2 -> day1_2();
            case 3 -> day1_3();
            case 4 -> day1_4();
            case 5 -> day1_5();
            default -> day1_1();
        };
    }

    public static LevelConfig chapter2Level(int stage) {
        return switch (stage) {
            case 2 -> day2_2();
            case 3 -> day2_3();
            case 4 -> day2_4();
            case 5 -> day2_5();
            default -> day2_1();
        };
    }

    public static LevelConfig chapter3Level(int stage) {
        return switch (stage) {
            case 2 -> day3_2();
            case 3 -> day3_3();
            case 4 -> day3_4();
            case 5 -> day3_5();
            default -> day3_1();
        };
    }

    public static LevelConfig forChapterAndStage(int chapter, int stage) {
        if (chapter >= 3) {
            return chapter3Level(stage);
        }
        if (chapter == 2) {
            return chapter2Level(stage);
        }
        return chapter1Level(stage);
    }

    public static LevelConfig forUser(User user) {
        if (user == null) {
            return day1_1();
        }
        return forChapterAndStage(user.getCurrentChapter(), user.getCurrentStage());
    }

    public static LevelConfig nextLevel(LevelConfig current) {
        if (current == null) {
            return day1_1();
        }
        int ch = current.getChapter();
        int st = current.getStage();
        if (st < 5) {
            return forChapterAndStage(ch, st + 1);
        } else if (ch < 3) {
            return forChapterAndStage(ch + 1, 1);
        }
        return day3_5();
    }

    // Legacy factory methods kept for compatibility
    public static LevelConfig level1() { return day1_1(); }
    public static LevelConfig level2() { return day1_2(); }
    public static LevelConfig level3() { return day1_5(); }
    public static LevelConfig adventureCampaign() { return day1_1(); }
}