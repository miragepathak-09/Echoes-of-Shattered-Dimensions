package view;

import controller.AudioController;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import model.GameSettings;
import model.LevelDefinition;

public class GameArenaPanel extends javax.swing.JPanel {
    public interface Listener {
        void onLevelVictory(LevelDefinition level, int score, double elapsedSeconds);
        void onPlayerDefeated(LevelDefinition level, double elapsedSeconds);
        void onProceedNextLevel(LevelDefinition completedLevel);
        void onOpenSettingsFromPause();
        void onExitToLobby();
    }

    private enum State { IDLE, RUNNING, VICTORY, DEFEAT }

    private static final String CARD_ARENA = "ARENA";
    private static final String CARD_RESULT = "RESULT";
    private static final double PLAYER_RADIUS = 18.0;
    private static final double PLAYER_SPEED = 300.0;
    private static final int PLAYER_MAX_HP = 100;

    private final Listener listener;
    private final AudioController audioController;

    private final JLabel titleLabel = new JLabel("THE DESCENT");
    private final JLabel scoreLabel = new JLabel("SCORE 0");
    private final JLabel hpLabel = new JLabel("HP " + PLAYER_MAX_HP);
    private final JLabel progressLabel = new JLabel("SLAIN 0 / 0");
    private final JLabel timerLabel = new JLabel("00:00");

    private final JPanel centerCards = new JPanel(new CardLayout());
    private final ArenaCanvas canvas = new ArenaCanvas();

