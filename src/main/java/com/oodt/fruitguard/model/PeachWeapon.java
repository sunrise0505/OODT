package com.oodt.fruitguard.model;

import com.oodt.fruitguard.model.skill.PeachUltimate;

public final class PeachWeapon extends FruitWeapon {
    public PeachWeapon() { super(FruitKind.PEACH, new PeachUltimate()); }

    @Override
    protected Projectile createProjectile(Vec2 from, Vec2 aimPoint, Enemy target) {
        return Projectile.single(from, aimPoint, target, damage(),
                kind().projectileSpeed(), kind(), kind().color());
    }
}
