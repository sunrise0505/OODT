package com.oodt.fruitguard.model;

import java.util.List;

public final class BossEnemy extends Enemy {
    public BossEnemy(List<Vec2> path, double difficultyScale) {
        super(EnemyKind.BOSS, path, difficultyScale, 26);
    }

    @Override public Trait trait() { return healthRatio() <= .5 ? Trait.ENRAGED : Trait.NORMAL; }
    @Override public double currentSpeed() {
        return super.currentSpeed() * (trait() == Trait.ENRAGED ? 1.5 : 1);
    }
    @Override public String statusText() { return trait() == Trait.ENRAGED ? "二阶段 · 狂暴" : "一阶段"; }
}
