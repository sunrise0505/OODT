package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;
import com.oodt.fruitguard.model.Vec2;

import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;

/** 固定施放瞬间的目标名单，策略可以伤害目标或请求治疗，不能改动波次或存档。 */
public record UltimateContext(List<Enemy> targets, IntConsumer heal) {
    public UltimateContext {
        targets = targets.stream().filter(e -> !e.isDead() && !e.reachedEnd()).toList();
    }

    List<Enemy> front(int count) {
        return targets.stream().sorted(Comparator.comparingDouble(Enemy::routeProgress).reversed())
                .limit(count).toList();
    }

    List<Enemy> densestGroup(double radius) {
        if (targets.isEmpty()) return List.of();
        Vec2 center = targets.stream().max(Comparator.comparingLong(candidate ->
                targets.stream().filter(e -> e.position().distanceTo(candidate.position()) <= radius).count()))
                .orElseThrow().position();
        return targets.stream().filter(e -> e.position().distanceTo(center) <= radius).toList();
    }
}
