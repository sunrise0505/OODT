package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;

public final class BlueberryUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        for (Enemy target : context.densestGroup(200)) {
            target.takeDamage(210);
            if (!target.isDead()) target.slow(.28, 5);
        }
    }
}
