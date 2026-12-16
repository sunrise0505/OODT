package com.oodt.fruitguard.core;

import com.oodt.fruitguard.model.EnemyKind;
import com.oodt.fruitguard.model.Vec2;

import java.util.List;

public record LevelConfig(int number, String name, String subtitle, List<Vec2> path,
                          List<WaveConfig> waves,
                          int startingCoins, double healthScale, double speedScale) {
    public LevelConfig {
        path = List.copyOf(path);
        waves = List.copyOf(waves);
        if (!Double.isFinite(healthScale) || healthScale <= 0 || !Double.isFinite(speedScale) || speedScale <= 0) {
            throw new IllegalArgumentException("怪物生命和速度倍率必须为有限正数");
        }
    }

    public int displayedHealth(EnemyKind kind) {
        return (int) Math.ceil(kind.health() * healthScale);
    }

    public long displayedSpeed(EnemyKind kind) {
        return Math.round(kind.speed() * speedScale);
    }
}
