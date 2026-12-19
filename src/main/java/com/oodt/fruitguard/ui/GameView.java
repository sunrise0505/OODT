package com.oodt.fruitguard.ui;

import com.oodt.fruitguard.core.GameController;
import com.oodt.fruitguard.core.LevelConfig;
import com.oodt.fruitguard.core.MusicManager;
import com.oodt.fruitguard.core.BattleStatistics;
import com.oodt.fruitguard.model.*;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;

/** 三段式界面：原创封面、关卡选择和手动瞄准战场。 */
public final class GameView extends StackPane {
    private final GameController controller = new GameController();
    private final MusicManager music = new MusicManager();
    private final Image coverImage = asset("cover-orchard.png");
    private final Image battleImage = asset("battle-orchard.png");
    private final Image heroAtlas = asset("fruit-heroes-atlas.png");
    private final Image extraHeroAtlas = asset("fruit-heroes-extra-atlas.png");
    private final Image monsterAtlas = asset("monsters-atlas.png");
    private final GameCanvas canvas = new GameCanvas(controller);

    private final StackPane coverScreen = new StackPane();
    private final StackPane levelScreen = new StackPane();
    private final StackPane battleScreen = new StackPane();
    private BattleHud hud;
    private final VBox overlay = new VBox(15);
    private final TilePane levelCards = new TilePane(16, 16);
    private final List<Button> musicButtons = new ArrayList<>();

    private final Label coverRecord = new Label();

    private AnimationTimer timer;
    private long lastFrame;
    private double speed = 1;
    private boolean fireKeyDown;
    private GameState lastState = GameState.MENU;

    public GameView() {
        getStyleClass().add("app-root");
        coverScreen.getChildren().addAll(fullBackground(coverImage, false), coverShade(), buildCoverContent());
        levelScreen.getChildren().addAll(fullBackground(battleImage, true), levelShade(), buildLevelContent());
        buildBattleScreen();
        getChildren().addAll(coverScreen, levelScreen, battleScreen);
        showCover();
        installKeys();
    }

    private static Image asset(String name) {
        return new Image(GameView.class.getResourceAsStream("/com/oodt/fruitguard/assets/" + name));
    }

    private ImageView fullBackground(Image image, boolean muted) {
        ImageView view = new ImageView(image);
        view.setPreserveRatio(false);
        view.fitWidthProperty().bind(widthProperty());
        view.fitHeightProperty().bind(heightProperty());
        if (muted) {
            ColorAdjust adjust = new ColorAdjust();
            adjust.setBrightness(-.18);
            adjust.setSaturation(-.15);
            view.setEffect(adjust);
        }
        return view;
    }

    private Region coverShade() {
        Region shade = new Region();
        shade.getStyleClass().add("cover-shade");
        return shade;
    }

    private Region levelShade() {
        Region shade = new Region();
        shade.getStyleClass().add("level-shade");
        return shade;
    }

    private VBox buildCoverContent() {
        Label eyebrow = new Label("A LITTLE ORCHARD. A GRAND ADVENTURE.");
        eyebrow.getStyleClass().add("cover-eyebrow");
        Label title = new Label("保卫水果");
        title.getStyleClass().add("cover-title");
        Label english = new Label("FRUIT  GUARD");
        english.getStyleClass().add("cover-title-en");
        Label desc = new Label("选择水果英雄，亲手瞄准来袭怪物。\n每一次点击，都是守住果仓的一发关键投掷。");
        desc.getStyleClass().add("cover-description");
        desc.setWrapText(true);

        HBox badges = new HBox(9,
                badge(FruitKind.values().length + " 位水果英雄"), badge(controller.levels().size() + " 个原创关卡"),
                badge("专属大招"), badge("中央瞄准"));
        Button start = new Button("开始守护  ▶");
        start.getStyleClass().add("cover-primary");
        start.setOnAction(e -> showLevelSelect());
        Button codex = new Button("角色图鉴");
        codex.getStyleClass().add("cover-secondary");
        codex.setOnAction(e -> showEncyclopedia());
        Button help = new Button("玩法说明");
        help.getStyleClass().add("cover-secondary");
        help.setOnAction(e -> showHelp());
        Button musicButton = musicButton();
        musicButton.getStyleClass().add("cover-secondary");
        HBox actions = new HBox(10, start, codex, help, musicButton);

        coverRecord.getStyleClass().add("cover-record");
        VBox box = new VBox(8, eyebrow, title, english, desc, badges, actions, coverRecord);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMaxWidth(600);
        StackPane.setAlignment(box, Pos.CENTER_LEFT);
        StackPane.setMargin(box, new Insets(20, 30, 20, 72));
        return box;
    }

