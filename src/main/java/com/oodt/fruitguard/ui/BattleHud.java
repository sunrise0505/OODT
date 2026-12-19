package com.oodt.fruitguard.ui;

import com.oodt.fruitguard.core.GameController;
import com.oodt.fruitguard.model.*;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.function.BiFunction;

/** 战场浮动控件。四角只占自己的点击范围，中央的鼠标事件直接传给战场。 */
final class BattleHud extends Pane {
    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    private final GameController game;
    private final GameCanvas field;
    private final Label number = label("stage-number");
    private final Label title = label("level-name");
    private final Label coins = label("loot");
    private final Label score = label("loot");
    private final Label points = label("balance");
    private final Label bombHint = label("bomb-hint");
    private final Label selected = label("equipped");
    private final Label attributes = label("attributes");
    private final Label skill = label("skill-name");
    private final Label power = label("skill-power");
    private final Button mode = new Button();
    private final Button upgrade = new Button();
    private final Button ultimate = new Button();
    private final Canvas ring = new Canvas(94, 94);
    private final Canvas hearts = new Canvas(182, 24);
    private final EnumMap<FruitKind, Button> slots = new EnumMap<>(FruitKind.class);
    private final EnumMap<SpecialAttack, Button> items = new EnumMap<>(SpecialAttack.class);
    private final Tooltip skillInfo = tip("");
    private final Region stage, controls, fruits, tactics;
    private FruitKind shown;
    private int lastLives = -1, lastEnergy = -1, lastLevel = -1;

    BattleHud(GameController game, GameCanvas field, BiFunction<FruitKind, Double, ImageView> portrait,
              Button music, Runnable codex, Runnable changeSpeed) {
        this.game = game;
        this.field = field;
        getStyleClass().add("battle-hud");
        setPickOnBounds(false);
        var identity = column(1, title, hearts);
        identity.setAlignment(Pos.CENTER_LEFT);
        stage = row(10, crest(), identity, row(5, icon("coin", 29), coins), row(5, icon("star", 30), score));
        stage.setMouseTransparent(true);
        coins.setAccessibleText("金币");
        score.setAccessibleText("总积分");

        Button book = control("图鉴", "水果与怪物图鉴", codex);
        Button speed = new Button("1×");
        speed.getStyleClass().add("round-key");
        speed.setTooltip(tip("切换战斗速度"));
        speed.setOnAction(e -> {
            changeSpeed.run();
            speed.setText(speed.getText().equals("1×") ? "2×" : "1×");
        });
        Button pause = control("", "暂停 / 继续  (P 或 Esc)", game::togglePause);
        pause.setGraphic(symbol("M1,0 H7 V19 H1 Z M12,0 H18 V19 H12 Z", "#fff0b0"));
        music.getStyleClass().add("round-key");
        music.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        music.textProperty().addListener((obs, before, after) -> updateMusic(music));
        updateMusic(music);
        mode.getStyleClass().add("mode-key");
        mode.setOnAction(e -> toggleMode());
        mode.setTooltip(tip("按 M 切换弹弓与点击瞄准\n点击模式下按住 F，滑动触控板瞄准连发"));
        refreshMode();
        controls = row(8, mode, book, speed, music, pause);

        HBox rack = row(5);
        rack.getStyleClass().add("rack");
        for (FruitKind kind : FruitKind.values()) {
            var key = label("hotkey");
            key.setText(Integer.toString(kind.ordinal() + 1));
            var portraitTile = new StackPane(portrait.apply(kind, 44.0), key);
            StackPane.setAlignment(key, Pos.BOTTOM_LEFT);
            Button b = tile(portraitTile, kind.displayName(), () -> game.selectKind(kind));
            b.setTooltip(tip(kind.displayName() + "  ·  " + kind.description() + "\n击打 " + (int)kind.damage()
                    + "  /  冷却 " + kind.cooldown() + " 秒（一级）\n" + kind.ultimateName() + "  " + kind.ultimateDescription()));
            slots.put(kind, b);
            rack.getChildren().add(b);
        }
        upgrade.setGraphic(icon("coin", 20));
        upgrade.getStyleClass().add("upgrade");
        upgrade.setOnAction(e -> game.upgradeSelectedWeapon());
        HBox summary = row(10, selected, attributes, upgrade);
        summary.setAlignment(Pos.CENTER_LEFT);
        fruits = column(8, summary, rack);

        HBox spells = row(8);
        for (SpecialAttack a : SpecialAttack.values()) {
            var key = label("hotkey");
            key.setText(a.shortcut());
            var glyph = new StackPane(icon(a.name(), 43), key);
            StackPane.setAlignment(key, Pos.BOTTOM_LEFT);
            var cost = label("cost");
            cost.setText(switch (a) {
                case FROST -> "寒霜";
                case BOMB -> "炸弹";
                case REPAIR -> "修复";
            } + " " + a.cost());
            var b = tile(column(1, glyph, cost), a.displayName(), () -> {
                if (a == SpecialAttack.BOMB) field.toggleBombTargeting();
                else game.useSpecialAttack(a);
            });
            b.getStyleClass().add("spell");
            b.setTooltip(tip(a.displayName() + "  (" + a.shortcut() + ")\n" + a.description()));
            items.put(a, b);
            spells.getChildren().add(b);
        }
        var orb = new StackPane(ring, column(0, icon("bolt", 34), power));
        var key = label("space-key");
        key.setText("空格");
        var skillLine = row(5, skill, key);
        ultimate.setGraphic(column(0, orb, skillLine));
        ultimate.setTooltip(skillInfo);
        ultimate.getStyleClass().add("ultimate");
        ultimate.setOnAction(e -> game.useUltimate());
        tactics = row(17, column(6, points, spells, bombHint), ultimate);

        getChildren().addAll(stage, controls, fruits, tactics);
        for (Node group : getChildren()) {
            group.setManaged(false);
            group.setPickOnBounds(false);
        }
    }

