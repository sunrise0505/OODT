package com.oodt.fruitguard.model;

import java.util.List;

/** 怪物抽象基类：封装路径移动、生命值、减速与奖励状态。 */
public abstract class Enemy {
    public enum Trait {
        NORMAL(""), MINI("小果冻"), SPRINT("冲刺"), ARMORED("护甲"), BROKEN("破甲"), ENRAGED("狂暴");

        private final String label;
        Trait(String label) { this.label = label; }
        public String label() { return label; }
    }

    private final EnemyKind kind;
    private final double maxHealth;
    private final double baseSpeed;
    private final int coinReward;
    private final int scoreReward;
    private final double radius;
    private final List<Vec2> path;
    private double health;
    private int segmentIndex;
    private double segmentProgress;
    private double distanceTravelled;
    private Vec2 position;
    private boolean reachedEnd;
    private boolean rewardClaimed;
    private double slowFactor = 1.0;
    private double slowRemaining;

    protected Enemy(EnemyKind kind, List<Vec2> path, double difficultyScale, double radius) {
        this.kind = kind;
        this.path = List.copyOf(path);
        this.maxHealth = kind.health() * difficultyScale;
        this.health = maxHealth;
        this.baseSpeed = kind.speed() * (0.92 + difficultyScale * 0.08);
        this.coinReward = kind.coinReward();
        this.scoreReward = kind.scoreReward();
        this.radius = radius;
        this.position = path.getFirst();
    }

    /** 按已走的路程定位分裂体，后方的小果冻在拐角处也不会脱离路线。 */
    protected Enemy(Enemy parent, double radius, double healthRatio, double speedRatio,
                    int coinReward, int scoreReward, double trailDistance) {
        this.kind = parent.kind;
        this.path = parent.path;
        this.maxHealth = parent.maxHealth * healthRatio;
        this.health = maxHealth;
        this.baseSpeed = parent.baseSpeed * speedRatio;
        this.coinReward = coinReward;
        this.scoreReward = scoreReward;
        this.radius = radius;
        this.position = path.getFirst();
        advance(Math.max(0, parent.distanceTravelled - trailDistance));
    }

    public void update(double deltaSeconds) {
        if (isDead() || reachedEnd || !Double.isFinite(deltaSeconds) || deltaSeconds <= 0) return;
        double slowed = Math.min(deltaSeconds, slowRemaining);
        double remainingDistance = currentSpeed() * slowed;
        slowRemaining -= slowed;
        if (slowRemaining <= 0) slowFactor = 1;
        remainingDistance += currentSpeed() * (deltaSeconds - slowed);
        advance(remainingDistance);
    }

    private void advance(double remainingDistance) {
        distanceTravelled += remainingDistance;
        while (remainingDistance > 0 && segmentIndex < path.size() - 1) {
            Vec2 from = path.get(segmentIndex);
            Vec2 to = path.get(segmentIndex + 1);
            double segmentLength = from.distanceTo(to);
            double available = segmentLength * (1.0 - segmentProgress);
            if (remainingDistance < available) {
                segmentProgress += remainingDistance / segmentLength;
                position = from.interpolate(to, segmentProgress);
                remainingDistance = 0;
            } else {
                remainingDistance -= available;
                segmentIndex++;
                segmentProgress = 0;
                position = path.get(segmentIndex);
            }
        }
        if (segmentIndex >= path.size() - 1) reachedEnd = true;
    }

    public final void takeDamage(double amount) {
        applyDamage(amount, false);
    }

    public final void takePiercingDamage(double amount) {
        applyDamage(amount, true);
    }

    private void applyDamage(double amount, boolean piercing) {
        if (isDead() || reachedEnd || !(amount > 0)) return;
        health = Math.max(0, health - incomingDamage(amount, piercing));
    }

    protected double incomingDamage(double amount, boolean piercing) { return amount; }
    public List<Enemy> offspring() { return List.of(); }
    public Trait trait() { return Trait.NORMAL; }
    public String displayName() { return kind.displayName(); }
    public String statusText() { return trait().label(); }

    public void slow(double factor, double seconds) {
        if (seconds <= 0 || factor >= 1 || !Double.isFinite(factor) || !Double.isFinite(seconds)) return;
        if (factor < slowFactor || slowRemaining <= 0) slowFactor = Math.max(0.25, factor);
        slowRemaining = Math.max(slowRemaining, seconds);
    }

    public double routeProgress() {
        return segmentIndex + segmentProgress;
    }

    public boolean claimReward() {
        if (!isDead() || rewardClaimed) return false;
        rewardClaimed = true;
        return true;
    }

    public EnemyKind kind() { return kind; }
    public double health() { return health; }
    public double maxHealth() { return maxHealth; }
    public double healthRatio() { return health / maxHealth; }
    public double baseSpeed() { return baseSpeed; }
    public double currentSpeed() { return baseSpeed * slowFactor; }
    public int coinReward() { return coinReward; }
    public int scoreReward() { return scoreReward; }
    public double radius() { return radius; }
    public Vec2 position() { return position; }
    public boolean isDead() { return health <= 0; }
    public boolean reachedEnd() { return reachedEnd; }
    public boolean isSlowed() { return slowFactor < 1.0; }
}
