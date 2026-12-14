package com.oodt.fruitguard.model.skill;

public final class StrawberryUltimate implements UltimateSkill {
    @Override
    public void execute(UltimateContext context) {
        var front = context.front(5);
        for (int i = 0; i < front.size(); i++) front.get(i).takeDamage(230 - i * 25);
    }
}
