package com.oodt.fruitguard.ui;

import com.oodt.fruitguard.core.GameController;
import com.oodt.fruitguard.model.*;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.*;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;

/** 手动瞄准战场：绘制原创背景、角色、怪物、弹道和准星。 */
public final class GameCanvas extends Canvas {
    public static final double WIDTH = SlingPath.WIDTH;
    public static final double HEIGHT = SlingPath.HEIGHT;

    private static final double MIN_PULL = 8;
    private static final double MAX_PULL = 45;
    private static final double BOUNCE_DURATION = .28;

    private final GameController controller;
    private final Image battleBackground = image("battle-orchard.png");
    private final Image heroAtlas = image("fruit-heroes-atlas.png");
    private final Image extraHeroAtlas = image("fruit-heroes-extra-atlas.png");
    private final Image monsterAtlas = image("monsters-atlas.png");
    private Vec2 cursor = new Vec2(520, 300);
    private double elapsed;
    private double recoil;
    private boolean slingMode = true;
    private Vec2 pressPoint;
    private String lastMessage = "";
    private double messageTime;
    private double tipTime;
    private boolean holding;
    private boolean fireKeyHeld;
    private boolean pulling;
    private boolean aimingBomb;
    private boolean pointerOnField;
    private Vec2 pullPoint = GameController.LAUNCHER_POSITION;
    private final List<FloatingEffect> effects = new ArrayList<>();

    private static final class FloatingEffect {
        final CombatFeedback event;
        double age;
        FloatingEffect(CombatFeedback event) { this.event = event; }
    }

    public GameCanvas(GameController controller) {
        super(WIDTH, HEIGHT);
        this.controller = controller;
        setFocusTraversable(true);
        setOnMouseEntered(event -> aim(new Vec2(event.getX(), event.getY())));
        setOnMouseMoved(event -> aim(new Vec2(event.getX(), event.getY())));
        setOnMouseDragged(event -> {
            aim(new Vec2(event.getX(), event.getY()));
            if (pulling) updatePull(cursor);
        });
        setOnMousePressed(event -> {
            if (aimingBomb && event.getButton() == MouseButton.SECONDARY) {
                cancelInput();
                return;
            }
            if (event.getButton() != MouseButton.PRIMARY || controller.state() != GameState.RUNNING) return;
            aim(new Vec2(event.getX(), event.getY()));
            if (aimingBomb) {
                fireBomb();
            } else if (slingMode) {
                pulling = cursor.distanceTo(GameController.LAUNCHER_POSITION) <= 86;
                pressPoint = cursor;
                pullPoint = GameController.LAUNCHER_POSITION;
                if (!pulling) tipTime = 2;
            } else {
                holding = true;
                if (controller.shootAt(cursor)) recoil = 1;
            }
            requestFocus();
        });
        setOnMouseReleased(event -> {
            if (event.getButton() != MouseButton.PRIMARY || aimingBomb) return;
            if (pulling) {
                updatePull(new Vec2(event.getX(), event.getY()));
                if (pullDistance() >= MIN_PULL && controller.shootSlingAt(slingAim(), pullDistance() / MAX_PULL)) {
                    recoil = 1;
                    tipTime = 0;
                }
            }
            holding = false;
            pulling = false;
        });
        setOnMouseExited(event -> { holding = false; pointerOnField = false; });
    }

    private void aim(Vec2 point) {
        cursor = point;
        pointerOnField = contains(point.x(), point.y());
        controller.aimAt(point);
    }

    boolean aimingBomb() { return aimingBomb; }

    void toggleBombTargeting() {
        if (controller.state() != GameState.RUNNING) return;
        boolean select = !aimingBomb;
        cancelInput();
        aimingBomb = select && controller.scoreManager().tacticalPoints() >= SpecialAttack.BOMB.cost();
        tipTime = 0;
        requestFocus();
    }

    void fireBomb() {
        if (controller.state() != GameState.RUNNING) return;
        // 拉弓时记录的是出射方向，鼠标在按钮上时记录的是离开画布前的位置。
        if (pulling || !pointerOnField) {
            if (!aimingBomb) toggleBombTargeting();
            return;
        }
        controller.aimAt(cursor);
        tipTime = 0;
        if (controller.useSpecialAttack(SpecialAttack.BOMB)) aimingBomb = false;
    }

