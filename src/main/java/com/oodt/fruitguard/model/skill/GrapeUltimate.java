package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;
import com.oodt.fruitguard.model.EnemyKind;

public final class GrapeUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        for (Enemy target : context.targets()) {
            target.takeDamage(target.kind() == EnemyKind.BOSS ? 95 : 125);
        }
    }
}
