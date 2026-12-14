package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;
import com.oodt.fruitguard.model.EnemyKind;

public final class WatermelonUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        for (Enemy target : context.densestGroup(220)) {
            target.takeDamage(target.kind() == EnemyKind.BOSS ? 230 : 320);
        }
    }
}
