package com.pvz.model.plants;

import com.pvz.model.board.GameBoard;
import com.pvz.model.core.Character;
import com.pvz.model.core.GameConstants;

public abstract class Plant extends Character {
    protected int cost;
    protected PlantType type;
    protected int row;
    protected int col;

    public Plant(int row, int col, int health, double waitingTime, PlantType type) {
        super(
            GameConstants.colToX(col) + 12,
            GameConstants.rowToY(row) + 14,
            GameConstants.TILE_WIDTH - 24,
            GameConstants.TILE_HEIGHT - 24,
            health,
            waitingTime
        );
        this.row = row;
        this.col = col;
        this.type = type;
        this.cost = type.getCost();
    }

    public abstract void action(double dt, GameBoard board);

    public int getCost() { return cost; }
    public void setCost(int cost) { this.cost = cost; }
    public PlantType getType() { return type; }
    public int getRow() { return row; }
    public int getCol() { return col; }
}