package com.pvz.model.core;

public abstract class Character extends MainElement {
    protected int health;
    protected int maxHealth;
    protected double waitingTime;
    protected double actionTimer;

    public Character(double x, double y, double width, double height, int health, double waitingTime) {
        super(x, y, width, height);
        this.health = health;
        this.maxHealth = health;
        this.waitingTime = waitingTime;
        this.actionTimer = 0.0;
    }

    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }

    public void setHealth(int health) {
        this.health = Math.max(0, health);
        if (this.health == 0) {
            disappear();
        }
    }

    public double getWaitingTime() { return waitingTime; }
    public void setWaitingTime(double waitingTime) { this.waitingTime = waitingTime; }

    public void takeDamage(int damage) {
        if (!active) return;
        this.health -= damage;
        if (this.health <= 0) {
            this.health = 0;
            disappear();
        }
    }

    public boolean isAlive() {
        return health > 0 && active;
    }
}