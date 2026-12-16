package com.oodt.fruitguard.core;

import com.oodt.fruitguard.model.*;

/** 工厂模式：集中屏蔽具体怪物子类的创建逻辑。 */
public final class EnemyFactory {
    private EnemyFactory() {}

    public static Enemy create(EnemyKind kind, LevelConfig level) {
        var path = level.path();
        double health = level.healthScale();
        double speed = level.speedScale();
        return switch (kind) {
            case SLIME -> new SlimeEnemy(path, health, speed);
            case FOX -> new FoxEnemy(path, health, speed);
            case BOAR -> new BoarEnemy(path, health, speed);
            case BOSS -> new BossEnemy(path, health, speed);
        };
    }
}
