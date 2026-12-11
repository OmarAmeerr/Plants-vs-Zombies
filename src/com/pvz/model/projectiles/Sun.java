package com.pvz.model.projectiles;

import com.pvz.model.core.MainElement;
import com.pvz.model.core.Movable;

public class Sun extends MainElement implements Movable {
    private final int value;
    private final double targetY;
    private final double fallSpeed = 70.0;
    private final double lifetime = 9.0;
    private double age = 0.0;
    private boolean collected = false;

    public Sun(double x, double startY, double targetY) {
        this(x, startY, targetY, 25);
    }

    public Sun(double x, double startY, double targetY, int value) {
        super(x, startY, 46, 46);
        this.targetY = targetY;
        this.value = value;
    }

    @Override
    public void move(double dt) {
        if (!active) return;
        if (y < targetY) {
            y = Math.min(targetY, y + fallSpeed * dt);
        }
        age += dt;
        if (age >= lifetime) {
            disappear();
        }
    }

    public int collect() {
        if (collected || !active) return 0;
        collected = true;
        disappear();
        return value;
    }

    public int getValue() { return value; }
    public boolean isCollected() { return collected; }
}