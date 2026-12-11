package com.pvz.model.plants;

import com.pvz.model.board.GameBoard;
import com.pvz.model.projectiles.Sun;

public class SunFlower extends Plant {
    public SunFlower(int row, int col) {
        super(row, col, 100, 8.0, PlantType.SUNFLOWER);
        this.actionTimer = 4.0; // Produces first sun sooner
    }

    @Override
    public void action(double dt, GameBoard board) {
        if (!isAlive()) return;
        actionTimer += dt;
        if (actionTimer >= waitingTime) {
            actionTimer = 0.0;
            Sun sun = new Sun(x + 12, y - 10, y + 18);
            board.addSun(sun);
        }
    }
}