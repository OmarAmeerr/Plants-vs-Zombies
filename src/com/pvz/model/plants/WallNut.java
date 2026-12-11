package com.pvz.model.plants;

import com.pvz.model.board.GameBoard;

public class WallNut extends Plant {
    public WallNut(int row, int col) {
        super(row, col, 600, 0.0, PlantType.WALLNUT);
    }

    @Override
    public void action(double dt, GameBoard board) {
        // Pure defensive blocker
    }
}