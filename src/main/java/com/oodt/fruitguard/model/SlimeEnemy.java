package com.oodt.fruitguard.model;

import java.util.List;

public final class SlimeEnemy extends Enemy {
    private final boolean mini;

    public SlimeEnemy(List<Vec2> path, double healthScale) {
        this(path, healthScale, 1);
    }

    public SlimeEnemy(List<Vec2> path, double healthScale, double speedScale) {
        super(EnemyKind.SLIME, path, healthScale, speedScale, 16);
        mini = false;
    }

    private SlimeEnemy(SlimeEnemy parent, double trailDistance) {
        super(parent, 10, .20, 1.10, 2, 5, trailDistance);
        mini = true;
    }

    @Override
    public List<Enemy> offspring() {
        if (mini || !isDead() || reachedEnd()) return List.of();
        return List.of(new SlimeEnemy(this, 0), new SlimeEnemy(this, 30));
    }

    @Override public Trait trait() { return mini ? Trait.MINI : Trait.NORMAL; }
    @Override public String displayName() { return mini ? "小果冻" : super.displayName(); }
    @Override public String statusText() { return mini ? "不再分裂" : "击败后分裂"; }
}
