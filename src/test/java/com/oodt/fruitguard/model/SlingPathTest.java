package com.oodt.fruitguard.model;

import com.oodt.fruitguard.core.GameController;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlingPathTest {
    private final Vec2 from = GameController.LAUNCHER_POSITION;
    private final Vec2 left = new Vec2(50, 385);

    private Projectile shot(FruitWeapon weapon, Vec2 aim) {
        return weapon.fire(from, aim, null).orElseThrow().launch(SlingPath.toward(from, aim), 1);
    }

    private Enemy slime(double x, double y) {
        return new SlimeEnemy(List.of(new Vec2(x,y), new Vec2(930,y)), 1);
    }

    @Test
    void previewMirrorsAtBothWallsAndExitsAboveField() {
        var a = SlingPath.toward(from, left).points();
        var b = SlingPath.toward(from, new Vec2(850,385)).points();
        assertEquals(new Vec2(10,375), a.get(1));
        assertEquals(new Vec2(890,155), a.get(2));
        assertTrue(a.getLast().y() < 0);
        for (int i=0; i<a.size(); i++) {
            assertEquals(SlingPath.WIDTH, a.get(i).x() + b.get(i).x(), .001);
            assertEquals(a.get(i).y(), b.get(i).y(), .001);
        }
        assertEquals(2, SlingPath.toward(from, new Vec2(450,260)).points().size());
    }

    @Test
    void wallDoesNotConsumeRemainingTimeOrCountAsAHit() {
        var a = shot(new OrangeWeapon(), left);
        var b = shot(new OrangeWeapon(), left);
        List<Vec2> bounces = new ArrayList<>();
        a.update(.75, List.of(), bounces::add);
        assertEquals(List.of(new Vec2(10, 375)), bounces);
        for (int i = 0; i < 75; i++) b.update(.01, List.of());
        assertEquals(0, a.position().distanceTo(b.position()), .0001);
        assertEquals(new Vec2(890,155), a.destination());
        assertFalse(a.hasHit());
        a.update(10, List.of(), bounces::add);
        assertEquals(List.of(new Vec2(10, 375), new Vec2(890, 155)), bounces);
        assertFalse(a.isAlive());
        assertTrue(a.position().y() < 0);
    }

    @Test
    void reflectedShotKeepsChargeAndSlow() {
        var enemy = slime(310,300);
        var shot = shot(new LemonWeapon(), left);
        shot.update(2,List.of(enemy));
        assertTrue(shot.hasHit());
        assertTrue(enemy.isSlowed());
        assertEquals(85-40*1.5, enemy.health(), .001);
        assertFalse(shot.isAlive());
    }

    @Test
    void piercingCannotHitTwiceWhenItReboundsPastTheSameEnemy() {
        var a = armoredTestTarget(24,375);
        var b = armoredTestTarget(290,305);
        var c = armoredTestTarget(490,255);
        var d = armoredTestTarget(650,215);
        var shot = shot(new PineappleWeapon(), left);
        shot.update(3,List.of(d,c,b,a));
        for (var e : List.of(a,b,c)) assertEquals(210 - 90 * 1.5, e.health(), .001);
        assertEquals(210, d.health(), .001);
        assertFalse(shot.isAlive());
    }

    private Enemy armoredTestTarget(double x, double y) {
        return new BoarEnemy(List.of(new Vec2(x,y), new Vec2(930,y)), 1);
    }

    @Test
    void slightlyOffCenterSlingHitsButDistantShotStillMisses() {
        var near = slime(490, 300);
        var far = slime(510, 300);
        var aim = new Vec2(450, 200);
        var first = shot(new LemonWeapon(), aim);
        first.update(1, List.of(near));
        assertTrue(near.isSlowed());
        var second = shot(new LemonWeapon(), aim);
        second.update(1, List.of(far));
        assertFalse(second.hasHit());
        assertEquals(far.maxHealth(), far.health());
    }

    @Test
    void highSpeedSegmentCannotSkipMiniSlimeAndSplashOnlyRunsOnce() {
        var parent = slime(450,325);
        parent.takeDamage(200);
        var children = parent.offspring();
        var shot = shot(new WatermelonWeapon(), new Vec2(450,200));
        shot.update(.5,children);
        assertTrue(shot.hasHit());
        assertTrue(children.stream().allMatch(Enemy::isDead));
        var fresh = slime(450,325);
        shot.update(.5,List.of(fresh));
        assertEquals(85, fresh.health());
    }

    @Test
    void pausedOrInvalidLaunchCannotStartCooldownAndClickStillStopsAtAim() {
        var game = new GameController();
        game.startLevel(1);
        assertFalse(game.shootSlingAt(from,1));
        game.togglePause();
        assertFalse(game.shootSlingAt(left,1));
        game.togglePause();
        assertTrue(game.shootSlingAt(left,1));
        assertFalse(game.shootSlingAt(left,1));
        assertEquals(1,game.statistics().shots());
        var regular = new OrangeWeapon().fire(from,left,null).orElseThrow();
        regular.update(1,List.of());
        assertEquals(left,regular.position());
        assertFalse(regular.isAlive());
    }
}
