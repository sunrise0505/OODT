package com.oodt.fruitguard.model;

import com.oodt.fruitguard.model.skill.GrapeUltimate;

public final class GrapeWeapon extends FruitWeapon {
    public GrapeWeapon() { super(FruitKind.GRAPE, new GrapeUltimate()); }

    @Override
    protected Projectile createProjectile(Vec2 from, Vec2 aimPoint, Enemy lockedTarget) {
        return Projectile.single(from, aimPoint, lockedTarget, damage(),
                kind().projectileSpeed(), kind(), kind().color());
    }
}