    private void updatePull(Vec2 point) {
        Vec2 start = GameController.LAUNCHER_POSITION;
        // 相对按下位置计算，点一下角色或向上推都不会误射。
        double dx = point.x() - pressPoint.x();
        double dy = point.y() - pressPoint.y();
        if (dy < 0) { pullPoint = start; return; }
        double length = Math.hypot(dx, dy);
        if (length < 1) { pullPoint = start; return; }
        Vec2 aim = SlingPath.aimFromPull(start, dx, dy);
        pullPoint = start.interpolate(aim, -Math.min(length, MAX_PULL) / start.distanceTo(aim));
        controller.aimAt(slingAim());
    }
    private double pullDistance() { return GameController.LAUNCHER_POSITION.distanceTo(pullPoint); }
    private Vec2 slingAim() {
        Vec2 start = GameController.LAUNCHER_POSITION;
        return start.interpolate(pullPoint, -4);
    }

    void setFireKeyHeld(boolean pressed) {
        fireKeyHeld = pressed && !slingMode && !aimingBomb && controller.state() == GameState.RUNNING;
        if (fireKeyHeld) updateInput();
    }

    public void updateInput() {
        if (controller.state() != GameState.RUNNING) { cancelInput(); return; }
        if (aimingBomb && controller.scoreManager().tacticalPoints() < SpecialAttack.BOMB.cost()) cancelInput();
        if (slingMode || aimingBomb || !pointerOnField || (!holding && !fireKeyHeld)
                || !controller.selectedWeapon().ready()) return;
        // 左键保留向空地预射的玩法。按住 F 时，等目标进入准星附近再发射。
        boolean fired = holding ? controller.shootAt(cursor) : controller.shootIfTargetNear(cursor);
        if (fired) recoil = 1;
    }
    public void cancelInput() { holding = false; fireKeyHeld = false; pulling = false; aimingBomb = false; }
    public void setSlingMode(boolean value) {
        slingMode = value;
        tipTime = 3;
        cancelInput();
    }
    public boolean slingMode() { return slingMode; }
    public void resetEffects() {
        effects.clear();
        lastMessage = "";
        messageTime = recoil = 0;
        setSlingMode(true);
    }

    private static Image image(String name) {
        return new Image(GameCanvas.class.getResourceAsStream("/com/oodt/fruitguard/assets/" + name));
    }

    public void render(double deltaSeconds) {
        if (controller.state() != GameState.RUNNING) deltaSeconds = 0;
        elapsed += deltaSeconds;
        tipTime -= deltaSeconds;
        messageTime -= deltaSeconds;
        if (!lastMessage.equals(controller.message())) {
            lastMessage = controller.message();
            messageTime = 1.45;
        }
        recoil = Math.max(0, recoil - deltaSeconds * 5.5);
        GraphicsContext g = getGraphicsContext2D();
        drawBackground(g);
        if (controller.level() == null) return;
        drawRouteGuide(g, controller.level().path());
        drawEnemies(g);
        drawAimGuide(g);
        drawFruitHero(g);
        drawProjectiles(g);
        drawHint(g);
        drawBattleProgress(g);
        drawHoveredEnemy(g);
        drawEnemyIntroduction(g);
        drawFeedback(g, deltaSeconds);
        drawUltimateEffect(g);
    }

