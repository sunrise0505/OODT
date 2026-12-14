package com.oodt.fruitguard.model.skill;

/** 每种水果组合一个大招策略。能量与游戏状态由控制器统一校验。 */
public interface UltimateSkill {
    void execute(UltimateContext context);
}