    @Override protected void layoutChildren() {
        double scale = Math.min(getWidth() / 1260, getHeight() / 764);
        anchor(stage, Math.min(scale, getWidth() * .39 / (stage.prefWidth(-1) + 24)), false, false);
        anchor(controls, scale, true, false);
        anchor(fruits, scale, false, true);
        anchor(tactics, scale, true, true);
    }

    private void anchor(Region node, double scale, boolean right, boolean bottom) {
        node.autosize();
        node.setScaleX(scale);
        node.setScaleY(scale);
        double x = right ? getWidth() - (node.getWidth() + 24) * scale : 24 * scale;
        double y = bottom ? getHeight() - (node.getHeight() + 20) * scale : 18 * scale;
        node.relocate(x + node.getWidth() * (scale - 1) / 2, y + node.getHeight() * (scale - 1) / 2);
    }

    void toggleMode() {
        if (game.state() != GameState.RUNNING) return;
        field.setSlingMode(!field.slingMode());
        refreshMode();
    }

    void refreshMode() {
        shown = null;
        mode.setText((field.slingMode() ? "弹弓" : "点击") + "   M");
    }

    private void updateMusic(Button button) {
        boolean on = button.getText().endsWith("开");
        button.setGraphic(symbol("M1 7 H6 L13 1 V21 L6 15 H1 Z " + (on
                ? "M16 5 Q24 11 16 17 L15 15 Q20 11 15 7 Z"
                : "M16 7 L19 10 L22 7 L24 9 L21 12 L24 15 L22 17 L19 14 L16 17 L14 15 L17 12 L14 9 Z"), "#fff0b0"));
        if (!button.isDisabled()) button.setTooltip(tip(on ? "关闭音乐" : "开启音乐"));
    }

