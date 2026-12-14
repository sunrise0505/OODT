package com.oodt.fruitguard.model;

public enum EnemyKind {
    SLIME("果冻怪", 85, 58, 12, 25, "击败后分裂成两只小果冻，各值 5 分"),
    FOX("疾风狐", 62, 94, 16, 32, "每跑 3 秒，提速 60% 冲刺 1 秒"),
    BOAR("铁甲野猪", 210, 39, 28, 58, "前三击减伤 35%，菠萝可直接破甲"),
    BOSS("贪吃王", 780, 30, 90, 180, "半血狂暴，提速 50%，入仓扣 3 点生命");

    private final String displayName;
    private final double health;
    private final double speed;
    private final int coinReward;
    private final int scoreReward;
    private final String description;

    EnemyKind(String displayName, double health, double speed, int coinReward, int scoreReward, String description) {
        this.displayName = displayName;
        this.health = health;
        this.speed = speed;
        this.coinReward = coinReward;
        this.scoreReward = scoreReward;
        this.description = description;
    }

    public String displayName() { return displayName; }
    public double health() { return health; }
    public double speed() { return speed; }
    public int coinReward() { return coinReward; }
    public int scoreReward() { return scoreReward; }
    public String description() { return description; }
}
