package com.oodt.fruitguard.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnemyTest {
    private static final List<Vec2> ROAD = List.of(new Vec2(0, 0), new Vec2(2000, 0));

    @Test
    void splitFollowsTheOriginalPathAcrossCornersAndStopsAfterOneGeneration() {
        Enemy parent = new SlimeEnemy(List.of(new Vec2(0, 0), new Vec2(50, 0), new Vec2(50, 300)), 1);
        parent.update(1);
        assertTrue(parent.offspring().isEmpty());
        parent.takeDamage(85);
        List<Enemy> children = parent.offspring();
        assertEquals(2, children.size());
        Enemy first = children.getFirst();
        Enemy last = children.getLast();
        assertEquals(parent.position(), first.position());
        assertEquals(28, last.position().x(), .001);
        assertEquals(0, last.position().y(), .001);
        assertTrue(last.routeProgress() < first.routeProgress());
        last.update(1);
        assertEquals(50, last.position().x(), .001);
        assertTrue(last.position().y() > first.position().y());
        assertEquals(17, first.maxHealth(), .001);
        first.takeDamage(17);
        assertTrue(first.offspring().isEmpty());
    }

    @Test
    void foxSprintAndSlowUseTheSameClockEvenAcrossPhaseBoundaries() {
        Enemy fox = new FoxEnemy(ROAD, 1);
        fox.update(2.5);
        fox.slow(.5, 1);
        fox.update(.75);
        assertEquals(Enemy.Trait.SPRINT, fox.trait());
        assertEquals(94 * 1.6 * .5, fox.currentSpeed(), .001);
        fox.update(.75);
        assertEquals(Enemy.Trait.NORMAL, fox.trait());
        assertEquals(94 * (2.5 + .5 * .5 + 1.6 * (.5 * .5 + .5)), fox.position().x(), .001);
        fox.update(3.1);
        assertEquals(Enemy.Trait.SPRINT, fox.trait());
        assertEquals(94 * 1.6, fox.currentSpeed(), .001);
    }

    @Test
    void armorReducesExactlyThreeHitsAndPineappleBreaksItImmediately() {
        Enemy boar = new BoarEnemy(ROAD, 1);
        boar.takeDamage(0);
        for (int i = 0; i < 3; i++) boar.takeDamage(20);
        assertEquals(210 - 39, boar.health(), .001);
        assertEquals(Enemy.Trait.BROKEN, boar.trait());
        boar.takeDamage(20);
        assertEquals(151, boar.health(), .001);

        Enemy fresh = new BoarEnemy(ROAD, 1);
        Projectile shot = new PineappleWeapon().fire(new Vec2(-45, 0), fresh.position(), fresh).orElseThrow();
        shot.update(.04, List.of(fresh));
        assertEquals(Enemy.Trait.BROKEN, fresh.trait());
        assertEquals(210 - 90, fresh.health(), .001);
        fresh.takeDamage(10);
        assertEquals(110, fresh.health(), .001);
    }

    @Test
    void bossEnragesAtHalfOfScaledHealthAndDoesNotStackSpeed() {
        Enemy boss = new BossEnemy(ROAD, 2);
        boss.takeDamage(boss.maxHealth() / 2 - 1);
        assertEquals(Enemy.Trait.NORMAL, boss.trait());
        boss.takeDamage(1);
        assertEquals(Enemy.Trait.ENRAGED, boss.trait());
        boss.takeDamage(50);
        boss.slow(.5, 1);
        boss.update(1.5);
        assertEquals(boss.baseSpeed() * 1.5, boss.currentSpeed(), .001);
        assertEquals(boss.baseSpeed() * 1.5 * (1 * .5 + .5), boss.position().x(), .001);
    }

    @Test
    void enemyMovesAlongPathAndEventuallyReachesEnd() {
        Enemy enemy = new SlimeEnemy(List.of(new Vec2(0, 0), new Vec2(100, 0)), 1.0);
        enemy.update(1.0);
        assertTrue(enemy.position().x() > 0);
        assertFalse(enemy.reachedEnd());
        enemy.update(2.0);
        assertTrue(enemy.reachedEnd());
    }

    @Test
    void damageNeverProducesNegativeHealthAndRewardCanOnlyBeClaimedOnce() {
        Enemy enemy = new FoxEnemy(List.of(new Vec2(0, 0), new Vec2(100, 0)), 1.0);
        enemy.takeDamage(10_000);
        assertEquals(0, enemy.health());
        assertTrue(enemy.claimReward());
        assertFalse(enemy.claimReward());
    }

    @Test
    void slowEffectReducesMovementTemporarily() {
        List<Vec2> path = List.of(new Vec2(0, 0), new Vec2(1000, 0));
        Enemy normal = new SlimeEnemy(path, 1.0);
        Enemy slowed = new SlimeEnemy(path, 1.0);
        slowed.slow(0.5, 2.0);
        normal.update(1.0);
        slowed.update(1.0);
        assertTrue(slowed.position().x() < normal.position().x());
    }
}