    void refresh() {
        var stats = game.scoreManager();
        if (!game.level().name().equals(title.getText())) {
            title.setText(game.level().name());
            number.setText("%02d".formatted(game.level().number()));
            requestLayout();
        }
        String newCoins = Integer.toString(stats.coins());
        String newScore = Integer.toString(stats.score());
        if (!coins.getText().equals(newCoins) || !score.getText().equals(newScore)) {
            coins.setText(newCoins);
            score.setText(newScore);
            requestLayout();
        }
        points.setText("可用积分  " + stats.tacticalPoints());
        boolean aimingBomb = field.aimingBomb();
        items.get(SpecialAttack.BOMB).pseudoClassStateChanged(ACTIVE, aimingBomb);
        bombHint.setText(aimingBomb ? "左键投放炸弹，右键取消" : "鼠标指向怪物，按 E 引爆");
        if (lastLives != game.lives()) drawLives(game.lives());
        if (lastEnergy != (int)stats.energy()) drawEnergy((int)stats.energy());
        var weapon = game.selectedWeapon();
        boolean playing = game.state() == GameState.RUNNING;
        if (shown != weapon.kind() || lastLevel != weapon.level()) {
            shown = weapon.kind();
            lastLevel = weapon.level();
            slots.forEach((kind, b) -> b.pseudoClassStateChanged(ACTIVE, kind == shown));
            selected.setText(shown.displayName() + "  Lv." + lastLevel);
            attributes.setText("击打 " + Math.round(weapon.damage()) + "   %.2f 秒".formatted(weapon.fireInterval()));
            skill.setText(shown.ultimateName());
            skillInfo.setText(shown.ultimateDescription());
            requestLayout();
            upgrade.setText(lastLevel == 3 ? "已满级" : weapon.upgradeCost() + "  升级");
        }
        upgrade.setDisable(!playing || lastLevel == 3 || stats.coins() < weapon.upgradeCost());
        ultimate.setDisable(!playing || stats.energy() < 100);
        ultimate.pseudoClassStateChanged(ACTIVE, !ultimate.isDisabled());
        slots.values().forEach(b -> b.setDisable(!playing));
        items.forEach((a, b) -> b.setDisable(!playing || stats.tacticalPoints() < a.cost()
                || (a == SpecialAttack.REPAIR && game.lives() >= 8)));
    }

    private StackPane crest() {
        String shape = "M0 0 L55 0 L55 46 Q51 54 27 65 Q4 54 0 46 Z";
        SVGPath badge = symbol(shape, "#b63c24");
        badge.setStroke(Color.web("#ffcf68"));
        badge.setStrokeWidth(3);
        var text = label("crest-title");
        text.setText("关卡");
        return new StackPane(badge, column(-3, text, number));
    }

    private void drawLives(int lives) {
        lastLives = lives;
        var g = hearts.getGraphicsContext2D();
        g.clearRect(0, 0, 182, 24);
        for (int i = 0; i < 8; i++) {
            g.save();
            g.translate(i * 22 + 1, 3);
            g.beginPath();
            g.appendSVGPath("M9 18 C5 14 0 11 0 6 C0 0 6 -1 9 3 C12 -1 18 0 18 6 C18 11 13 14 9 18 Z");
            g.setStroke(Color.web("#441e19"));
            g.setLineWidth(3.5);
            g.stroke();
            g.setFill(Color.web(i < lives ? "#fc4b44" : "#745145"));
            g.fill();
            if (i < lives) {
                g.setFill(Color.web("#ffbbb0"));
                g.fillOval(3, 3, 4, 3);
            }
            g.restore();
        }
    }

    private void drawEnergy(int energy) {
        lastEnergy = energy;
        var g = ring.getGraphicsContext2D();
        g.clearRect(0, 0, 94, 94);
        g.setFill(Color.web("#422314"));
        g.fillOval(0, 0, 94, 94);
        g.setLineWidth(3);
        g.setStroke(Color.web("#eeb659"));
        g.strokeOval(3, 3, 88, 88);
        g.setFill(Color.web(energy == 100 ? "#cf4b10" : "#372641"));
        g.fillOval(11, 11, 72, 72);
        g.setStroke(Color.web("#714b38"));
        g.setLineWidth(6);
        g.strokeOval(9, 9, 76, 76);
        g.setStroke(Color.web("#ffe769"));
        g.setLineCap(StrokeLineCap.ROUND);
        g.strokeArc(9, 9, 76, 76, 90, -3.6 * energy, ArcType.OPEN);
        power.setText(energy == 100 ? "就绪" : energy + "%");
    }

