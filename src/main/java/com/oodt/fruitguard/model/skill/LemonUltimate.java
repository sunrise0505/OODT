package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;

public final class LemonUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        for (Enemy target : context.targets()) {
            target.takeDamage(70);
            if (!target.isDead()) target.slow(.28, 6.5);
        }
    }
}
