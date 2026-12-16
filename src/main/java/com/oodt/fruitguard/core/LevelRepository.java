package com.oodt.fruitguard.core;

import com.oodt.fruitguard.model.EnemyKind;
import com.oodt.fruitguard.model.Vec2;

import java.util.List;

/** 关卡仓库：怪物路线与波次数据和控制逻辑分离。 */
public final class LevelRepository {
    private LevelRepository() {}

    public static List<LevelConfig> all() {
        return List.of(level1(), level2(), level3(), level4(), level5(), level6(), level7(), level8());
    }

    private static LevelConfig level1() {
        return new LevelConfig(1, "青苹果原野", "短路线 · 新手练习",
                List.of(p(-40, 300), p(135, 300), p(280, 345), p(455, 330),
                        p(620, 285), p(760, 325), p(920, 310)),
                List.of(
                        wave(e(EnemyKind.SLIME, 8, 0.90)),
                        wave(e(EnemyKind.SLIME, 5, 0.9), e(EnemyKind.FOX, 4, 1.05)),
                        wave(e(EnemyKind.BOAR, 3, 1.2), e(EnemyKind.FOX, 4, 1.0), e(EnemyKind.BOSS, 1, 1.0))
                ), 290, 0.85, 0.85);
    }

    private static LevelConfig level2() {
        return new LevelConfig(2, "葡萄峡谷", "双折线路 · 中等难度",
                List.of(p(-40, 245), p(150, 275), p(300, 365), p(480, 335),
                        p(615, 255), p(770, 300), p(920, 350)),
                List.of(
                        wave(e(EnemyKind.SLIME, 8, 0.78), e(EnemyKind.FOX, 3, 0.88)),
                        wave(e(EnemyKind.FOX, 9, 0.58), e(EnemyKind.BOAR, 3, 1.12)),
                        wave(e(EnemyKind.BOAR, 6, 0.88), e(EnemyKind.SLIME, 6, 0.53)),
                        wave(e(EnemyKind.FOX, 8, 0.44), e(EnemyKind.BOAR, 5, 0.78), e(EnemyKind.BOSS, 1, 1.0))
                ), 310, 1.0, 0.865);
    }

    private static LevelConfig level3() {
        return new LevelConfig(3, "西瓜火山", "重甲推进 · 贯穿练习",
                List.of(p(-40, 360), p(130, 330), p(285, 255), p(455, 290),
                        p(585, 375), p(735, 350), p(920, 285)),
                List.of(
                        wave(e(EnemyKind.FOX, 10, 0.53), e(EnemyKind.SLIME, 8, 0.6)),
                        wave(e(EnemyKind.BOAR, 7, 0.8), e(EnemyKind.FOX, 8, 0.47)),
                        wave(e(EnemyKind.BOAR, 9, 0.69), e(EnemyKind.SLIME, 11, 0.43)),
                        wave(e(EnemyKind.SLIME, 13, 0.4), e(EnemyKind.FOX, 6, 0.56)),
                        wave(e(EnemyKind.FOX, 11, 0.35), e(EnemyKind.BOAR, 7, 0.62), e(EnemyKind.BOSS, 1, 1.2))
                ), 340, 1.1, 0.875);
    }

    private static LevelConfig level4() {
        return new LevelConfig(4, "草莓花径", "密集短波 · 连锁清场",
                List.of(p(-40, 255), p(130, 270), p(290, 330), p(450, 260),
                        p(600, 315), p(760, 255), p(920, 315)),
                List.of(
                        wave(e(EnemyKind.SLIME, 14, 0.38)),
                        wave(e(EnemyKind.FOX, 11, 0.38), e(EnemyKind.SLIME, 10, 0.31)),
                        wave(e(EnemyKind.SLIME, 18, 0.28), e(EnemyKind.BOAR, 6, 0.69)),
                        wave(e(EnemyKind.FOX, 13, 0.33), e(EnemyKind.BOAR, 6, 0.6), e(EnemyKind.BOSS, 1, 1.0))
                ), 390, 1.15, 0.88);
    }

