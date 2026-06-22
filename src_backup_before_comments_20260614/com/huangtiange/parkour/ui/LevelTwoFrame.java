package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.huangtiange.parkour.dao.ProgressDao;
import com.huangtiange.parkour.model.User;

public class LevelTwoFrame extends JFrame {
    private static final int LEVEL = 2;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelTwoGamePanel gamePanel = new LevelTwoGamePanel();
    private boolean returned;

    public LevelTwoFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第2关");
        setSize(new Dimension(1240, 780));
        setMinimumSize(new Dimension(1050, 680));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                gamePanel.startGame();
            }

            @Override
            public void windowClosing(WindowEvent event) {
                returnToLevelSelection();
            }
        });

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(AppTheme.PAPER);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.INK));

        JPanel leftTools = new JPanel();
        leftTools.setBackground(AppTheme.PAPER);
        JButton pauseButton = AppTheme.createButton("暂停");
        pauseButton.addActionListener(event -> pauseGame());
        JButton muteButton = AppTheme.createButton("静音");
        muteButton.setText(gamePanel.isMuted() ? "取消静音" : "静音");
        muteButton.addActionListener(event -> {
            gamePanel.toggleMuted();
            muteButton.setText(gamePanel.isMuted() ? "取消静音" : "静音");
        });
        leftTools.add(pauseButton);
        leftTools.add(muteButton);
        toolbar.add(leftTools, BorderLayout.WEST);

        JLabel levelLabel = new JLabel("第 2 关", SwingConstants.RIGHT);
        levelLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        levelLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 20));
        toolbar.add(levelLabel, BorderLayout.EAST);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(toolbar, BorderLayout.NORTH);
        getContentPane().add(gamePanel, BorderLayout.CENTER);
    }

    private void pauseGame() {
        if (gamePanel.isFinished()) {
            return;
        }
        gamePanel.setPaused(true);
        Object[] options = {"继续游戏", "退出关卡"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "游戏已暂停",
                "暂停",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[0]
        );
        if (choice == 1) {
            returnToLevelSelection();
        } else {
            gamePanel.setPaused(false);
            gamePanel.focusGame();
        }
    }

    private void completeLevel() {
        if (returned) {
            return;
        }
        try {
            progressDao.completeLevel(user.getId(), LEVEL);
            JOptionPane.showMessageDialog(
                    this,
                    "恭喜通关！\n第 3 关已经解锁。",
                    "通关",
                    JOptionPane.INFORMATION_MESSAGE
            );
            returnToLevelSelection();
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "保存进度失败：" + exception.getMessage(),
                    "数据库错误",
                    JOptionPane.ERROR_MESSAGE
            );
            gamePanel.setFinished(false);
            gamePanel.setPaused(false);
        }
    }

    private void failLevel() {
        if (returned) {
            return;
        }
        Object[] options = {"重新开始", "退出关卡"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "时间截止",
                "挑战失败",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[0]
        );
        if (choice == 0) {
            gamePanel.resetGame();
        } else {
            returnToLevelSelection();
        }
    }

    private void returnToLevelSelection() {
        if (returned) {
            return;
        }
        returned = true;
        gamePanel.stopGame();
        dispose();
        returnCallback.run();
    }

    private final class LevelTwoGamePanel extends JPanel {
        private static final int START_SECONDS = 8;
        private static final int CLOCK_MAX_HEALTH = 3;
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final double WEAPON_SPEED = 7.0;
        private static final double BULLET_SPEED = 13.0;
        private static final int[] ENEMY_COUNTS_FROM_TOP = {9, 7, 5, 3, 1};
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final BasicStroke DESTROYED_CLOCK_STROKE = new BasicStroke(4f);
        private static final Font RULE_FONT = new Font("SansSerif", Font.BOLD, 22);
        private static final Font VALUE_FONT = new Font("SansSerif", Font.BOLD, 58);
        private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 20);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 13);
        private static final Font CLOCK_HEALTH_FONT = new Font("SansSerif", Font.PLAIN, 14);

        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Bullet> bullets = new ArrayList<>();
        private final Timer animationTimer;
        private final Timer countdownTimer;
        private final BufferedImage enemySprite = createEnemySprite();

        private double weaponX = 620;
        private int secondsLeft = START_SECONDS;
        private int clockHealth = CLOCK_MAX_HEALTH;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean clockDestroyed;
        private boolean paused;
        private boolean finished;
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;

        LevelTwoGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            initializeEnemies();
            installKeyboardControls();
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent event) {
                    clearMovementState();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    if (SwingUtilities.isLeftMouseButton(event)) {
                        fireSingleBullet();
                    }
                }
            });

            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
            countdownTimer = new Timer(1000, event -> updateCountdown());
        }

        void startGame() {
            clearMovementState();
            animationTimer.start();
            countdownTimer.start();
            focusGame();
        }

        void stopGame() {
            clearMovementState();
            animationTimer.stop();
            countdownTimer.stop();
        }

        void resetGame() {
            enemies.clear();
            bullets.clear();
            secondsLeft = START_SECONDS;
            clockHealth = CLOCK_MAX_HEALTH;
            clockDestroyed = false;
            paused = false;
            finished = false;
            clearMovementState();
            initializeEnemies();
            animationTimer.start();
            countdownTimer.start();
            focusGame();
        }

        void focusGame() {
            SwingUtilities.invokeLater(this::requestFocusInWindow);
        }

        void toggleMuted() {
            AppSoundSettings.toggleMuted();
        }

        boolean isMuted() {
            return AppSoundSettings.isMuted();
        }

        boolean isFinished() {
            return finished;
        }

        void setFinished(boolean finished) {
            this.finished = finished;
        }

        void setPaused(boolean paused) {
            this.paused = paused;
            if (paused) {
                clearMovementState();
            }
        }

        private void initializeEnemies() {
            for (int row = 0; row < ENEMY_COUNTS_FROM_TOP.length; row++) {
                int count = ENEMY_COUNTS_FROM_TOP[row];
                for (int column = 0; column < count; column++) {
                    enemies.add(new Enemy(column, count, row));
                }
            }
        }

        private void clearMovementState() {
            moveLeft = false;
            moveRight = false;
        }

        private void installKeyboardControls() {
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed A"), "moveLeft");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released A"), "stopLeft");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed D"), "moveRight");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released D"), "stopRight");

            getActionMap().put("moveLeft", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!paused && !finished) {
                        moveLeft = true;
                    }
                }
            });
            getActionMap().put("stopLeft", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    moveLeft = false;
                }
            });
            getActionMap().put("moveRight", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!paused && !finished) {
                        moveRight = true;
                    }
                }
            });
            getActionMap().put("stopRight", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    moveRight = false;
                }
            });
        }

        private void fireSingleBullet() {
            if (paused || finished) {
                return;
            }
            bullets.add(new Bullet((int) Math.round(weaponX), getHeight() - 62));
            AppAudio.playEffect(AppAudio.Effect.SHOT);
        }

        private void updateGame() {
            if (paused || finished) {
                return;
            }
            if (moveLeft) {
                weaponX -= WEAPON_SPEED * FRAME_SCALE;
            }
            if (moveRight) {
                weaponX += WEAPON_SPEED * FRAME_SCALE;
            }
            weaponX = Math.max(24.0, Math.min(getWidth() - 24.0, weaponX));

            updateBullets();
            repaint();
        }

        private void updateCountdown() {
            if (paused || finished || clockDestroyed) {
                return;
            }
            secondsLeft--;
            if (secondsLeft <= 0 && !enemies.isEmpty()) {
                finished = true;
                stopGame();
                SwingUtilities.invokeLater(LevelTwoFrame.this::failLevel);
            }
        }

        private void updateBullets() {
            Iterator<Bullet> bulletIterator = bullets.iterator();
            while (bulletIterator.hasNext()) {
                Bullet bullet = bulletIterator.next();
                bullet.y -= BULLET_SPEED * FRAME_SCALE;
                boolean consumed = hitEnemy(bullet);
                if (!consumed) {
                    consumed = hitClock(bullet);
                }
                if (consumed || bullet.y < -12) {
                    bulletIterator.remove();
                }
            }
            if (enemies.isEmpty() && !finished) {
                finished = true;
                stopGame();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(LevelTwoFrame.this::completeLevel);
            }
        }

        private boolean hitEnemy(Bullet bullet) {
            Iterator<Enemy> enemyIterator = enemies.iterator();
            while (enemyIterator.hasNext()) {
                Enemy enemy = enemyIterator.next();
                if (enemy.bounds(this).intersects(bullet.bounds())) {
                    enemyIterator.remove();
                    AppAudio.playEffect(AppAudio.Effect.HIT);
                    return true;
                }
            }
            return false;
        }

        private boolean hitClock(Bullet bullet) {
            if (clockDestroyed || !clockBounds().intersects(bullet.bounds())) {
                return false;
            }
            clockHealth--;
            AppAudio.playEffect(AppAudio.Effect.HIT);
            if (clockHealth <= 0) {
                clockDestroyed = true;
            }
            return true;
        }

        private Rectangle2D clockBounds() {
            int areaWidth = getWidth() / 5;
            double centerX = getWidth() - areaWidth / 2.0;
            return new Rectangle2D.Double(centerX - 52, 160, 104, 118);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            ensureStaticLayer();
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);
            g.drawImage(staticLayer, 0, 0, null);

            int areaWidth = getWidth() / 5;
            int leftDivider = areaWidth;
            int rightDivider = areaWidth * 4;
            paintRuleValues(g, leftDivider);
            paintEnemies(g);
            paintClockValues(g, rightDivider, getWidth());
            paintWeapon(g);
            paintBullets(g);
            g.dispose();
        }

        private void ensureStaticLayer() {
            if (staticLayer != null && staticLayerWidth == getWidth() && staticLayerHeight == getHeight()) {
                return;
            }
            staticLayerWidth = getWidth();
            staticLayerHeight = getHeight();
            staticLayer = new BufferedImage(staticLayerWidth, staticLayerHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = staticLayer.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);
            int areaWidth = getWidth() / 5;
            int leftDivider = areaWidth;
            int rightDivider = areaWidth * 4;
            g.drawLine(leftDivider, 0, leftDivider, getHeight());
            g.drawLine(rightDivider, 0, rightDivider, getHeight());
            int rulesCenterX = leftDivider / 2;
            g.setFont(RULE_FONT);
            drawCentered(g, "在 8 秒内", rulesCenterX, 170);
            drawCentered(g, "干掉所有敌人", rulesCenterX, 207);
            g.setFont(LABEL_FONT);
            drawCentered(g, "剩余敌人数", rulesCenterX, 430);
            int clockCenterX = (rightDivider + getWidth()) / 2;
            paintAlarmClockBase(g, clockCenterX, 215);
            g.setFont(HINT_FONT);
            g.setColor(AppTheme.MUTED);
            drawCentered(g, "A / D 左右移动    鼠标左键单发射击", (leftDivider + rightDivider) / 2, getHeight() - 18);
            g.dispose();
        }

        private void paintRuleValues(Graphics2D g, int rightBoundary) {
            int centerX = rightBoundary / 2;
            g.setFont(VALUE_FONT);
            drawCentered(g, String.valueOf(enemies.size()), centerX, 380);
        }

        private void paintEnemies(Graphics2D g) {
            for (Enemy enemy : enemies) {
                enemy.paint(g, this);
            }
        }

        private void paintClockValues(Graphics2D g, int leftBoundary, int rightBoundary) {
            int centerX = (leftBoundary + rightBoundary) / 2;
            if (clockDestroyed) {
                paintDestroyedClockMark(g, centerX, 215);
            }
            g.setFont(VALUE_FONT);
            drawCentered(g, String.valueOf(secondsLeft), centerX, 395);
            g.setFont(LABEL_FONT);
            drawCentered(g, clockDestroyed ? "时间已冻结" : "剩余时间", centerX, 440);

            g.setFont(CLOCK_HEALTH_FONT);
           
        }

        private void paintAlarmClockBase(Graphics2D g, int centerX, int centerY) {
            int radius = 50;
            g.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            g.drawLine(centerX, centerY, centerX, centerY - 30);
            g.drawLine(centerX, centerY, centerX - 25, centerY + 22);
            g.drawLine(centerX - 34, centerY - 43, centerX - 61, centerY - 67);
            g.drawLine(centerX + 34, centerY - 43, centerX + 61, centerY - 67);
            g.drawArc(centerX - 75, centerY - 81, 38, 30, 15, 165);
            g.drawArc(centerX + 37, centerY - 81, 38, 30, 0, 165);
            g.drawLine(centerX - 31, centerY + 42, centerX - 48, centerY + 67);
            g.drawLine(centerX + 31, centerY + 42, centerX + 48, centerY + 67);
        }

        private void paintDestroyedClockMark(Graphics2D g, int centerX, int centerY) {
            g.setStroke(DESTROYED_CLOCK_STROKE);
            g.drawLine(centerX - 62, centerY - 62, centerX + 62, centerY + 62);
            g.drawLine(centerX + 62, centerY - 62, centerX - 62, centerY + 62);
            g.setStroke(NORMAL_STROKE);
        }

        private void paintWeapon(Graphics2D g) {
            int baseline = getHeight() - 34;
            int centerX = (int) Math.round(weaponX);
            g.drawRect(centerX - 22, baseline - 18, 44, 18);
            g.drawLine(centerX, baseline - 18, centerX, baseline - 42);
            g.drawLine(centerX - 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX + 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX - 22, baseline, centerX - 30, baseline + 8);
            g.drawLine(centerX + 22, baseline, centerX + 30, baseline + 8);
        }

        private void paintBullets(Graphics2D g) {
            for (Bullet bullet : bullets) {
                g.fillOval(bullet.x - 4, (int) Math.round(bullet.y) - 9, 8, 16);
            }
        }

        private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, centerX - textWidth / 2, baselineY);
        }

        private BufferedImage createEnemySprite() {
            BufferedImage sprite = new BufferedImage(Enemy.SIZE, Enemy.SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sprite.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);
            g.drawOval(0, 0, Enemy.SIZE - 1, Enemy.SIZE - 1);
            g.drawLine(8, 11, 13, 16);
            g.drawLine(13, 11, 8, 16);
            g.drawLine(21, 11, 26, 16);
            g.drawLine(26, 11, 21, 16);
            g.drawLine(8, 25, 12, 21);
            g.drawLine(12, 21, 16, 25);
            g.drawLine(16, 25, 20, 21);
            g.drawLine(20, 21, 24, 25);
            g.dispose();
            return sprite;
        }
    }

    private static final class Enemy {
        private static final int SIZE = 34;
        private static final int MAX_ROW_COUNT = 9;
        private final int column;
        private final int rowCount;
        private final int row;

        Enemy(int column, int rowCount, int row) {
            this.column = column;
            this.rowCount = rowCount;
            this.row = row;
        }

        Rectangle2D bounds(LevelTwoGamePanel panel) {
            int areaWidth = panel.getWidth() / 5;
            double center = areaWidth + areaWidth * 3 / 2.0;
            double spacing = Math.min(74, (areaWidth * 3 - SIZE * 2.0) / (MAX_ROW_COUNT - 1));
            double centerX = center + (column - (rowCount - 1) / 2.0) * spacing;
            double centerY = 68 + row * 57;
            return new Rectangle2D.Double(centerX - SIZE / 2.0, centerY - SIZE / 2.0, SIZE, SIZE);
        }

        void paint(Graphics2D g, LevelTwoGamePanel panel) {
            Rectangle2D bounds = bounds(panel);
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            g.drawImage(panel.enemySprite, x, y, null);
        }
    }

    private static final class Bullet {
        private final int x;
        private double y;

        Bullet(int x, int y) {
            this.x = x;
            this.y = y;
        }

        Rectangle2D bounds() {
            return new Rectangle2D.Double(x - 4, y - 9, 8, 16);
        }
    }
}
