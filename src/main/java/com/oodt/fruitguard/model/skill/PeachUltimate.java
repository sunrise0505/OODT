package com.oodt.fruitguard.model.skill;

import com.oodt.fruitguard.model.Enemy;

public final class PeachUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        context.heal().accept(2);
        for (Enemy target : context.targets()) target.takeDamage(95);
    }
}
