package com.pvz.model.zombies;

public class DefaultZombie extends Zombie {
    public DefaultZombie(double x, int row) {
        super(x, row, 100, 15, 28.0, 0.8, ZombieType.DEFAULT);
    }
}