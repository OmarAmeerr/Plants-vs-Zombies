package com.pvz.model.core;

public interface Attacker {
    int getAttackPower();
    void setAttackPower(int attackPower);
    void attack(Character target);
}