    private Label badge(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("feature-badge");
        return label;
    }

    private VBox buildLevelContent() {
        Label eyebrow = new Label("CHOOSE YOUR ORCHARD");
        eyebrow.getStyleClass().add("cover-eyebrow");
        Label title = new Label("选择守护关卡");
        title.getStyleClass().add("level-title");
        Label hint = new Label("8 片果园 · 3～8 波不同节奏 · 通关后解锁下一关");
        hint.getStyleClass().add("level-subtitle");

        levelCards.setAlignment(Pos.CENTER);
        levelCards.setPrefColumns(4);
        levelCards.setPrefTileWidth(236);
        levelCards.setPrefTileHeight(204);
        levelCards.setPrefWidth(1000);
        rebuildLevelCards();
        ScrollPane levelScroll = scroll(levelCards);
        levelScroll.setMaxWidth(1040);
        levelScroll.setMaxHeight(430);
        levelScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Button back = new Button("← 返回封面");
        back.getStyleClass().add("cover-secondary");
        back.setOnAction(e -> showCover());
        VBox content = new VBox(13, eyebrow, title, hint, levelScroll, back);
        content.setAlignment(Pos.CENTER);
        content.setMaxWidth(1080);
        return content;
    }

    private void rebuildLevelCards() {
        levelCards.getChildren().setAll(controller.levels().stream().map(this::createLevelCard).toList());
    }

    private Button createLevelCard(LevelConfig level) {
        boolean locked = level.number() > controller.unlockedLevel();
        Label number = new Label(locked ? "🔒" : "0" + level.number());
        number.getStyleClass().add("level-number");
        Label name = new Label(level.name());
        name.getStyleClass().add("level-card-name");
        Label subtitle = new Label(locked ? "通关前一关后解锁" : level.subtitle());
        subtitle.getStyleClass().add("level-card-subtitle");
        Label difficulty = new Label("难度  " + difficultyDots(level.number()));
        difficulty.getStyleClass().add("level-card-data");
        Label data = new Label("初始金币  " + level.startingCoins()
                + "  ·  " + level.waves().size() + " 波敌袭");
        data.setTextAlignment(TextAlignment.CENTER);
        data.getStyleClass().add("level-card-data");
        data.setMinHeight(Region.USE_PREF_SIZE);
        int stars = controller.levelStars(level.number());
        Label record = labelWithClass("★".repeat(stars) + "☆".repeat(3 - stars)
                + "  ·  最高 " + controller.levelBestScore(level.number()), "level-card-record");
        VBox content = new VBox(4, number, name, subtitle, new Separator(), difficulty, data, record);
        content.setAlignment(Pos.CENTER);
        Button button = new Button();
        button.setGraphic(content);
        button.setPrefSize(236, 204);
        button.getStyleClass().add("level-card");
        button.setDisable(locked);
        button.setOnAction(e -> showLevelBrief(level));
        return button;
    }

    private String difficultyDots(int level) {
        int rating = Math.min(5, (level + 2) / 2);
        return "●".repeat(rating) + "○".repeat(5 - rating);
    }

