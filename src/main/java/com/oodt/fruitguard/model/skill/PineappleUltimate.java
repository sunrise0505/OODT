package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;
import com.oodt.fruitguard.model.EnemyKind;

public final class PineappleUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        for (Enemy target : context.targets()) {
            boolean heavy = target.kind() == EnemyKind.BOAR || target.kind() == EnemyKind.BOSS;
            target.takePiercingDamage(heavy ? 380 : 80);
        }
    }
}
