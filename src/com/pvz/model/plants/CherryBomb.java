package com.pvz.model.plants;

import com.pvz.model.board.GameBoard;
import com.pvz.model.core.Attacker;
import com.pvz.model.core.Character;
import com.pvz.view.SoundManager;

public class CherryBomb extends Plant implements Attacker {
    private int attackPower = 500;
    private int blastRadius = 1; // 1 tile in every direction (3x3 area)

public CherryBomb(int row, int col) {
        super(row, col, 9999, 0.75, PlantType.CHERRY_BOMB);
    }

    @Override
    public void action(double dt, GameBoard board) {
        if (!isAlive()) return;
        actionTimer += dt;
        if (actionTimer >= waitingTime) {
            SoundManager.playSfx("cherrybomb");
            board.blast(this, row, col);
            disappear();
        }
    }

    public int getBlastRadius() { return blastRadius; }
    public void setBlastRadius(int blastRadius) { this.blastRadius = blastRadius; }

    @Override
    public int getAttackPower() { return attackPower; }

    @Override
    public void setAttackPower(int attackPower) { this.attackPower = attackPower; }

    @Override
    public void attack(Character target) {
        target.takeDamage(attackPower);
    }
}