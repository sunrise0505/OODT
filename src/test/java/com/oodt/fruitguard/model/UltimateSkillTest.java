package com.oodt.fruitguard.model;

import com.oodt.fruitguard.model.skill.UltimateContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class UltimateSkillTest {
    private static final List<Vec2> ROAD = List.of(new Vec2(0, 0), new Vec2(2000, 0));

    private Enemy bossAt(double x) {
        Enemy boss = new BossEnemy(ROAD, 1);
        boss.update(x / boss.baseSpeed());
        return boss;
    }

    private void cast(FruitWeapon weapon, List<Enemy> enemies) {
        weapon.useUltimate(new UltimateContext(enemies, amount -> fail("该技能不应治疗果仓")));
    }

    @Test
    void frontAttacksChooseByProgressAndSkipDeadAndEscapedTargets() {
        List<Enemy> row = IntStream.range(0, 8).mapToObj(i -> bossAt(i * 50)).toList();
        row.get(7).takeDamage(1000);
        row.get(6).update(100);
        cast(new OrangeWeapon(), row);
        assertArrayEquals(new double[]{780, 780, 780, 650, 605, 560},
                row.stream().limit(6).mapToDouble(Enemy::health).toArray(), .001);
        cast(new StrawberryWeapon(), row);
        assertArrayEquals(new double[]{780, 650, 625, 470, 400, 330},
                row.stream().limit(6).mapToDouble(Enemy::health).toArray(), .001);
    }

    @Test
    void areaSkillsHitTheDensestGroupAndOnlyBlueberrySlows() {
        List<Enemy> group = List.of(bossAt(100), bossAt(600), bossAt(700), bossAt(800));
        cast(new WatermelonWeapon(), group);
        assertEquals(780, group.getFirst().health());
        for (Enemy boss : group.subList(1, 4)) {
            assertEquals(550, boss.health());
            assertFalse(boss.isSlowed());
        }
        cast(new BlueberryWeapon(), group);
        assertFalse(group.getFirst().isSlowed());
        assertEquals(780, group.getFirst().health());
        for (Enemy boss : group.subList(1, 4)) {
            assertEquals(340, boss.health());
            assertTrue(boss.isSlowed());
            boss.update(5);
            assertFalse(boss.isSlowed());
        }
    }

    @Test
    void pineappleBreaksEvenScaledArmorAndHitsLightTargetsForLess() {
        Enemy boar = new BoarEnemy(ROAD, 2);
        Enemy slime = new SlimeEnemy(ROAD, 1);
        Enemy boss = bossAt(500);
        cast(new PineappleWeapon(), List.of(boar, slime, boss));
        assertEquals(40, boar.health());
        assertEquals(Enemy.Trait.BROKEN, boar.trait());
        assertEquals(5, slime.health());
        assertEquals(400, boss.health());
    }

    @Test
    void globalSkillsRespectBossDamageSlowAndHealingRules() {
        Enemy boss = bossAt(40);
        Enemy slime = new SlimeEnemy(ROAD, 2);
        List<Enemy> targets = List.of(slime, boss);
        cast(new GrapeWeapon(), targets);
        assertEquals(45, slime.health());
        assertEquals(685, boss.health());
        cast(new LemonWeapon(), targets);
        assertTrue(slime.isDead());
        assertEquals(615, boss.health());
        assertEquals(.28 * boss.baseSpeed(), boss.currentSpeed(), .001);
        AtomicInteger healing = new AtomicInteger();
        new PeachWeapon().useUltimate(new UltimateContext(targets, healing::addAndGet));
        assertEquals(2, healing.get());
        assertEquals(520, boss.health());
    }
}
