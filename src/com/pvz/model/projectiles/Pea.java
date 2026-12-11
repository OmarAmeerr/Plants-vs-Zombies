package com.pvz.model.projectiles;

import com.pvz.model.core.Attacker;
import com.pvz.model.core.Character;
import com.pvz.model.core.GameConstants;
import com.pvz.model.core.MainElement;
import com.pvz.model.core.Movable;

public class Pea extends MainElement implements Movable, Attacker {
    private final int row;
    private int attackPower;
    private double speed = 340.0;

    public Pea(double x, double y, int row, int attackPower) {
        super(x, y, 18, 18);
        this.row = row;
        this.attackPower = attackPower;
    }

    @Override
    public void move(double dt) {
        if (!active) return;
        x += speed * dt;
        if (x > GameConstants.LAWN_WIDTH + 40) {
            disappear();
        }
    }

    public int getRow() { return row; }

    @Override
    public int getAttackPower() { return attackPower; }

    @Override
    public void setAttackPower(int attackPower) { this.attackPower = attackPower; }

    @Override
    public void attack(Character target) {
        target.takeDamage(attackPower);
        disappear();
    }
}