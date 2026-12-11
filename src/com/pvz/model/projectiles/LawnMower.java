package com.pvz.model.projectiles;

import com.pvz.model.core.GameConstants;
import com.pvz.model.core.MainElement;
import com.pvz.model.core.Movable;

public class LawnMower extends MainElement implements Movable {
    public enum State { IDLE, TRIGGERED, GONE }

    private final int row;
    private final double speed = 440.0;
    private State state = State.IDLE;

    public LawnMower(int row) {
        super(-52, GameConstants.rowToY(row) + 22, 56, 56);
        this.row = row;
    }

    public void trigger() {
        if (state == State.IDLE) {
            state = State.TRIGGERED;
        }
    }

    @Override
    public void move(double dt) {
        if (state != State.TRIGGERED) return;
        x += speed * dt;
        if (x > GameConstants.LAWN_WIDTH + 60) {
            state = State.GONE;
            disappear();
        }
    }

    public int getRow() { return row; }
    public State getState() { return state; }
    public boolean isIdle() { return state == State.IDLE; }
    public boolean isTriggered() { return state == State.TRIGGERED; }
}