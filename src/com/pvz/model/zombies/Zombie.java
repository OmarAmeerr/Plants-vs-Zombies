package com.pvz.model.zombies;

import com.pvz.model.core.Attacker;
import com.pvz.model.core.Character;
import com.pvz.model.core.GameConstants;
import com.pvz.model.core.Movable;
import com.pvz.model.plants.Plant;

public abstract class Zombie extends Character implements Movable, Attacker {
    protected int attackPower;
    protected double speed;
    protected ZombieType type;
    protected int row;
    protected boolean eating;
    protected double chillTimer = 0.0;
   protected boolean charred = false;
    
    
    public Zombie(double x, int row, int health, int attackPower, double speed, double attackInterval, ZombieType type) {
        super(x, GameConstants.rowToY(row) + 10, 62, 84, health, attackInterval);
        this.row = row;
        this.attackPower = attackPower;
        this.speed = speed;
        this.type = type;
        this.eating = false;
    }

    public void act(double dt, Plant blockingPlant) {
        if (!isAlive()) return;
        if (chillTimer > 0.0) {
            chillTimer = Math.max(0.0, chillTimer - dt);
        }
        double effectiveDt = isChilled() ? dt * 0.5 : dt;

        if (blockingPlant != null && blockingPlant.isAlive()) {
            eating = true;
            actionTimer += effectiveDt;
            if (actionTimer >= waitingTime) {
                actionTimer = 0.0;
                attack(blockingPlant);
            }
        } else {
            eating = false;
            actionTimer = 0.0;
            move(effectiveDt);
        }
    }

    @Override
    public void move(double dt) {
        if (!active || eating) return;
        x -= speed * dt;
    }

    @Override
    public void attack(Character target) {
        if (target != null && target.isAlive()) {
            target.takeDamage(attackPower);
        }
    }

    public void applyChill(double duration) {
        this.chillTimer = Math.max(this.chillTimer, duration);
    }

    public boolean isChilled() {
        return chillTimer > 0.0;
    }

    @Override
    public int getAttackPower() { return attackPower; }

    @Override
    public void setAttackPower(int attackPower) { this.attackPower = attackPower; }

    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = speed; }

    public ZombieType getType() { return type; }
    public int getRow() { return row; }
    public boolean isEating() { return eating; }
    
    public boolean isCharred() {
        return charred;
    }

    public void setCharred(boolean charred) {
        this.charred = charred;
    }
    
}