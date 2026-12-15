package com.pvz.model.plants;

public enum PlantType {
    SUNFLOWER("Sunflower", 50, 5.0),
    PEASHOOTER("Peashooter", 100, 5.0),
    SNOW_PEA("Snow Pea", 175, 5.0),
    WALLNUT("Wall-Nut", 50, 12.0),
    CHERRY_BOMB("Cherry Bomb", 150, 20.0);

    private final String displayName;
    private final int cost;
    private final double cooldown;

    PlantType(String displayName, int cost, double cooldown) {
        this.displayName = displayName;
        this.cost = cost;
        this.cooldown = cooldown;
    }

    public String getDisplayName() { return displayName; }
    public int getCost() { return cost; }
    public double getCooldown() { return cooldown; }
}