    private static Button control(String name, String help, Runnable action) {
        Button b = new Button(name);
        b.getStyleClass().add("round-key");
        b.setAccessibleText(help);
        b.setTooltip(tip(help));
        b.setOnAction(e -> action.run());
        return b;
    }

    private static Button tile(Node graphic, String name, Runnable action) {
        var b = new Button();
        b.setAccessibleText(name);
        b.setGraphic(graphic);
        b.setOnAction(e -> action.run());
        b.getStyleClass().add("slot");
        return b;
    }

    private static Tooltip tip(String text) {
        var tip = new Tooltip(text);
        tip.setShowDelay(Duration.millis(220));
        return tip;
    }

    private static HBox row(double gap, Node... nodes) {
        HBox box = new HBox(gap, nodes);
        box.setAlignment(Pos.CENTER);
        box.setPickOnBounds(false);
        return box;
    }

    private static VBox column(double gap, Node... nodes) {
        VBox box = new VBox(gap, nodes);
        box.setAlignment(Pos.CENTER);
        box.setPickOnBounds(false);
        return box;
    }

    private static Label label(String style) {
        var label = new Label();
        label.getStyleClass().add(style);
        label.setMouseTransparent(true);
        return label;
    }

    private static SVGPath symbol(String path, String color) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.setFill(Color.web(color));
        return svg;
    }

    private static Canvas icon(String key, int size) {
        Canvas canvas = new Canvas(size, size);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.scale(size / 40.0, size / 40.0);
        g.setLineCap(StrokeLineCap.ROUND);
        switch (key) {
            case "coin" -> {
                g.setFill(Color.web("#78400b"));
                g.fillOval(0, 1, 40, 39);
                g.setFill(Color.web("#ffe472"));
                g.fillOval(2, 2, 36, 34);
                g.setFill(Color.web("#ec9216"));
                g.fillOval(6, 6, 28, 26);
                g.setFill(Color.web("#ffdc49"));
                g.fillOval(8, 9, 24, 23);
                g.setFill(Color.web("#ae6112"));
                g.fillPolygon(new double[]{20,26,20,14}, new double[]{10,20,30,20}, 4);
            }
            case "star", "bolt" -> {
                g.beginPath();
                g.appendSVGPath(key.equals("star") ? "M20 2 L26 13 L38 15 L29 24 L31 37 L20 31 L9 37 L11 24 L2 15 L14 13 Z"
                        : "M22 2 L8 23 L18 23 L15 38 L33 14 L23 14 L29 2 Z");
                g.setStroke(Color.web("#844114"));
                g.setLineWidth(3);
                g.stroke();
                g.setFill(Color.web("#ffcf35"));
                g.fill();
                g.setLineWidth(1.5);
                g.setStroke(Color.web("#fff1a4"));
                g.stroke();
            }
            case "FROST" -> {
                g.setStroke(Color.web("#90f1ff"));
                g.setLineWidth(3.5);
                g.translate(20, 20);
                for (int i = 0; i < 6; i++) {
                    g.rotate(60);
                    g.strokeLine(0, 0, 0, -17);
                    g.strokeLine(-5, -12, 0, -8);
                    g.strokeLine(5, -12, 0, -8);
                }
            }
            case "BOMB" -> {
                g.setLineWidth(4);
                g.setStroke(Color.web("#ffb950"));
                g.strokeLine(20, 14, 25, 5);
                g.setFill(Color.web("#ff7043"));
                g.fillOval(24, 1, 9, 9);
                g.setFill(Color.web("#842c23"));
                g.fillOval(6, 11, 27, 27);
                g.setFill(Color.web("#fa5836"));
                g.fillOval(8, 11, 23, 21);
                g.setFill(Color.web("#ffc898"));
                g.fillOval(12, 15, 8, 5);
            }
            case "REPAIR" -> {
                g.setFill(Color.web("#7fbf4d"));
                g.fillRoundRect(5, 5, 30, 30, 10, 10);
                g.setFill(Color.web("#fffacd"));
                g.fillRect(10, 17, 20, 6);
                g.fillRect(17, 10, 6, 20);
            }
        }
        return canvas;
    }
}
