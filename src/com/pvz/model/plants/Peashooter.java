package com.pvz.model.plants;

import com.pvz.model.board.GameBoard;
import com.pvz.model.core.Attacker;
import com.pvz.model.core.Character;
import com.pvz.model.projectiles.Pea;

public class Peashooter extends Plant implements Attacker {
    private int attackPower = 20;

    public Peashooter(int row, int col) {
        super(row, col, 100, 1.5, PlantType.PEASHOOTER);
        this.actionTimer = 1.0;
    }

    @Override
    public void action(double dt, GameBoard board) {
        if (!isAlive()) return;
        actionTimer += dt;
        if (actionTimer >= waitingTime && board.zombieAhead(row, col)) {
            actionTimer = 0.0;
            Pea pea = new Pea(x + width * 0.75, y + height * 0.25, row, attackPower);
            board.addPea(pea);
        }
    }

    @Override
    public int getAttackPower() { return attackPower; }

    @Override
    public void setAttackPower(int attackPower) { this.attackPower = attackPower; }

    @Override
    public void attack(Character target) {
        target.takeDamage(attackPower);
    }
}