    private void buildBattleScreen() {
        battleScreen.getStyleClass().add("battle-root");
        // 常用的 16:10、16:9 铺满窗口，超宽或竖屏时避免人物过度拉伸。
        battleScreen.maxWidthProperty().bind(heightProperty().multiply(1.85));
        battleScreen.maxHeightProperty().bind(widthProperty().divide(1.45));
        // 图层一起缩放，鼠标事件仍使用画布本地坐标，左右反弹边界始终可见。
        canvas.scaleXProperty().bind(battleScreen.widthProperty().divide(GameCanvas.WIDTH));
        canvas.scaleYProperty().bind(battleScreen.heightProperty().divide(GameCanvas.HEIGHT));
        hud = new BattleHud(controller, canvas, this::heroPortrait, musicButton(),
                this::showEncyclopedia, () -> speed = speed == 1 ? 2 : 1);
        overlay.setAlignment(Pos.CENTER);
        overlay.setMaxSize(460, Region.USE_PREF_SIZE);
        overlay.getStyleClass().add("overlay-card");
        StackPane curtain = new StackPane(overlay);
        curtain.getStyleClass().add("pause-shade");
        curtain.visibleProperty().bind(overlay.visibleProperty());
        overlay.setVisible(false);
        battleScreen.getChildren().addAll(canvas, hud, curtain);
    }

    private ImageView heroPortrait(FruitKind kind, double size) {
        Image atlas = kind.atlasIndex() < 4 ? heroAtlas : extraHeroAtlas;
        double cell = atlas.getWidth() / 2.0;
        ImageView view = new ImageView(atlas);
        view.setViewport(new Rectangle2D((kind.atlasCell() % 2) * cell,
                (kind.atlasCell() / 2) * cell, cell, cell));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        return view;
    }

    private Button musicButton() {
        Button button = new Button(music.enabled() ? "音乐 开" : "音乐 关");
        button.setDisable(!music.available());
        if (!music.available()) button.setTooltip(new Tooltip("当前音频设备不可用"));
        button.setOnAction(e -> {
            music.toggle();
            updateMusicButtons();
        });
        musicButtons.add(button);
        return button;
    }

    private void updateMusicButtons() {
        String text = music.enabled() ? "音乐 开" : "音乐 关";
        musicButtons.forEach(button -> button.setText(text));
    }

    private void startLevel(int number) {
        controller.startLevel(number);
        if (controller.state() != GameState.RUNNING) return;
        showOnly(battleScreen);
        overlay.setVisible(false);
        canvas.resetEffects();
        hud.refreshMode();
        hud.refresh();
        lastState = GameState.RUNNING;
        requestFocus();
    }

    private void showCover() {
        controller.returnToMenu();
        canvas.cancelInput();
        coverRecord.setText("历史最高分  " + controller.highScore());
        showOnly(coverScreen);
        requestFocus();
    }

    private void showLevelSelect() {
        controller.returnToMenu();
        canvas.cancelInput();
        rebuildLevelCards();
        showOnly(levelScreen);
        requestFocus();
    }

    private void showOnly(Node node) {
        coverScreen.setVisible(node == coverScreen);
        coverScreen.setManaged(node == coverScreen);
        levelScreen.setVisible(node == levelScreen);
        levelScreen.setManaged(node == levelScreen);
        battleScreen.setVisible(node == battleScreen);
        battleScreen.setManaged(node == battleScreen);
    }

    public void startLoop() {
        timer = new AnimationTimer() {
            @Override public void handle(long now) {
                if (lastFrame == 0) lastFrame = now;
                double dt = Math.min(.05, (now - lastFrame) / 1_000_000_000.0);
                lastFrame = now;
                if (battleScreen.isVisible()) {
                    controller.update(dt * speed);
                    canvas.updateInput();
                    canvas.render(dt);
                    hud.refresh();
                    updateOverlayForState();
                }
            }
        };
        timer.start();
    }

    public void shutdown() {
        if (timer != null) timer.stop();
        music.close();
    }