    private final JLabel resultTitleLabel = new JLabel("LEVEL CLEARED", SwingConstants.CENTER);
    private final JLabel resultSubtitleLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel resultStatsLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel resultActionsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));

    private final Timer gameTimer;
    private final Random rng = new Random();

    private State state = State.IDLE;
    private LevelDefinition currentLevel;
    private GameSettings currentSettings = new GameSettings();

    private int score;
    private int kills;
    private int targetKills;
    private int playerHp = PLAYER_MAX_HP;
    private double elapsed;

    private double px;
    private double py;
    private double aimAngle = -Math.PI / 2.0;
    private int mouseX;
    private int mouseY;

    private boolean keyLeft;
    private boolean keyRight;
    private boolean keyUp;
    private boolean keyDown;

    private double dashTimer;
    private double dashCooldown;
    private double dashDirX;
    private double dashDirY;
    private double attackCooldown;
    private double relicCooldown;
    private double invulnTimer;
    private double slashFlashTimer;
    private double relicFlashTimer;
    private double spawnTimer;

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();

    public GameArenaPanel(AudioController audioController, Listener listener) {
        this.audioController = audioController;
        this.listener = listener;
        buildUi();
        this.gameTimer = new Timer(16, e -> tick());
        this.gameTimer.setCoalesce(true);
    }

    private void buildUi() {
        setBackground(ThemePalette.BG_OBSIDIAN);
        setPreferredSize(new Dimension(1200, 720));
        setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(16, 14, 20));
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        titleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 18));
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        topBar.add(titleLabel, BorderLayout.WEST);

        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 22, 0));
        statsPanel.setOpaque(false);
        styleHudLabel(scoreLabel, ThemePalette.GOLD);
        styleHudLabel(hpLabel, ThemePalette.SUCCESS_GREEN);
        styleHudLabel(progressLabel, ThemePalette.TEXT_MUTED);
        styleHudLabel(timerLabel, ThemePalette.TEXT_PRIMARY);
        statsPanel.add(scoreLabel);
        statsPanel.add(hpLabel);
        statsPanel.add(progressLabel);
        statsPanel.add(timerLabel);
        topBar.add(statsPanel, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton settingsButton = new JButton("SETTINGS");
        ThemePalette.styleSecondaryButton(settingsButton);
        settingsButton.addActionListener(e -> {
            if (listener != null) listener.onOpenSettingsFromPause();
        });
        actions.add(settingsButton);
        JButton exitButton = new JButton("EXIT TO LOBBY");
        ThemePalette.styleSecondaryButton(exitButton);
        exitButton.addActionListener(e -> {
            if (listener != null) listener.onExitToLobby();
        });
        actions.add(exitButton);
        topBar.add(actions, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        centerCards.add(canvas, CARD_ARENA);
        centerCards.add(buildResultPanel(), CARD_RESULT);
        add(centerCards, BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(new Color(16, 14, 20));
        bottomBar.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        JLabel hint = new JLabel(
                "A/D Move · W/S Vertical · Mouse Aim · LMB Slash + Wave · Space Dash · Q Relic",
                SwingConstants.CENTER);
        hint.setFont(ThemePalette.uiFont(Font.PLAIN, 11));
        hint.setForeground(ThemePalette.TEXT_MUTED);
        bottomBar.add(hint, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);

        updateHud();
    }

    private static void styleHudLabel(JLabel label, Color color) {
        label.setFont(ThemePalette.uiFont(Font.BOLD, 12));
        label.setForeground(color);
    }

    private JPanel buildResultPanel() {
        JPanel host = new JPanel(new GridBagLayout());
        host.setBackground(ThemePalette.BG_OBSIDIAN);

        JPanel card = new JPanel(new GridBagLayout());
        ThemePalette.styleCard(card);
        card.setPreferredSize(new Dimension(560, 360));

        java.awt.GridBagConstraints gbc = new java.awt.GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new java.awt.Insets(0, 0, 8, 0);
        resultTitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 30));
        resultTitleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        card.add(resultTitleLabel, gbc);

        gbc.gridy = 1;
        gbc.insets = new java.awt.Insets(0, 0, 14, 0);
        resultSubtitleLabel.setFont(ThemePalette.displayFont(Font.BOLD, 15));
        resultSubtitleLabel.setForeground(ThemePalette.CRIMSON_BRIGHT);
        card.add(resultSubtitleLabel, gbc);

        gbc.gridy = 2;
        gbc.insets = new java.awt.Insets(0, 0, 26, 0);
        resultStatsLabel.setFont(ThemePalette.uiFont(Font.BOLD, 13));
        resultStatsLabel.setForeground(ThemePalette.GOLD);
        card.add(resultStatsLabel, gbc);

        resultActionsPanel.setOpaque(false);
        gbc.gridy = 3;
        gbc.insets = new java.awt.Insets(0, 0, 0, 0);
        card.add(resultActionsPanel, gbc);

        host.add(card);
        return host;
    }

    public void applySettings(GameSettings settings) {
        this.currentSettings = settings != null ? settings.copy() : new GameSettings();
    }

    public void startLevel(LevelDefinition level, GameSettings settings) {
        if (level == null) return;
        this.currentLevel = level;
        this.currentSettings = settings != null ? settings.copy() : new GameSettings();
        this.state = State.RUNNING;

        this.score = 0;
        this.kills = 0;
        this.targetKills = Math.max(1, level.getEnemyQuota());
        this.playerHp = PLAYER_MAX_HP;
        this.elapsed = 0.0;

        this.dashTimer = 0.0;
        this.dashCooldown = 0.0;
        this.attackCooldown = 0.0;
        this.relicCooldown = 0.0;
        this.invulnTimer = 1.0;
        this.slashFlashTimer = 0.0;
        this.relicFlashTimer = 0.0;
        this.spawnTimer = 0.4;

        this.keyLeft = false;
        this.keyRight = false;
        this.keyUp = false;
        this.keyDown = false;

        enemies.clear();
        waves.clear();
        sparks.clear();

        int w = arenaWidth();
        int h = arenaHeight();
        this.px = w / 2.0;
        this.py = h * 0.62;
        this.mouseX = (int) px;
        this.mouseY = (int) (py - 120);
        this.aimAngle = -Math.PI / 2.0;

        this.rng.setSeed(System.nanoTime() ^ level.getLevelId().hashCode());
        for (int i = 0; i < Math.min(3, targetKills); i++) {
            spawnEnemy();
        }

        showCard(CARD_ARENA);
        updateHud();
        canvas.repaint();
        gameTimer.start();
        SwingUtilities.invokeLater(canvas::requestFocusInWindow);
    }

    private void showCard(String card) {
        ((CardLayout) centerCards.getLayout()).show(centerCards, card);
        centerCards.revalidate();
        centerCards.repaint();
    }

    private int arenaWidth() {
        int w = canvas.getWidth();
        return w > 100 ? w : 1120;
    }

    private int arenaHeight() {
        int h = canvas.getHeight();
        return h > 100 ? h : 560;
    }

    private void updateHud() {
        if (currentLevel == null) {
            titleLabel.setText("THE DESCENT");
        } else {
            titleLabel.setText("LEVEL " + currentLevel.getRomanNumeral() + " · " + currentLevel.getTitle());
        }
        scoreLabel.setText(String.format("SCORE %,d", score));
        hpLabel.setText("HP " + Math.max(0, playerHp));
        hpLabel.setForeground(playerHp > 35 ? ThemePalette.SUCCESS_GREEN : ThemePalette.ERROR_RED);
        progressLabel.setText("SLAIN " + kills + " / " + targetKills);
        int totalSec = (int) elapsed;
        timerLabel.setText(String.format("%02d:%02d", totalSec / 60, totalSec % 60));
    }

    private void tick() {
        if (state != State.RUNNING || !isShowing()) return;
        double dt = 0.016;
        elapsed += dt;

        dashCooldown = Math.max(0.0, dashCooldown - dt);
        attackCooldown = Math.max(0.0, attackCooldown - dt);
        relicCooldown = Math.max(0.0, relicCooldown - dt);
        invulnTimer = Math.max(0.0, invulnTimer - dt);
        slashFlashTimer = Math.max(0.0, slashFlashTimer - dt);
        relicFlashTimer = Math.max(0.0, relicFlashTimer - dt);

        int w = arenaWidth();
        int h = arenaHeight();

        double moveX = (keyRight ? 1.0 : 0.0) - (keyLeft ? 1.0 : 0.0);
        double moveY = (keyDown ? 1.0 : 0.0) - (keyUp ? 1.0 : 0.0);
        double moveLen = Math.hypot(moveX, moveY);
        if (moveLen > 0.001) {
            moveX /= moveLen;
            moveY /= moveLen;
        }

        if (dashTimer > 0.0) {
            dashTimer = Math.max(0.0, dashTimer - dt);
            px += dashDirX * 760.0 * dt;
            py += dashDirY * 760.0 * dt;
            addSpark(px, py, ThemePalette.TESSERACT_BLUE);
        } else {
            px += moveX * PLAYER_SPEED * dt;
            py += moveY * PLAYER_SPEED * dt;
        }
        px = clamp(px, 36.0, w - 36.0);
        py = clamp(py, 36.0, h - 36.0);

        aimAngle = Math.atan2(mouseY - py, mouseX - px);

        spawnTimer -= dt;
        if (spawnTimer <= 0.0 && kills + enemies.size() < targetKills && enemies.size() < 5) {
            spawnEnemy();
            spawnTimer = 1.35;
        }

        for (Enemy enemy : enemies) {
            double dx = px - enemy.x;
            double dy = py - enemy.y;
            double dist = Math.max(1e-6, Math.hypot(dx, dy));
            enemy.x += dx / dist * enemy.speed * dt;
            enemy.y += dy / dist * enemy.speed * dt;
            if (dist < enemy.radius + PLAYER_RADIUS && invulnTimer <= 0.0) {
                playerHp -= enemy.damage;
                invulnTimer = 0.8;
                if (audioController != null) audioController.playSfx(AudioController.Sfx.HIT);
                burst(enemy.x, enemy.y, ThemePalette.ERROR_RED, 10);
                updateHud();
                if (playerHp <= 0) {
                    finishDefeat();
                    return;
                }
            }
        }

        Iterator<Wave> waveIterator = waves.iterator();
        while (waveIterator.hasNext()) {
            Wave wave = waveIterator.next();
            wave.x += wave.vx * dt;
            wave.y += wave.vy * dt;
            wave.life -= dt;
            if (wave.life <= 0.0 || wave.x < -20 || wave.y < -20 || wave.x > w + 20 || wave.y > h + 20) {
                waveIterator.remove();
                continue;
            }
            for (int i = 0; i < enemies.size(); i++) {
                Enemy enemy = enemies.get(i);
                if (Math.hypot(enemy.x - wave.x, enemy.y - wave.y) < enemy.radius + wave.radius) {
                    enemy.hp -= wave.damage;
                    burst(wave.x, wave.y, enemy.color, 6);
                    if (audioController != null) audioController.playSfx(AudioController.Sfx.HIT);
                    if (enemy.hp <= 0) killEnemy(enemy);
                    waveIterator.remove();
                    break;
                }
            }
            if (state != State.RUNNING) return;
        }

        Iterator<Spark> sparkIterator = sparks.iterator();
        while (sparkIterator.hasNext()) {
            Spark spark = sparkIterator.next();
            spark.x += spark.vx * dt;
            spark.y += spark.vy * dt;
            spark.vx *= 0.96;
            spark.vy *= 0.96;
            spark.life -= dt;
            if (spark.life <= 0.0) sparkIterator.remove();
        }

        updateHud();
        canvas.repaint();
    }

    private void spawnEnemy() {
        int w = arenaWidth();
        int h = arenaHeight();
        double ex = 60;
        double ey = 60;
        int attempts = 0;
        do {
            int edge = rng.nextInt(4);
            switch (edge) {
                case 0 -> {
                    ex = 60 + rng.nextDouble() * Math.max(1, w - 120);
                    ey = 56;
                }
                case 1 -> {
                    ex = 60 + rng.nextDouble() * Math.max(1, w - 120);
                    ey = Math.max(56, h - 56);
                }
                case 2 -> {
                    ex = 56;
                    ey = 60 + rng.nextDouble() * Math.max(1, h - 120);
                }
                default -> {
                    ex = Math.max(56, w - 56);
                    ey = 60 + rng.nextDouble() * Math.max(1, h - 120);
                }
            }
            attempts++;
        } while (Math.hypot(ex - px, ey - py) < 220 && attempts < 24);

        Enemy enemy = new Enemy();
        enemy.x = ex;
        enemy.y = ey;
        enemy.radius = 15 + rng.nextInt(8);
        enemy.maxHp = 45 + targetKills * 4;
        enemy.hp = enemy.maxHp;
        enemy.speed = 70 + targetKills * 5 + rng.nextInt(22);
        enemy.damage = 8 + targetKills / 2;
        enemy.color = enemyColor();
        enemies.add(enemy);
    }

    private Color enemyColor() {
        Color base = accentColor();
        int shift = rng.nextInt(40) - 20;
        return new Color(
                clampInt(base.getRed() + shift, 70, 255),
                clampInt(base.getGreen() + shift, 60, 255),
                clampInt(base.getBlue() + shift, 60, 255));
    }

    private Color accentColor() {
        if (currentLevel == null) return ThemePalette.GOLD;
        return switch (currentLevel.getTheme()) {
            case DUNGEON -> new Color(245, 145, 75);
            case COSMIC -> new Color(165, 130, 255);
            case ASH_THRONE -> new Color(235, 72, 72);
            case TESSERACT -> new Color(130, 200, 255);
        };
    }

    private void attack() {
        if (state != State.RUNNING || !isShowing() || attackCooldown > 0.0) return;
        attackCooldown = 0.3;
        slashFlashTimer = 0.18;

        double reach = 96.0;
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);
            double dx = enemy.x - px;
            double dy = enemy.y - py;
            double dist = Math.hypot(dx, dy);
            if (dist <= reach + enemy.radius) {
                double angleTo = Math.atan2(dy, dx);
                double diff = Math.abs(normalizeAngle(angleTo - aimAngle));
                if (diff <= 1.25) {
                    enemy.hp -= 45;
                    burst(enemy.x, enemy.y, enemy.color, 8);
                    if (enemy.hp <= 0) killEnemy(enemy);
                }
            }
        }
        if (state != State.RUNNING) return;

        double waveSpeed = 620.0;
        double startX = px + Math.cos(aimAngle) * (PLAYER_RADIUS + 8.0);
        double startY = py + Math.sin(aimAngle) * (PLAYER_RADIUS + 8.0);
        waves.add(new Wave(
                startX,
                startY,
                Math.cos(aimAngle) * waveSpeed,
                Math.sin(aimAngle) * waveSpeed,
                30,
                1.1,
                9.0));
        if (audioController != null) audioController.playSfx(AudioController.Sfx.SLASH);
        canvas.repaint();
    }

    private void triggerDash() {
        if (state != State.RUNNING || !isShowing() || dashCooldown > 0.0) return;
        double dx = (keyRight ? 1.0 : 0.0) - (keyLeft ? 1.0 : 0.0);
        double dy = (keyDown ? 1.0 : 0.0) - (keyUp ? 1.0 : 0.0);
        double len = Math.hypot(dx, dy);
        if (len < 0.01) {
            dx = Math.cos(aimAngle);
            dy = Math.sin(aimAngle);
        } else {
            dx /= len;
            dy /= len;
        }
        dashDirX = dx;
        dashDirY = dy;
        dashTimer = 0.15;
        dashCooldown = 0.85;
        invulnTimer = Math.max(invulnTimer, 0.3);
        if (audioController != null) audioController.playSfx(AudioController.Sfx.DASH);
        burst(px, py, ThemePalette.TESSERACT_BLUE, 10);
    }

    private void triggerRelic() {
        if (state != State.RUNNING || !isShowing() || relicCooldown > 0.0) return;
        relicCooldown = 8.0;
        relicFlashTimer = 0.45;
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);
            if (Math.hypot(enemy.x - px, enemy.y - py) <= 200.0) {
                enemy.hp -= 60;
                burst(enemy.x, enemy.y, ThemePalette.GOLD, 10);
                if (enemy.hp <= 0) killEnemy(enemy);
            }
        }
        if (state != State.RUNNING) return;
        if (audioController != null) audioController.playSfx(AudioController.Sfx.RELIC);
        burst(px, py, ThemePalette.GOLD, 22);
        updateHud();
    }

    private void killEnemy(Enemy enemy) {
        if (!enemies.remove(enemy)) return;
        kills++;
        score += 100 + targetKills * 10;
        burst(enemy.x, enemy.y, enemy.color, 16);
        updateHud();
        if (kills >= targetKills) {
            finishVictory();
        }
    }

    private void finishVictory() {
        if (state != State.RUNNING) return;
        state = State.VICTORY;
        gameTimer.stop();
        if (audioController != null) audioController.playSfx(AudioController.Sfx.VICTORY);
        updateHud();
        showResult(true);
        if (listener != null) listener.onLevelVictory(currentLevel, score, elapsed);
    }

    private void finishDefeat() {
        if (state != State.RUNNING) return;
        state = State.DEFEAT;
        gameTimer.stop();
        if (audioController != null) audioController.playSfx(AudioController.Sfx.DEFEAT);
        showResult(false);
        if (listener != null) listener.onPlayerDefeated(currentLevel, elapsed);
    }

    private void showResult(boolean victory) {
        int totalSec = (int) elapsed;
        if (victory) {
            resultTitleLabel.setText("LEVEL CLEARED");
            resultTitleLabel.setForeground(ThemePalette.GOLD);
            resultSubtitleLabel.setText(currentLevel.getTitle() + " is silent.");
            resultStatsLabel.setText(String.format(
                    "SCORE %,d  ·  TIME %02d:%02d  ·  SLAIN %d",
                    score, totalSec / 60, totalSec % 60, kills));
        } else {
            resultTitleLabel.setText("YOU HAVE FALLEN");
            resultTitleLabel.setForeground(ThemePalette.ERROR_RED);
            resultSubtitleLabel.setText(currentLevel.getTitle() + " claims another soul.");
            resultStatsLabel.setText(String.format(
                    "TIME %02d:%02d  ·  SLAIN %d / %d",
                    totalSec / 60, totalSec % 60, kills, targetKills));
        }

        resultActionsPanel.removeAll();
        if (victory) {
            if (!"LEVEL_3".equals(currentLevel.getLevelId())) {
                JButton nextButton = new JButton("PROCEED TO NEXT LEVEL");
                ThemePalette.stylePrimaryButton(nextButton);
                nextButton.addActionListener(e -> {
                    if (listener != null) listener.onProceedNextLevel(currentLevel);
                });
                resultActionsPanel.add(nextButton);
            }
            JButton lobbyButton = new JButton("RETURN TO LOBBY");
            ThemePalette.styleSecondaryButton(lobbyButton);
            lobbyButton.addActionListener(e -> {
                if (listener != null) listener.onExitToLobby();
            });
            resultActionsPanel.add(lobbyButton);
        } else {
            JButton retryButton = new JButton("RETRY LEVEL");
            ThemePalette.stylePrimaryButton(retryButton);
            retryButton.addActionListener(e -> startLevel(currentLevel, currentSettings));
            resultActionsPanel.add(retryButton);
            JButton lobbyButton = new JButton("RETURN TO LOBBY");
            ThemePalette.styleSecondaryButton(lobbyButton);
            lobbyButton.addActionListener(e -> {
                if (listener != null) listener.onExitToLobby();
            });
            resultActionsPanel.add(lobbyButton);
        }
        resultActionsPanel.revalidate();
        resultActionsPanel.repaint();
        showCard(CARD_RESULT);
    }

    private void burst(double x, double y, Color color, int count) {
        for (int i = 0; i < count; i++) {
            Spark spark = new Spark();
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double speed = 40.0 + rng.nextDouble() * 190.0;
            spark.x = x;
            spark.y = y;
            spark.vx = Math.cos(angle) * speed;
            spark.vy = Math.sin(angle) * speed;
            spark.maxLife = 0.35 + rng.nextDouble() * 0.35;
            spark.life = spark.maxLife;
            spark.size = 2.0 + rng.nextDouble() * 3.5;
            spark.color = color;
            sparks.add(spark);
        }
    }

    private void addSpark(double x, double y, Color color) {
        Spark spark = new Spark();
        spark.x = x + (rng.nextDouble() - 0.5) * 14.0;
        spark.y = y + (rng.nextDouble() - 0.5) * 14.0;
        spark.vx = (rng.nextDouble() - 0.5) * 40.0;
        spark.vy = (rng.nextDouble() - 0.5) * 40.0;
        spark.maxLife = 0.28;
        spark.life = spark.maxLife;
        spark.size = 4.0 + rng.nextDouble() * 4.0;
        spark.color = color;
        sparks.add(spark);
    }

    private void bindKey(JComponent component, String keyStrokeText, String actionName, Runnable action) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyStrokeText), actionName);
        component.getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double normalizeAngle(double angle) {
        while (angle > Math.PI) angle -= Math.PI * 2.0;
        while (angle < -Math.PI) angle += Math.PI * 2.0;
        return angle;
    }

    private static final class Enemy {
        double x;
        double y;
        double radius;
        double speed;
        int hp;
        int maxHp;
        int damage;
        Color color;
    }

    private static final class Wave {
        double x;
        double y;
        double vx;
        double vy;
        double life;
        double radius;
        int damage;

        Wave(double x, double y, double vx, double vy, int damage, double life, double radius) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.damage = damage;
            this.life = life;
            this.radius = radius;
        }
    }

    private static final class Spark {
        double x;
        double y;
        double vx;
        double vy;
        double life;
        double maxLife;
        double size;
        Color color;
    }

    private final class ArenaCanvas extends JPanel {
        ArenaCanvas() {
            setBackground(ThemePalette.BG_OBSIDIAN);
            setFocusable(true);

            bindKey(this, "pressed A", "press-a", () -> { if (state == State.RUNNING) keyLeft = true; });
            bindKey(this, "released A", "release-a", () -> keyLeft = false);
            bindKey(this, "pressed D", "press-d", () -> { if (state == State.RUNNING) keyRight = true; });
            bindKey(this, "released D", "release-d", () -> keyRight = false);
            bindKey(this, "pressed W", "press-w", () -> { if (state == State.RUNNING) keyUp = true; });
            bindKey(this, "released W", "release-w", () -> keyUp = false);
            bindKey(this, "pressed S", "press-s", () -> { if (state == State.RUNNING) keyDown = true; });
            bindKey(this, "released S", "release-s", () -> keyDown = false);
            bindKey(this, "pressed SPACE", "press-space", GameArenaPanel.this::triggerDash);
            bindKey(this, "pressed Q", "press-q", GameArenaPanel.this::triggerRelic);

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    mouseX = e.getX();
                    mouseY = e.getY();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    mouseX = e.getX();
                    mouseY = e.getY();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    mouseX = e.getX();
                    mouseY = e.getY();
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        attack();
                    }
                    requestFocusInWindow();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                g2.dispose();
                return;
            }

            paintBackground(g2, w, h);

            if (currentLevel == null) {
                g2.setColor(ThemePalette.TEXT_MUTED);
                g2.setFont(ThemePalette.displayFont(Font.BOLD, 24));
                String message = "CHOOSE YOUR DESCENT";
                var fm = g2.getFontMetrics();
                g2.drawString(message, (w - fm.stringWidth(message)) / 2, h / 2);
                g2.dispose();
                return;
            }

            g2.setColor(new Color(241, 234, 224, 80));
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new RoundRectangle2D.Double(14, 14, w - 28, h - 28, 22, 22));

            for (Wave wave : waves) {
                int alpha = (int) (180 * clamp(wave.life / 1.1, 0.0, 1.0));
                g2.setColor(new Color(200, 228, 255, Math.min(90, alpha / 2)));
                g2.fill(new Ellipse2D.Double(wave.x - wave.radius * 2.0, wave.y - wave.radius * 2.0,
                        wave.radius * 4.0, wave.radius * 4.0));
                g2.setColor(new Color(238, 244, 255, alpha));
                g2.fill(new Ellipse2D.Double(wave.x - wave.radius, wave.y - wave.radius,
                        wave.radius * 2.0, wave.radius * 2.0));
            }

            for (Spark spark : sparks) {
                int alpha = (int) (255 * clamp(spark.life / spark.maxLife, 0.0, 1.0));
                Color c = spark.color;
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
                g2.fill(new Ellipse2D.Double(spark.x - spark.size / 2.0, spark.y - spark.size / 2.0,
                        spark.size, spark.size));
            }

            for (Enemy enemy : enemies) {
                drawEnemy(g2, enemy);
            }

            drawPlayer(g2);
            g2.dispose();
        }

        private void paintBackground(Graphics2D g2, int w, int h) {
            String levelId = currentLevel == null ? "LEVEL_1" : currentLevel.getLevelId();
            BufferedImage bg = AssetLoader.get("bg_" + AssetLoader.levelKey(levelId) + ".png");
            if (bg != null) {
                g2.drawImage(bg, 0, 0, w, h, null);
            } else {
                Color top = switch (currentLevel == null ? LevelDefinition.DimensionTheme.DUNGEON : currentLevel.getTheme()) {
                    case DUNGEON -> new Color(26, 18, 22);
                    case COSMIC -> new Color(20, 16, 34);
                    case ASH_THRONE -> new Color(34, 14, 16);
                    case TESSERACT -> new Color(14, 20, 34);
                };
                g2.setPaint(new GradientPaint(0, 0, top, 0, h, ThemePalette.BG_OBSIDIAN));
                g2.fillRect(0, 0, w, h);
            }
            g2.setColor(new Color(8, 7, 11, 110));
            g2.fillRect(0, 0, w, h);
        }

        private void drawEnemy(Graphics2D g2, Enemy enemy) {
            Color c = enemy.color;
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 50));
            g2.fill(new Ellipse2D.Double(enemy.x - enemy.radius * 1.7, enemy.y - enemy.radius * 1.7,
                    enemy.radius * 3.4, enemy.radius * 3.4));
            g2.setColor(c);
            g2.fill(new Ellipse2D.Double(enemy.x - enemy.radius, enemy.y - enemy.radius,
                    enemy.radius * 2.0, enemy.radius * 2.0));
            g2.setColor(new Color(18, 12, 18));
            g2.fill(new Ellipse2D.Double(enemy.x - enemy.radius * 0.55, enemy.y - enemy.radius * 0.45,
                    enemy.radius * 1.1, enemy.radius * 0.9));

            double angleToPlayer = Math.atan2(py - enemy.y, px - enemy.x);
            double eyeOffsetX = Math.cos(angleToPlayer) * enemy.radius * 0.25;
            double eyeOffsetY = Math.sin(angleToPlayer) * enemy.radius * 0.25;
            g2.setColor(new Color(255, 236, 210));
            double eyeSize = 4.0;
            g2.fill(new Ellipse2D.Double(enemy.x - enemy.radius * 0.28 + eyeOffsetX - eyeSize / 2,
                    enemy.y - enemy.radius * 0.08 + eyeOffsetY - eyeSize / 2, eyeSize, eyeSize));
            g2.fill(new Ellipse2D.Double(enemy.x + enemy.radius * 0.28 + eyeOffsetX - eyeSize / 2,
                    enemy.y - enemy.radius * 0.08 + eyeOffsetY - eyeSize / 2, eyeSize, eyeSize));

            double hpRatio = clamp(enemy.hp / (double) enemy.maxHp, 0.0, 1.0);
            double barWidth = 36.0;
            double barX = enemy.x - barWidth / 2.0;
            double barY = enemy.y - enemy.radius - 12.0;
            g2.setColor(new Color(44, 32, 38, 220));
            g2.fillRect((int) barX, (int) barY, (int) barWidth, 4);
            g2.setColor(hpRatio > 0.4 ? ThemePalette.SUCCESS_GREEN : ThemePalette.ERROR_RED);
            g2.fillRect((int) barX, (int) barY, (int) (barWidth * hpRatio), 4);
        }

        private void drawPlayer(Graphics2D g2) {
            Color accent = accentColor();
            boolean blink = invulnTimer > 0.0 && ((int) (invulnTimer * 18.0) % 2 == 0);
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 55));
            g2.fill(new Ellipse2D.Double(px - PLAYER_RADIUS * 1.9, py - PLAYER_RADIUS * 1.9,
                    PLAYER_RADIUS * 3.8, PLAYER_RADIUS * 3.8));

            g2.setColor(blink ? new Color(242, 234, 224, 140) : ThemePalette.TEXT_PRIMARY);
            g2.fill(new Ellipse2D.Double(px - PLAYER_RADIUS, py - PLAYER_RADIUS,
                    PLAYER_RADIUS * 2.0, PLAYER_RADIUS * 2.0));
            g2.setColor(ThemePalette.CRIMSON_BRIGHT);
            g2.setStroke(new BasicStroke(2.4f));
            g2.draw(new Ellipse2D.Double(px - PLAYER_RADIUS, py - PLAYER_RADIUS,
                    PLAYER_RADIUS * 2.0, PLAYER_RADIUS * 2.0));

            double bladeX = px + Math.cos(aimAngle) * (PLAYER_RADIUS + 22.0);
            double bladeY = py + Math.sin(aimAngle) * (PLAYER_RADIUS + 22.0);
            g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(ThemePalette.GOLD);
            g2.drawLine((int) (px + Math.cos(aimAngle) * (PLAYER_RADIUS + 2.0)),
                    (int) (py + Math.sin(aimAngle) * (PLAYER_RADIUS + 2.0)),
                    (int) bladeX, (int) bladeY);

            if (slashFlashTimer > 0.0) {
                double ratio = clamp(slashFlashTimer / 0.18, 0.0, 1.0);
                int alpha = (int) (200 * ratio);
                double extent = Math.toDegrees(1.25) * 2.0;
                double start = -Math.toDegrees(aimAngle) - extent / 2.0;
                g2.setColor(new Color(242, 234, 224, alpha));
                g2.setStroke(new BasicStroke(5.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Double(px - 96.0, py - 96.0, 192.0, 192.0, start, extent, Arc2D.OPEN));
            }

            if (relicFlashTimer > 0.0) {
                double ratio = clamp(relicFlashTimer / 0.45, 0.0, 1.0);
                int alpha = (int) (170 * ratio);
                g2.setColor(new Color(218, 182, 118, alpha));
                g2.setStroke(new BasicStroke(4.0f));
                double radius = 200.0 * (1.0 - ratio * 0.35);
                g2.draw(new Ellipse2D.Double(px - radius, py - radius, radius * 2.0, radius * 2.0));
            }
        }
    }
}