    private static LevelConfig level5() {
        return new LevelConfig(5, "冰蓝湖畔", "疾风突袭 · 霜爆控场",
                List.of(p(-40, 335), p(125, 290), p(265, 250), p(420, 315),
                        p(580, 250), p(740, 310), p(920, 260)),
                List.of(
                        wave(e(EnemyKind.FOX, 11, 0.47)),
                        wave(e(EnemyKind.SLIME, 14, 0.38), e(EnemyKind.FOX, 8, 0.4)),
                        wave(e(EnemyKind.FOX, 16, 0.34), e(EnemyKind.BOAR, 4, 0.75)),
                        wave(e(EnemyKind.BOAR, 7, 0.69), e(EnemyKind.FOX, 11, 0.35)),
                        wave(e(EnemyKind.SLIME, 19, 0.29), e(EnemyKind.BOSS, 1, 1.0)),
                        wave(e(EnemyKind.FOX, 18, 0.3), e(EnemyKind.BOAR, 8, 0.6), e(EnemyKind.BOSS, 1, 1.2))
                ), 440, 1.2, 0.885);
    }

    private static LevelConfig level6() {
        return new LevelConfig(6, "菠萝古堡", "重甲方阵 · 破阵攻坚",
                List.of(p(-40, 285), p(150, 285), p(335, 285), p(500, 285),
                        p(650, 325), p(780, 325), p(920, 325)),
                List.of(
                        wave(e(EnemyKind.BOAR, 10, 0.6)),
                        wave(e(EnemyKind.SLIME, 13, 0.31), e(EnemyKind.BOAR, 11, 0.55)),
                        wave(e(EnemyKind.BOAR, 13, 0.5), e(EnemyKind.BOSS, 1, 1.0)),
                        wave(e(EnemyKind.FOX, 14, 0.31), e(EnemyKind.BOAR, 13, 0.47)),
                        wave(e(EnemyKind.BOAR, 16, 0.44), e(EnemyKind.BOSS, 2, 1.4))
                ), 500, 1.25, 0.89);
    }

    private static LevelConfig level7() {
        return new LevelConfig(7, "蜜桃云境", "七波持久战 · 守护复苏",
                List.of(p(-40, 260), p(135, 350), p(290, 290), p(450, 235),
                        p(600, 325), p(750, 350), p(920, 280)),
                List.of(
                        wave(e(EnemyKind.SLIME, 14, 0.38), e(EnemyKind.FOX, 6, 0.44)),
                        wave(e(EnemyKind.BOAR, 10, 0.6), e(EnemyKind.FOX, 11, 0.35)),
                        wave(e(EnemyKind.SLIME, 22, 0.26), e(EnemyKind.BOSS, 1, 1.0)),
                        wave(e(EnemyKind.FOX, 19, 0.3), e(EnemyKind.BOAR, 6, 0.53)),
                        wave(e(EnemyKind.BOAR, 14, 0.47), e(EnemyKind.BOSS, 1, 1.0)),
                        wave(e(EnemyKind.FOX, 16, 0.28), e(EnemyKind.SLIME, 18, 0.25)),
                        wave(e(EnemyKind.BOAR, 14, 0.45), e(EnemyKind.FOX, 13, 0.3), e(EnemyKind.BOSS, 2, 1.3))
                ), 560, 1.3, 0.895);
    }

    private static LevelConfig level8() {
        return new LevelConfig(8, "丰收王庭", "八波终局 · 全员集结",
                List.of(p(-40, 330), p(130, 245), p(285, 340), p(450, 260),
                        p(610, 345), p(765, 265), p(920, 325)),
                List.of(
                        wave(e(EnemyKind.FOX, 16, 0.35), e(EnemyKind.SLIME, 13, 0.31)),
                        wave(e(EnemyKind.BOAR, 13, 0.53), e(EnemyKind.FOX, 10, 0.31)),
                        wave(e(EnemyKind.SLIME, 24, 0.25), e(EnemyKind.BOSS, 1, 1.0)),
                        wave(e(EnemyKind.FOX, 22, 0.28), e(EnemyKind.BOAR, 8, 0.47)),
                        wave(e(EnemyKind.BOAR, 16, 0.43), e(EnemyKind.BOSS, 1, 1.1)),
                        wave(e(EnemyKind.SLIME, 26, 0.22), e(EnemyKind.FOX, 16, 0.28)),
                        wave(e(EnemyKind.BOAR, 18, 0.4), e(EnemyKind.FOX, 16, 0.28)),
                        wave(e(EnemyKind.FOX, 19, 0.25), e(EnemyKind.BOAR, 16, 0.38), e(EnemyKind.BOSS, 3, 1.5))
                ), 640, 1.35, 0.90);
    }

    private static Vec2 p(double x, double y) { return new Vec2(x, y); }
    private static WaveEntry e(EnemyKind kind, int count, double interval) { return new WaveEntry(kind, count, interval); }
    private static WaveConfig wave(WaveEntry... entries) { return new WaveConfig(List.of(entries)); }
}