    private void installKeys() {
        sceneProperty().flatMap(scene -> scene.windowProperty())
                .flatMap(window -> window.focusedProperty()).addListener((obs, wasFocused, focused) -> {
                    if (!Boolean.TRUE.equals(focused)) {
                        fireKeyDown = false;
                        canvas.cancelInput();
                    }
                });
        addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() == KeyCode.F) {
                fireKeyDown = false;
                canvas.setFireKeyHeld(false);
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (!battleScreen.isVisible()) return;
            if (event.getCode() == KeyCode.F) {
                if (!fireKeyDown && !event.isShortcutDown()) canvas.setFireKeyHeld(true);
                fireKeyDown = true;
                event.consume();
                return;
            }
            if (controller.state() == GameState.VICTORY || controller.state() == GameState.DEFEAT) return;
            if (controller.state() == GameState.PAUSED && event.getCode() != KeyCode.P
                    && event.getCode() != KeyCode.ESCAPE) return;
            if (event.getCode() == KeyCode.SPACE) { controller.useUltimate(); event.consume(); }
            else if (event.getCode() == KeyCode.M) { hud.toggleMode(); event.consume(); }
            else if (event.getCode() == KeyCode.Q) { controller.useSpecialAttack(SpecialAttack.FROST); event.consume(); }
            else if (event.getCode() == KeyCode.E) { canvas.fireBomb(); event.consume(); }
            else if (event.getCode() == KeyCode.R) { controller.useSpecialAttack(SpecialAttack.REPAIR); event.consume(); }
            else if (event.getCode() == KeyCode.P || event.getCode() == KeyCode.ESCAPE) {
                canvas.cancelInput();
                controller.togglePause(); event.consume();
            } else {
                String digit = event.getCode().getName().replace("Numpad ", "");
                if (digit.matches("[1-8]")) {
                    controller.selectKind(FruitKind.values()[Integer.parseInt(digit) - 1]);
                    event.consume();
                }
            }
        });
        setFocusTraversable(true);
    }

    private void updateOverlayForState() {
        GameState state = controller.state();
        if (state == lastState) return;
        if (state == GameState.VICTORY) showResultOverlay(true);
        else if (state == GameState.DEFEAT) showResultOverlay(false);
        else if (state == GameState.PAUSED) showPauseOverlay();
        else if (state == GameState.RUNNING) overlay.setVisible(false);
        lastState = state;
    }

    private void showPauseOverlay() {
        overlay.getChildren().clear();
        Label title = labelWithClass("战斗暂停", "overlay-title");
        var stats = controller.statistics();
        Label text = new Label(controller.level().name() + "    第 " + controller.displayedWave() + " 波"
                + "    击败 " + stats.kills() + "    命中率 " + Math.round(stats.accuracy() * 100) + "%");
        text.getStyleClass().add("recap");
        Button resume = new Button("继续战斗");
        resume.getStyleClass().add("primary-button");
        resume.setOnAction(e -> controller.togglePause());
        Button help = new Button("查看玩法说明");
        help.setOnAction(e -> showHelp());
        Button levels = new Button("返回选关");
        levels.setOnAction(e -> confirmReturnToLevels());
        HBox actions = new HBox(10, help, levels);
        actions.setAlignment(Pos.CENTER);
        overlay.getChildren().addAll(title, text, resume, actions);
        overlay.setVisible(true);
    }

    private void showResultOverlay(boolean victory) {
        overlay.getChildren().clear();
        Label title = labelWithClass(victory ? "守护成功" : "果仓失守", "overlay-title");
        int score = controller.scoreManager().score();
        BattleStatistics stats = controller.statistics();
        int stars = victory ? BattleStatistics.starsForLives(controller.lives()) : 0;
        Label starsLabel = labelWithClass("★".repeat(stars) + "☆".repeat(3 - stars), "result-stars");
        Label result = new Label((victory ? "这一片果园安全了！" : "怪物抢走了最后一筐水果。")
                + "\n本局积分  " + score + "  ·  本关最高  " + controller.levelBestScore(controller.level().number())
                + "\n击败 " + stats.kills() + " 只 · 发射 " + stats.shots() + " 次 · 命中率 " + Math.round(stats.accuracy() * 100) + "%"
                + "\n果仓生命 " + Math.max(0, controller.lives()) + "/8 · 用时 " + (int) stats.elapsedSeconds() + " 秒");
        result.setTextAlignment(TextAlignment.CENTER);
        result.getStyleClass().add("recap");
        Button retry = new Button("再试一次");
        retry.getStyleClass().add("primary-button");
        retry.setOnAction(e -> startLevel(controller.level().number()));
        Button levels = new Button("返回选关");
        levels.setOnAction(e -> showLevelSelect());
        HBox actions = new HBox(10, retry, levels);
        if (victory && controller.level().number() < controller.levels().size()) {
            Button next = new Button("下一关 →");
            next.getStyleClass().add("primary-button");
            next.setOnAction(e -> showLevelBrief(controller.levels().get(controller.level().number())));
            actions.getChildren().add(next);
        }
        actions.setAlignment(Pos.CENTER);
        overlay.getChildren().addAll(title, starsLabel, result, actions);
        overlay.setVisible(true);
    }

    private void showEncyclopedia() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("水果英雄与怪物档案");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        VBox fruits = new VBox(10);
        fruits.setPadding(new Insets(10));
        for (FruitKind kind : FruitKind.values()) {
            fruits.getChildren().add(infoRow(kind.displayName(), heroPortrait(kind, 76),
                    "名称 " + kind.displayName() + "｜基础击打点数 " + (int) kind.damage() + "｜冷却 " + kind.cooldown() + " 秒｜弹速 "
                            + (int) kind.projectileSpeed() + "\n普通攻击：" + kind.description()
                            + "\n专属大招：" + kind.ultimateName() + " — " + kind.ultimateDescription()));
        }

        VBox monsters = new VBox(10);
        monsters.setPadding(new Insets(10));
        for (EnemyKind kind : EnemyKind.values()) {
            monsters.getChildren().add(infoRow(kind.displayName(), monsterPortrait(kind, 76),
                    "基础血量 " + (int) kind.health() + "｜基础速度 " + (int) kind.speed() + " px/s"
                            + "｜击杀积分 " + kind.scoreReward() + "｜金币 " + kind.coinReward()
                            + "\n" + kind.description()));
        }
        ScrollPane fruitScroll = scroll(fruits);
        ScrollPane monsterScroll = scroll(monsters);
        tabs.getTabs().addAll(new Tab("水果英雄", fruitScroll), new Tab("入侵怪物", monsterScroll));
        tabs.setPrefSize(720, 500);
        dialog.getDialogPane().setContent(tabs);
        showManagedDialog(dialog);
    }

    private ImageView monsterPortrait(EnemyKind kind, double size) {
        double cell = monsterAtlas.getWidth() / 2;
        ImageView view = new ImageView(monsterAtlas);
        view.setViewport(new Rectangle2D(kind.ordinal() % 2 * cell, kind.ordinal() / 2 * cell, cell, cell));
        view.setFitWidth(size);
        view.setFitHeight(size);
        return view;
    }

    private void showHelp() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("玩法说明与快捷键");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Label text = new Label("目标：阻止怪物到达果仓。果仓生命归零即失败，消灭全部波次即通关。\n\n"
                + "默认使用弹弓。在底部中央按住水果，向右下拉，松手后水果就会飞向左上方。\n"
                + "白点显示出射方向，黄点显示碰到左右墙后的路线。水果飞过顶部就会消失。\n"
                + "拉得越远，伤害和弹速越高，拉满时伤害为基础的 1.5 倍。\n"
                + "按 M 切到点击模式。点击怪物附近可锁定，按住左键连发。再按 M 切回弹弓。\n"
                + "触控板可以按住 F，滑动手指瞄准。准星变金色时连发，松开 F 停止。\n\n"
                + "1—8：切换水果。金币：升级武器。Space：释放当前水果的大招。\n"
                + "击杀增加总积分、可用积分、金币和大招能量。积分道具在右下角。\n"
                + "Q 寒霜风暴消耗 120 分，R 果仓修复消耗 200 分。\n"
                + "果实炸弹消耗 180 分。鼠标指向怪物按 E，或先点炸弹，再点怪物。右键取消，点空不扣分。\n\n"
                + "P / Esc 暂停或继续，暂停后可以返回选关；图鉴和说明窗口打开时战斗会自动暂停。\n"
                + "星级：剩余 7—8 点生命为三星，4—6 点为二星，1—3 点为一星。\n"
                + "关前可以查看实际怪物属性与阵容；通关后保存关卡成绩、星级并解锁下一关。");
        text.setWrapText(true);
        text.setMaxWidth(640);
        VBox content = new VBox(text);
        content.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(content);
        showManagedDialog(dialog);
    }

    private void showLevelBrief(LevelConfig level) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("关前准备 · " + level.name());
        ButtonType enter = new ButtonType("进入关卡", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(enter, ButtonType.CANCEL);
        Label heading = labelWithClass(level.name() + " · " + level.waves().size() + " 波敌袭", "section-title");
        Label summary = new Label(level.subtitle() + "\n初始金币 " + level.startingCoins()
                + " · 果仓生命 8 · 三星目标：至少保留 7 点生命");
        ComboBox<FruitKind> selection = new ComboBox<>();
        selection.getItems().addAll(FruitKind.values());
        selection.setConverter(new javafx.util.StringConverter<>() {
            public String toString(FruitKind kind) { return kind == null ? "" : kind.displayName() + " · " + kind.description(); }
            public FruitKind fromString(String text) { throw new UnsupportedOperationException(); }
        });
        selection.setValue(level.number() == 1 ? GameController.STARTER : controller.selectedKind());
        selection.setMaxWidth(Double.MAX_VALUE);
        String tip = "向下拉动中央弹弓，松手发射。左右墙可反弹。\n触控板推荐按 M 切到点击模式，按住 F，滑动手指瞄准怪群。";
        if (level.number() == 1) tip += "\n建议先在左下角升级西瓜，瞄准成群的果冻怪。";
        VBox content = new VBox(10, heading, summary, new Label(tip),
                new Label("首发水果（进入后仍可随时切换）"), selection,
                new Label("本关怪物属性（已计入关卡难度）"));
        var kinds = java.util.EnumSet.noneOf(EnemyKind.class);
        level.waves().forEach(wave -> wave.entries().forEach(entry -> kinds.add(entry.kind())));
        for (EnemyKind kind : kinds) {
            content.getChildren().add(infoRow(kind.displayName(), monsterPortrait(kind, 48),
                    "血量 " + level.displayedHealth(kind) + " · 初速 " + level.displayedSpeed(kind)
                            + " px/s · 击杀 " + kind.scoreReward() + " 分\n" + kind.description()));
        }
        for (int i = 0; i < level.waves().size(); i++) {
            String enemies = level.waves().get(i).entries().stream()
                    .map(entry -> entry.kind().displayName() + "×" + entry.count())
                    .collect(java.util.stream.Collectors.joining("  "));
            Label wave = new Label("第 " + (i + 1) + " 波：" + enemies);
            wave.setWrapText(true);
            content.getChildren().add(wave);
        }
        content.setPadding(new Insets(12));
        ScrollPane pane = scroll(content);
        pane.setPrefViewportWidth(640);
        pane.setPrefViewportHeight(490);
        dialog.getDialogPane().setContent(pane);
        if (showManagedDialog(dialog).orElse(ButtonType.CANCEL) == enter) {
            startLevel(level.number());
            controller.selectKind(selection.getValue());
        }
    }

    private <T> java.util.Optional<T> showManagedDialog(Dialog<T> dialog) {
        boolean resume = controller.state() == GameState.RUNNING;
        canvas.cancelInput();
        if (resume) controller.togglePause();
        if (getScene() != null) {
            dialog.initOwner(getScene().getWindow());
            dialog.getDialogPane().getStylesheets().addAll(getScene().getStylesheets());
        }
        try { return dialog.showAndWait(); }
        finally { if (resume && controller.state() == GameState.PAUSED) controller.togglePause(); }
    }

    private void confirmReturnToLevels() {
        if (controller.state() == GameState.RUNNING || controller.state() == GameState.PAUSED) {
            Alert dialog = new Alert(Alert.AlertType.CONFIRMATION, "返回选关会结束当前战斗，本局尚未结算的进度不会保存。",
                    ButtonType.OK, ButtonType.CANCEL);
            dialog.setTitle("结束当前战斗");
            dialog.setHeaderText("是否返回选关？");
            if (showManagedDialog(dialog).orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        showLevelSelect();
    }

    private ScrollPane scroll(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        return pane;
    }

    private HBox infoRow(String title, Node portrait, String detail) {
        Label titleLabel = labelWithClass(title, "info-title");
        Label detailLabel = new Label(detail);
        detailLabel.setWrapText(true);
        VBox text = new VBox(5, titleLabel, detailLabel);
        HBox box = portrait == null ? new HBox(text) : new HBox(12, portrait, text);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("info-row");
        return box;
    }

    private static Label labelWithClass(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }
}
