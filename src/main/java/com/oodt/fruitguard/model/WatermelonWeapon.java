package com.oodt.fruitguard.model;

import com.oodt.fruitguard.model.skill.WatermelonUltimate;

public final class WatermelonWeapon extends FruitWeapon {
    public WatermelonWeapon() { super(FruitKind.WATERMELON, new WatermelonUltimate()); }

    @Override
    protected Projectile createProjectile(Vec2 from, Vec2 aimPoint, Enemy lockedTarget) {
        return Projectile.splash(from, aimPoint, lockedTarget, damage(), 125,
                kind().projectileSpeed(), kind(), kind().color());
    }
}
