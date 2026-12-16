package com.oodt.fruitguard.model;

import java.util.List;

public final class FoxEnemy extends Enemy {
    private static final double REST_SECONDS = 3;
    private static final double SPRINT_SECONDS = 1;
    private boolean sprinting;
    private double remaining = REST_SECONDS;

    public FoxEnemy(List<Vec2> path, double healthScale) {
        this(path, healthScale, 1);
    }

    public FoxEnemy(List<Vec2> path, double healthScale, double speedScale) {
        super(EnemyKind.FOX, path, healthScale, speedScale, 15);
    }

    @Override
    public void update(double deltaSeconds) {
        if (!Double.isFinite(deltaSeconds)) return;
        // 跨越冲刺边界时分段移动，确保二倍速和减速同时生效。
        while (deltaSeconds > 0 && !isDead() && !reachedEnd()) {
            double step = Math.min(deltaSeconds, remaining);
            super.update(step);
            deltaSeconds -= step;
            remaining -= step;
            if (remaining < 1e-9) {
                sprinting = !sprinting;
                remaining = sprinting ? SPRINT_SECONDS : REST_SECONDS;
            }
        }
    }

    @Override public double currentSpeed() { return super.currentSpeed() * (sprinting ? 1.6 : 1); }
    @Override public Trait trait() { return sprinting ? Trait.SPRINT : Trait.NORMAL; }
    @Override public String statusText() { return sprinting ? "冲刺中" : "蓄力中"; }
}
