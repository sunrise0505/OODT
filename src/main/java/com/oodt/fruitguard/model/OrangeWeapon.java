package com.oodt.fruitguard.model;

import com.oodt.fruitguard.model.skill.OrangeUltimate;

public final class OrangeWeapon extends FruitWeapon {
    public OrangeWeapon() { super(FruitKind.ORANGE, new OrangeUltimate()); }

    @Override
    protected Projectile createProjectile(Vec2 from, Vec2 aimPoint, Enemy lockedTarget) {
        return Projectile.single(from, aimPoint, lockedTarget, damage(),
                kind().projectileSpeed(), kind(), kind().color());
    }
}
