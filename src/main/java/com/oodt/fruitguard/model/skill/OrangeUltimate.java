package com.oodt.fruitguard.model.skill;

public final class OrangeUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        var front = context.front(3);
        for (int i = 0; i < front.size(); i++) front.get(i).takeDamage(220 - i * 45);
    }
}
