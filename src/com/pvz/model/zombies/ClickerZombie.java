package com.pvz.model.zombies;

public class ClickerZombie extends Zombie {
    public ClickerZombie(double x, int row) {
        super(x, row, 540, 36, 24.0, 0.8, ZombieType.CLICKER);
    }
}