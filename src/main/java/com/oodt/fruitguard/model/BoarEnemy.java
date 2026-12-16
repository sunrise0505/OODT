package com.oodt.fruitguard.model;

import java.util.List;

public final class BoarEnemy extends Enemy {
    private int armor = 3;

    public BoarEnemy(List<Vec2> path, double healthScale) {
        this(path, healthScale, 1);
    }

    public BoarEnemy(List<Vec2> path, double healthScale, double speedScale) {
        super(EnemyKind.BOAR, path, healthScale, speedScale, 19);
    }

    @Override
    protected double incomingDamage(double amount, boolean piercing) {
        if (piercing) armor = 0;
        if (armor == 0) return amount;
        armor--;
        return amount * .65;
    }

    @Override public Trait trait() { return armor > 0 ? Trait.ARMORED : Trait.BROKEN; }
    @Override public String statusText() { return armor > 0 ? "护甲 ×" + armor : "已破甲"; }
}