    private void drawBackground(GraphicsContext g) {
        g.drawImage(battleBackground, 0, 0, WIDTH, HEIGHT);
        Color tint = switch (controller.level() == null ? 1 : controller.level().number()) {
            case 2 -> Color.rgb(87, 52, 120, .10);
            case 3 -> Color.rgb(185, 74, 36, .13);
            case 4 -> Color.rgb(235, 95, 140, .12);
            case 5 -> Color.rgb(75, 145, 225, .15);
            case 6 -> Color.rgb(215, 165, 40, .14);
            case 7 -> Color.rgb(235, 153, 176, .14);
            case 8 -> Color.rgb(244, 181, 52, .17);
            default -> Color.rgb(29, 113, 68, .04);
        };
        g.setFill(tint);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(22, 15, 5, .65)),
                new Stop(.19, Color.TRANSPARENT),
                new Stop(.68, Color.TRANSPARENT),
                new Stop(.89, Color.rgb(26, 15, 8, .48)),
                new Stop(1, Color.rgb(20, 10, 5, .90))));
        g.fillRect(0, 0, WIDTH, HEIGHT);
    }

    private void drawRouteGuide(GraphicsContext g, List<Vec2> path) {
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(Color.rgb(255, 239, 171, .45));
        g.setLineWidth(3);
        g.setLineDashes(2, 16);
        g.beginPath();
        g.moveTo(path.getFirst().x(), path.getFirst().y());
        for (int i = 1; i < path.size(); i++) g.lineTo(path.get(i).x(), path.get(i).y());
        g.stroke();
        g.setLineDashes();
    }

    private void drawFruitHero(GraphicsContext g) {
        var kind = controller.selectedKind();
        Image atlas = kind.atlasIndex() < 4 ? heroAtlas : extraHeroAtlas;
        double cell = atlas.getWidth() / 2.0;
        double sx = (kind.atlasCell() % 2) * cell;
        double sy = (kind.atlasCell() / 2) * cell;
        Vec2 start = GameController.LAUNCHER_POSITION;
        double size = slingMode ? 112 : 144;
        double x = start.x() - (slingMode ? 67 : 0);
        double bob = Math.sin(elapsed * 2.6) * 2 + recoil * 6;
        g.setFill(Color.rgb(28, 12, 5, .45));
        g.fillOval(x - 54, 520, 108, 19);
        g.drawImage(atlas, sx, sy, cell, cell, x - size / 2, 537 - size + bob, size, size);
        if (slingMode) drawFork(g, start, kind);

        var weapon = controller.selectedWeapon();
        if (!weapon.ready()) {
            g.setFill(Color.web("#27180e"));
            g.fillRoundRect(407, 545, 86, 7, 7, 7);
            g.setFill(Color.web("#ffda69"));
            g.fillRoundRect(409, 547, 82 * (1 - weapon.cooldownRatio()), 3, 3, 3);
        }
    }

    private void drawFork(GraphicsContext g, Vec2 start, FruitKind kind) {
        g.save();
        g.translate(start.x(), start.y());
        g.setLineCap(StrokeLineCap.ROUND);
        double dx = pulling ? pullPoint.x() - start.x() : 0;
        double dy = pulling ? pullPoint.y() - start.y() : -recoil * 12;
        g.setFill(Color.rgb(25, 15, 4, .62));
        g.fillOval(-33, 47, 66, 13);
        for (int side : new int[]{-1, 1}) {
            branch(g, side, 17, "#361b0d", 0);
            branch(g, side, 13, "#995026", 0);
            branch(g, side, 7, "#d28b40", -1);
            branch(g, side, 2, "#ffd481", -3);
            for (int i = 0; i < 3; i++) {
                g.setLineWidth(4);
                g.setStroke(Color.web(i == 1 ? "#a52b15" : "#ffb12a"));
                g.strokeLine(side * 32 - 7, -15 + i * 4, side * 32 + 7, -14 + i * 4);
            }
            g.setLineWidth(6);
            g.setStroke(Color.web("#4a2010"));
            g.strokeLine(side * 32, -10, dx, dy);
            g.setLineWidth(2.8);
            g.setStroke(Color.web("#ffd86a"));
            g.strokeLine(side * 32, -11, dx, dy);
        }
        g.setFill(Color.web("#592b17"));
        g.fillRoundRect(dx - 17, dy - 3, 34, 14, 10, 10);
        if (controller.selectedWeapon().ready()) {
            g.setFill(Color.web("#fff2bb"));
            g.fillOval(dx - 13, dy - 14, 26, 26);
            Vec2 loaded = new Vec2(dx, dy - 1);
            drawAmmo(g, loaded, kind, pulling && pullDistance() >= MIN_PULL
                    ? new Vec2(-dx, -dy) : new Vec2(dx, dy - 30));
        }
        g.restore();
    }

    private void branch(GraphicsContext g, int side, double width, String color, double offset) {
        g.setLineWidth(width);
        g.setStroke(Color.web(color));
        g.beginPath();
        g.moveTo(offset, 50);
        g.lineTo(offset, 25);
        g.bezierCurveTo(offset, 13, side * 32 + offset, 26, side * 32 + offset, -19);
        g.stroke();
    }

    private void drawAimGuide(GraphicsContext g) {
        if (controller.state() != GameState.RUNNING) return;
        if (aimingBomb) {
            if (pointerOnField) drawBombRange(g);
            return;
        }
        Vec2 start = GameController.LAUNCHER_POSITION;
        if (slingMode) {
            if (!pulling || pullDistance() < MIN_PULL) return;
            var points = SlingPath.toward(start, slingAim()).points();
            for (int i = 1; i < points.size(); i++) {
                Vec2 a = points.get(i - 1), b = points.get(i);
                double length = a.distanceTo(b);
                for (double t = (elapsed * 42) % 15; t < length; t += 15) {
                    var point = a.interpolate(b, t / length);
                    if (point.y() < 60) continue;
                    g.setFill(Color.rgb(67, 33, 10, .64));
                    g.fillOval(point.x() - 3.2, point.y() - 3.2, 6.4, 6.4);
                    g.setFill(Color.web(i == 1 ? "#fffde4" : "#ffda48"));
                    g.fillOval(point.x() - 2.1, point.y() - 2.1, 4.2, 4.2);
                }
                if (i + 1 < points.size() && b.y() >= 60) {
                    g.setStroke(Color.web("#ffdf5c"));
                    g.setLineWidth(3);
                    g.strokeOval(b.x() - 9, b.y() - 9, 18, 18);
                    g.setFill(Color.WHITE);
                    g.fillOval(b.x() - 4, b.y() - 4, 8, 8);
                }
            }
            return;
        }
        Enemy hovered = hoveredEnemy();
        Vec2 aim = hovered == null ? cursor : hovered.position();
        g.setStroke(hovered == null ? Color.rgb(255,255,255,.72) : Color.web("#ffdf64"));
        g.setLineWidth(2);
        g.setLineDashes(4, 8);
        g.strokeLine(start.x(), start.y(), aim.x(), aim.y());
        g.setLineDashes();
        double radius = hovered == null ? 15 : hovered.radius() + 12;
        g.strokeArc(aim.x()-radius, aim.y()-radius, radius*2, radius*2, 135, 270, ArcType.OPEN);
        for (int side : new int[]{-1, 1})
            g.strokeLine(aim.x() + side * radius / 2, aim.y(), aim.x() + side * (radius + 6), aim.y());
        g.strokeLine(aim.x(), aim.y() + radius / 2, aim.x(), aim.y() + radius + 6);
    }

    private void drawBombRange(GraphicsContext g) {
        double radius = GameController.BOMB_RADIUS;
        double x = cursor.x() - radius, y = cursor.y() - radius;
        g.save();
        g.setFill(Color.rgb(255, 101, 29, .14));
        g.fillOval(x, y, radius * 2, radius * 2);
        g.setStroke(Color.web("#51210e", .82));
        g.setLineWidth(4);
        g.strokeOval(x, y, radius * 2, radius * 2);
        g.setStroke(Color.web("#ffe381"));
        g.setLineWidth(2);
        g.setLineDashes(9, 6);
        g.strokeOval(x, y, radius * 2, radius * 2);
        g.setLineDashes();
        g.strokeOval(cursor.x() - 9, cursor.y() - 9, 18, 18);
        g.restore();
    }

    private void drawHint(GraphicsContext g) {
        String text;
        if (controller.state() != GameState.RUNNING) return;
        if (aimingBomb) {
            long count = pointerOnField ? controller.bombTargetCount() : 0;
            text = count > 0 ? "圈内有 " + count + " 只怪物，点击投放炸弹" : "将鼠标移到怪物身上，左键投放炸弹";
        } else if (pulling) text = pullDistance() < MIN_PULL ? "向下拉动" :
                "蓄力 " + Math.round(pullDistance() * 100 / MAX_PULL) + "%   松手发射";
        else if (tipTime > 0) text = slingMode ? "向下拉弓，松手发射　触控板按 M 切换" : "移动准星瞄准，按住 F 或左键连发";
        else if (fireKeyHeld && pointerOnField && hoveredEnemy() == null) text = "按住 F，移到怪物附近即可连发";
        else if (messageTime > 0 && !lastMessage.isEmpty() && controller.introKind() == null
                && !lastMessage.startsWith("锁定") && !lastMessage.startsWith("第 ")
                && !lastMessage.startsWith("已装备")) text = lastMessage;
        else return;
        double width = Math.min(360, text.length() * 13 + 28);
        g.setFill(Color.web("#321b10", .88));
        g.fillRoundRect(450 - width/2, 394, width, 25, 22, 22);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFont(Font.font("System", FontWeight.BOLD, 12));
        g.setFill(Color.web("#fff2b2"));
        g.fillText(text, 450, 406, width - 12);
    }

    private void drawBattleProgress(GraphicsContext g) {
        double countdown = controller.waveCountdown();
        int total = controller.level().waves().size();
        int wave = controller.displayedWave();
        String line = countdown > 0 ? "第 " + (controller.clearedWaves()+1) + " 波   " + String.format("%.1f 秒", countdown)
                : "第 " + wave + " / " + total + " 波    剩余 " + controller.remainingEnemies() + " 只";
        g.setFill(Color.web("#301d12", .88));
        g.fillRoundRect(364, 13, 172, 38, 13, 13);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFill(Color.web("#fff2c4"));
        g.setFont(Font.font("System", FontWeight.BOLD, 13));
        g.fillText(line, 450, 27);
        double w = 138.0 / total;
        for (int i = 0; i < total; i++) {
            g.setFill(Color.web(i < controller.clearedWaves() ? "#97da56" : i == wave-1 ? "#ffbd43" : "#886344"));
            g.fillRoundRect(381 + i*w, 41, w-3, 3, 3, 3);
        }
    }

    private void drawHoveredEnemy(GraphicsContext g) {
        if (controller.state() != GameState.RUNNING || pulling || aimingBomb) return;
        Enemy enemy = hoveredEnemy();
        if (enemy == null || enemy.isDead()) return;
        // 让出下方的水果栏。
        double x = 16;
        double y = 78;
        g.setFill(Color.rgb(47, 29, 18, .93));
        g.fillRoundRect(x, y, 224, 64, 14, 14);
        g.setTextAlign(TextAlignment.LEFT);
        g.setTextBaseline(VPos.TOP);
        g.setFont(Font.font("System", FontWeight.BOLD, 14));
        g.setFill(Color.web("#ffe39c"));
        g.fillText(enemy.displayName(), x + 12, y + 9);
        g.setTextAlign(TextAlignment.RIGHT);
        g.setFill(traitColor(enemy.trait()));
        g.fillText(enemy.statusText(), x + 212, y + 9);
        g.setTextAlign(TextAlignment.LEFT);
        g.setFont(Font.font("System", 11));
        g.setFill(Color.WHITE);
        g.fillText("血量 " + (int) Math.ceil(enemy.health()) + "/" + (int) Math.ceil(enemy.maxHealth())
                + " · 速度 " + Math.round(enemy.currentSpeed()) + " px/s", x + 12, y + 32);
        g.fillText((slingMode ? "" : "已锁定 · ") + "击败获得 " + enemy.scoreReward() + " 分", x + 12, y + 47);
    }

    private void drawFeedback(GraphicsContext g, double dt) {
        for (CombatFeedback event : controller.drainFeedback()) effects.add(new FloatingEffect(event));
        if (effects.size() > 90) effects.subList(0, effects.size() - 90).clear();
        effects.forEach(effect -> effect.age += dt);
        effects.removeIf(effect -> effect.age >= (effect.event.type() == CombatFeedback.Type.BOUNCE
                ? BOUNCE_DURATION : 1.15));
        for (FloatingEffect effect : effects) {
            CombatFeedback event = effect.event;
            Color color = switch (event.type()) {
                case DAMAGE -> Color.WHITE;
                case REWARD -> Color.web("#ffe178");
                case ESCAPE -> Color.web("#ff8880");
                case HEAL -> Color.web("#a7ffbf");
                case SPECIAL -> Color.web("#a5eaff");
                case TRAIT -> Color.web("#ffdc78");
                case BOUNCE -> Color.web("#ffe269");
            };
            if (event.type() == CombatFeedback.Type.BOUNCE) {
                drawBounce(g, event.position(), color, effect.age / BOUNCE_DURATION);
                continue;
            }
            double alpha = Math.min(1, (1.15 - effect.age) * 2);
            g.setGlobalAlpha(alpha);
            Vec2 point = event.position();
            if (effect.age < .4) {
                g.setStroke(event.type() == CombatFeedback.Type.DAMAGE ? event.fruit().color() : color);
                g.setLineWidth(3 * (1 - effect.age / .4));
                double radius = 12 + effect.age * 100;
                g.strokeOval(point.x() - radius, point.y() - radius, radius * 2, radius * 2);
            }
            g.setTextAlign(TextAlignment.CENTER);
            g.setTextBaseline(VPos.CENTER);
            g.setFont(Font.font("System", FontWeight.BOLD, event.type() == CombatFeedback.Type.DAMAGE ? 17 : 13));
            g.setFill(Color.rgb(0, 0, 0, .65));
            double y = point.y() - 45 - effect.age * 35;
            if (event.type() == CombatFeedback.Type.REWARD) y -= 22;
            if (event.type() == CombatFeedback.Type.TRAIT) y -= 42;
            g.fillText(event.text(), point.x() + 1, y + 1);
            g.setFill(color);
            g.fillText(event.text(), point.x(), y);
        }
        g.setGlobalAlpha(1);
    }

    private void drawBounce(GraphicsContext g, Vec2 point, Color color, double progress) {
        g.save();
        g.translate(point.x(), point.y());
        if (point.x() > WIDTH / 2) g.scale(-1, 1);
        g.setGlobalAlpha(1 - progress);
        g.setStroke(color);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineWidth(3);
        double radius = 6 + progress * 23;
        g.strokeOval(-radius, -radius, radius * 2, radius * 2);
        for (int i = -2; i <= 2; i++) {
            double x = Math.cos(i * .62);
            double y = Math.sin(i * .62);
            g.setStroke(i % 2 == 0 ? Color.WHITE : color);
            g.strokeLine(x * radius, y * radius, x * (radius + 11), y * (radius + 11));
        }
        g.restore();
    }

    private Enemy hoveredEnemy() {
        return pointerOnField ? controller.targetNear(cursor) : null;
    }

    private static Color traitColor(Enemy.Trait trait) {
        return switch (trait) {
            case ARMORED -> Color.web("#a9e7ff");
            case BROKEN -> Color.web("#ffd788");
            case SPRINT -> Color.web("#fff28f");
            case ENRAGED -> Color.web("#ff967d");
            default -> Color.web("#c9f3bf");
        };
    }

    private void drawEnemies(GraphicsContext g) {
        for (Enemy enemy : controller.enemies()) {
            Vec2 p = enemy.position();
            double r = enemy.radius();
            double cell = monsterAtlas.getWidth() / 2.0;
            int index = enemy.kind().ordinal();
            double sx = (index % 2) * cell;
            double sy = (index / 2) * cell;
            double size = r * (enemy.kind() == EnemyKind.BOSS ? 4.1 : 3.35);
            double bob = Math.sin(elapsed * 5 + enemy.routeProgress()) * 3;

            g.setFill(Color.rgb(53, 27, 5, .27));
            g.fillOval(p.x() - r * 1.15, p.y() + r * .95, r * 2.3, r * .6);
            if (enemy.isSlowed()) {
                g.setFill(Color.rgb(111, 226, 255, .28));
                g.fillOval(p.x() - r * 1.55, p.y() - r * 1.45, r * 3.1, r * 2.9);
            }
            g.setGlobalAlpha(.98);
            g.drawImage(monsterAtlas, sx, sy, cell, cell,
                    p.x() - size / 2, p.y() - size * .56 + bob, size, size);
            g.setGlobalAlpha(1);

            double barWidth = enemy.trait() == Enemy.Trait.MINI ? 21 : Math.max(32, r * 2.15);
            double barY = p.y() - r * 1.7 + bob;
            g.setFill(Color.rgb(20, 27, 20, .72));
            g.fillRoundRect(p.x() - barWidth / 2, barY, barWidth, 6, 6, 6);
            g.setFill(enemy.healthRatio() > .45 ? Color.web("#72ed76") : Color.web("#ff625e"));
            g.fillRoundRect(p.x() - barWidth / 2 + 1, barY + 1,
                    Math.max(0, (barWidth - 2) * enemy.healthRatio()), 4, 4, 4);
            drawTrait(g, enemy, barY);
        }
    }

    private void drawTrait(GraphicsContext g, Enemy enemy, double barY) {
        Enemy.Trait trait = enemy.trait();
        if (trait == Enemy.Trait.NORMAL || trait == Enemy.Trait.MINI) return;
        double x = enemy.position().x();
        double y = enemy.position().y();
        Color accent = traitColor(trait);
        g.save();
        g.setStroke(accent);
        g.setLineWidth(2);
        if (trait == Enemy.Trait.SPRINT) {
            for (int line = -1; line <= 1; line++) {
                g.strokeLine(x - 32 - (line == 0 ? 8 : 0), y + line * 6, x - 17, y + line * 6);
            }
        } else if (trait == Enemy.Trait.ENRAGED) {
            double pulse = 40 + Math.sin(elapsed * 10) * 3;
            g.strokeOval(x - pulse, y - pulse, pulse * 2, pulse * 2);
        }
        String label = trait == Enemy.Trait.ARMORED ? enemy.statusText() : trait.label();
        double width = trait == Enemy.Trait.ARMORED ? 52 : 36;
        g.setFill(Color.rgb(21, 36, 29, .92));
        g.fillRoundRect(x - width / 2, barY - 18, width, 16, 8, 8);
        g.setFill(accent);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFont(Font.font("System", FontWeight.BOLD, 11));
        g.fillText(label, x, barY - 10, width - 4);
        g.restore();
    }

    private void drawProjectiles(GraphicsContext g) {
        for (Projectile projectile : controller.projectiles()) {
            Vec2 p = projectile.position();
            g.setFill(Color.rgb(255, 255, 255, .26));
            g.fillOval(p.x() - 12, p.y() - 12, 24, 24);
            drawAmmo(g, p, projectile.fruitKind(), projectile.destination());
        }
    }

    private void drawAmmo(GraphicsContext g, Vec2 p, FruitKind kind, Vec2 destination) {
        g.save();
        g.setLineWidth(1.5);
        switch (kind) {
            case ORANGE -> {
                g.setFill(kind.color());
                g.fillOval(p.x() - 8, p.y() - 8, 16, 16);
                g.setFill(Color.web("#65ad45"));
                g.fillOval(p.x() + 1, p.y() - 11, 8, 5);
            }
            case GRAPE -> {
                g.setFill(kind.color());
                g.fillOval(p.x() - 7, p.y() - 7, 9, 9);
                g.fillOval(p.x() + 1, p.y() - 4, 8, 8);
                g.fillOval(p.x() - 3, p.y() + 2, 8, 8);
            }
            case WATERMELON -> {
                g.setFill(Color.web("#38a953"));
                g.fillOval(p.x() - 11, p.y() - 11, 22, 22);
                g.setStroke(Color.web("#174e2a"));
                g.setLineWidth(2);
                g.strokeArc(p.x() - 8, p.y() - 10, 8, 20, 75, 210, ArcType.OPEN);
                g.strokeArc(p.x(), p.y() - 10, 8, 20, -105, 210, ArcType.OPEN);
            }
            case LEMON -> {
                g.setFill(Color.web("#c8f4ff"));
                g.fillPolygon(new double[]{p.x(), p.x() + 8, p.x(), p.x() - 8},
                        new double[]{p.y() - 12, p.y(), p.y() + 12, p.y()}, 4);
                g.setStroke(Color.web("#59c7ee"));
                g.strokeLine(p.x(), p.y() - 10, p.x(), p.y() + 10);
            }
            case STRAWBERRY -> {
                g.setFill(kind.color());
                g.fillPolygon(new double[]{p.x() - 9, p.x() + 9, p.x()},
                        new double[]{p.y() - 6, p.y() - 6, p.y() + 12}, 3);
                g.setFill(Color.web("#fff5b1"));
                g.fillOval(p.x() - 3, p.y() - 1, 3, 3);
                g.fillOval(p.x() + 2, p.y() + 3, 3, 3);
            }
            case PINEAPPLE -> {
                double angle = Math.toDegrees(Math.atan2(destination.y() - p.y(), destination.x() - p.x()));
                g.save();
                g.translate(p.x(), p.y());
                g.rotate(angle);
                g.setFill(kind.color());
                g.fillPolygon(new double[]{-15, 13, -15, -7}, new double[]{-5, 0, 5, 0}, 4);
                g.setStroke(Color.web("#fff3b8"));
                g.strokeLine(-20, 0, 7, 0);
                g.restore();
            }
            case BLUEBERRY -> {
                g.setFill(kind.color());
                g.fillOval(p.x() - 10, p.y() - 10, 20, 20);
                g.setStroke(Color.web("#d9f6ff"));
                g.setLineWidth(2);
                for (int i = 0; i < 3; i++) {
                    double angle = i * Math.PI / 3;
                    g.strokeLine(p.x() - 13 * Math.cos(angle), p.y() - 13 * Math.sin(angle),
                            p.x() + 13 * Math.cos(angle), p.y() + 13 * Math.sin(angle));
                }
            }
            case PEACH -> {
                g.setFill(kind.color());
                g.fillOval(p.x() - 10, p.y() - 7, 12, 16);
                g.fillOval(p.x() - 2, p.y() - 7, 12, 16);
                g.setStroke(Color.web("#e77d90"));
                g.strokeLine(p.x(), p.y() - 4, p.x(), p.y() + 7);
                g.setFill(Color.web("#8bca74"));
                g.fillOval(p.x(), p.y() - 12, 10, 5);
            }
        }
        g.restore();
    }

    private void drawEnemyIntroduction(GraphicsContext g) {
        EnemyKind kind = controller.introKind();
        if (kind == null) return;
        double alpha = Math.min(1, controller.introProgress() * 2.8);
        if (pulling) return;
        g.save();
        g.translate(90, 47);
        g.scale(.8, .8);
        g.setGlobalAlpha(alpha);
        g.setFill(Color.rgb(48, 27, 14, .90));
        g.fillRoundRect(255, 20, 390, 92, 24, 24);
        g.setStroke(Color.rgb(255, 224, 126, .82));
        g.setLineWidth(2);
        g.strokeRoundRect(255, 20, 390, 92, 24, 24);

        double cell = monsterAtlas.getWidth() / 2.0;
        int index = kind.ordinal();
        g.drawImage(monsterAtlas, (index % 2) * cell, (index / 2) * cell, cell, cell,
                267, 25, 82, 82);
        g.setTextAlign(TextAlignment.LEFT);
        g.setTextBaseline(VPos.TOP);
        g.setFill(Color.web("#ffe27b"));
        g.setFont(Font.font("System", FontWeight.EXTRA_BOLD, 18));
        g.fillText("新敌人  ·  " + kind.displayName(), 358, 34);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("System", FontWeight.NORMAL, 12));
        var level = controller.level();
        g.fillText("生命 " + level.displayedHealth(kind) + "   速度 " + level.displayedSpeed(kind)
                + "   击杀积分 " + kind.scoreReward(), 358, 62);
        g.setFill(Color.web("#cfe5d3"));
        g.fillText(kind.description(), 358, 84);
        g.restore();
    }

    private void drawUltimateEffect(GraphicsContext g) {
        if (!controller.ultimateFlashing() || controller.ultimateVisualKind() == null) return;
        FruitKind kind = controller.ultimateVisualKind();
        Color glow = kind.color().deriveColor(0, 1, 1, .34);
        g.setFill(glow);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setFont(Font.font("System", FontWeight.EXTRA_BOLD, 42));
        g.setFill(Color.WHITE);
        g.setEffect(new javafx.scene.effect.DropShadow(18, kind.color()));
        g.fillText(kind.ultimateName(), WIDTH / 2, HEIGHT / 2);
        g.setEffect(null);
    }
}
