package com.pvz.model.projectiles;

import com.pvz.model.core.Attacker;
import com.pvz.model.core.Character;
import com.pvz.model.core.GameConstants;
import com.pvz.model.core.MainElement;
import com.pvz.model.core.Movable;
import com.pvz.model.zombies.Zombie;

public class Pea extends MainElement implements Movable, Attacker {
    private final int row;
    private int attackPower;
    private double speed = 340.0;
    private final boolean frozen;

    public Pea(double x, double y, int row, int attackPower) {
        this(x, y, row, attackPower, false);
    }

    public Pea(double x, double y, int row, int attackPower, boolean frozen) {
        super(x, y, 18, 18);
        this.row = row;
        this.attackPower = attackPower;
        this.frozen = frozen;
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
    public boolean isFrozen() { return frozen; }

    @Override
    public int getAttackPower() { return attackPower; }

    @Override
    public void setAttackPower(int attackPower) { this.attackPower = attackPower; }

    @Override
    public void attack(Character target) {
        target.takeDamage(attackPower);
        if (frozen && target instanceof Zombie) {
            ((Zombie) target).applyChill(10.0);
        }
        disappear();
    }
}