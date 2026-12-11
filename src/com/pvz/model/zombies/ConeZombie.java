package com.pvz.model.zombies;

public class ConeZombie extends Zombie {
    public ConeZombie(double x, int row) {
        super(x, row, 220, 18, 25.0, 0.8, ZombieType.CONE);
    }
}