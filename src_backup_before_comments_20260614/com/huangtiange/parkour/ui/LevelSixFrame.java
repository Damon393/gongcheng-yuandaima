package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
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
import java.awt.geom.Path2D;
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

public class LevelSixFrame extends JFrame {
    private static final int LEVEL = 6;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelSixGamePanel gamePanel = new LevelSixGamePanel();
    private boolean returned;

    public LevelSixFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第6关");
        setSize(new Dimension(1180, 760));
        setMinimumSize(new Dimension(1000, 680));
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

        JLabel levelLabel = new JLabel("第 6 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n后续关卡敬请期待。",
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
            gamePanel.resumeAfterDatabaseError();
        }
    }

    private void failLevel() {
        if (returned) {
            return;
        }
        Object[] options = {"重新开始", "退出关卡"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "你被 Boss 淘汰了！",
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

    private final class LevelSixGamePanel extends JPanel {
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final double WEAPON_SPEED = 7.0;
        private static final double PLAYER_BULLET_SPEED = 13.0;
        private static final int HEALTH_SEGMENTS = 16;
        private static final int MAX_DIFFICULTY = 6;
        private static final double BOSS_HORIZONTAL_SPEED = 1.8;
        private static final double BOSS_FLOAT_SPEED = 0.045;
        private static final int INITIAL_FIRE_COOLDOWN_MILLISECONDS = 450;
        private static final int BOSS_HEIGHT = 240;
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final BasicStroke BOSS_STROKE =
                new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final BasicStroke HEALTH_HANDLE_STROKE = new BasicStroke(3f);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 14);

        private final List<PlayerBullet> playerBullets = new ArrayList<>();
        private final List<BossBullet> bossBullets = new ArrayList<>();
        private final Timer animationTimer;

        private double weaponX = 590;
        private int elapsedMilliseconds;
        private int fireCooldownMilliseconds = INITIAL_FIRE_COOLDOWN_MILLISECONDS;
        private double bossCenterX = Double.NaN;
        private double bossDirection = 1;
        private double bossFloatPhase;
        private double healthRatio = 1.0;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean draggingHealth;
        private boolean paused;
        private boolean finished;
        private boolean successScheduled;
        private boolean failureScheduled;
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;
        private BufferedImage bossSprite;
        private int bossSpriteWidth = -1;

        LevelSixGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            installKeyboardControls();
            installMouseControls();
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent event) {
                    clearMovementState();
                }
            });
            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
        }

        void startGame() {
            clearMovementState();
            animationTimer.start();
            focusGame();
        }

        void stopGame() {
            clearMovementState();
            animationTimer.stop();
        }

        void resetGame() {
            playerBullets.clear();
            bossBullets.clear();
            weaponX = Math.max(80, getWidth() / 2);
            elapsedMilliseconds = 0;
            fireCooldownMilliseconds = INITIAL_FIRE_COOLDOWN_MILLISECONDS;
            bossCenterX = Double.NaN;
            bossDirection = 1;
            bossFloatPhase = 0;
            healthRatio = 1.0;
            draggingHealth = false;
            paused = false;
            finished = false;
            successScheduled = false;
            failureScheduled = false;
            clearMovementState();
            animationTimer.start();
            focusGame();
            repaint();
        }

        void resumeAfterDatabaseError() {
            successScheduled = false;
            finished = false;
            paused = false;
            animationTimer.start();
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

        void setPaused(boolean paused) {
            this.paused = paused;
            if (paused) {
                draggingHealth = false;
                clearMovementState();
            }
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

        private void installMouseControls() {
            MouseAdapter adapter = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    focusGame();
                    if (paused || finished || !SwingUtilities.isLeftMouseButton(event)) {
                        return;
                    }
                    if (expandedHealthBarBounds().contains(event.getPoint())) {
                        draggingHealth = true;
                        updateDraggedHealth(event.getY());
                    } else {
                        firePlayerBullet();
                    }
                }

                @Override
                public void mouseDragged(MouseEvent event) {
                    if (draggingHealth && !paused && !finished) {
                        updateDraggedHealth(event.getY());
                    }
                }

                @Override
                public void mouseReleased(MouseEvent event) {
                    draggingHealth = false;
                }
            };
            addMouseListener(adapter);
            addMouseMotionListener(adapter);
        }

        private void firePlayerBullet() {
            playerBullets.add(new PlayerBullet((int) Math.round(weaponX), weaponBaseline() - 48));
            AppAudio.playEffect(AppAudio.Effect.SHOT);
        }

        private void updateDraggedHealth(int mouseY) {
            Rectangle2D bar = healthBarBounds();
            double relativePosition = (mouseY - bar.getMinY()) / bar.getHeight();
            healthRatio = Math.max(0, Math.min(1, 1 - relativePosition));
            if (healthRatio <= 0.01) {
                healthRatio = 0;
                scheduleSuccess();
            }
        }

        private void clearMovementState() {
            moveLeft = false;
            moveRight = false;
        }

        private void updateGame() {
            if (paused || finished) {
                return;
            }
            elapsedMilliseconds += ANIMATION_DELAY_MILLISECONDS;
            updateBossMovement();
            updateWeapon();
            updatePlayerBullets();
            updateBossFire();
            updateBossBullets();
            repaint();
        }

        private void updateWeapon() {
            if (moveLeft) {
                weaponX -= WEAPON_SPEED * FRAME_SCALE;
            }
            if (moveRight) {
                weaponX += WEAPON_SPEED * FRAME_SCALE;
            }
            weaponX = Math.max(34, Math.min(getWidth() - 34, weaponX));
        }

        private void updatePlayerBullets() {
            Iterator<PlayerBullet> iterator = playerBullets.iterator();
            Rectangle2D boss = bossBounds();
            while (iterator.hasNext()) {
                PlayerBullet bullet = iterator.next();
                bullet.y -= PLAYER_BULLET_SPEED * FRAME_SCALE;
                if (bullet.bounds().intersects(boss) || bullet.y < -14) {
                    iterator.remove();
                }
            }
        }

        private void updateBossFire() {
            fireCooldownMilliseconds -= ANIMATION_DELAY_MILLISECONDS;
            if (fireCooldownMilliseconds > 0) {
                return;
            }
            int difficulty = difficulty();
            fireBossVolley(difficulty);
            fireCooldownMilliseconds = Math.max(220, 620 - difficulty * 65);
        }

        private void fireBossVolley(int difficulty) {
            int bulletCount = 1 + difficulty;
            double originX = bossBounds().getCenterX();
            double originY = bossBounds().getMaxY() - 10;
            double spread = 68 + difficulty * 18;
            for (int index = 0; index < bulletCount; index++) {
                double centeredIndex = index - (bulletCount - 1) / 2.0;
                double targetX = weaponX + centeredIndex * spread;
                double targetY = weaponBaseline() - 10;
                double distanceX = targetX - originX;
                double distanceY = targetY - originY;
                double length = Math.sqrt(distanceX * distanceX + distanceY * distanceY);
                double speed = 3.4 + difficulty * 0.36;
                bossBullets.add(new BossBullet(
                        originX,
                        originY,
                        distanceX / length * speed,
                        distanceY / length * speed
                ));
            }
        }

        private void updateBossBullets() {
            Iterator<BossBullet> iterator = bossBullets.iterator();
            Rectangle2D weapon = weaponBounds();
            while (iterator.hasNext()) {
                BossBullet bullet = iterator.next();
                bullet.x += bullet.velocityX * FRAME_SCALE;
                bullet.y += bullet.velocityY * FRAME_SCALE;
                if (bullet.bounds().intersects(weapon)) {
                    iterator.remove();
                    scheduleFailure();
                    return;
                }
                if (bullet.x < -20 || bullet.x > getWidth() + 20 || bullet.y > getHeight() + 20) {
                    iterator.remove();
                }
            }
        }

        private int difficulty() {
            return Math.min(MAX_DIFFICULTY, elapsedMilliseconds / 8_000);
        }

        private void updateBossMovement() {
            ensureBossPosition();
            bossCenterX += BOSS_HORIZONTAL_SPEED * FRAME_SCALE * bossDirection;
            bossFloatPhase += BOSS_FLOAT_SPEED * FRAME_SCALE;

            double minimumCenterX = bossWidth() / 2.0 + 54;
            double maximumCenterX = getWidth() - bossWidth() / 2.0 - 154;
            if (bossCenterX <= minimumCenterX) {
                bossCenterX = minimumCenterX;
                bossDirection = 1;
            } else if (bossCenterX >= maximumCenterX) {
                bossCenterX = maximumCenterX;
                bossDirection = -1;
            }
        }

        private void scheduleSuccess() {
            if (successScheduled || finished) {
                return;
            }
            successScheduled = true;
            finished = true;
            draggingHealth = false;
            stopGame();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.SUCCESS);
            LevelCompletionDelay.run(LevelSixFrame.this::completeLevel);
        }

        private void scheduleFailure() {
            if (failureScheduled || finished) {
                return;
            }
            failureScheduled = true;
            finished = true;
            stopGame();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.DEATH);
            SwingUtilities.invokeLater(LevelSixFrame.this::failLevel);
        }

        private int weaponBaseline() {
            return getHeight() - 38;
        }

        private Rectangle2D weaponBounds() {
            return new Rectangle2D.Double(weaponX - 30, weaponBaseline() - 48, 60, 56);
        }

        private Rectangle2D bossBounds() {
            ensureBossPosition();
            int width = bossWidth();
            int height = BOSS_HEIGHT;
            double y = 88 + Math.sin(bossFloatPhase) * 14;
            return new Rectangle2D.Double(bossCenterX - width / 2.0, y, width, height);
        }

        private int bossWidth() {
            return Math.min(300, getWidth() / 3);
        }

        private void ensureBossPosition() {
            if (Double.isNaN(bossCenterX) && getWidth() > 0) {
                bossCenterX = getWidth() / 2.0;
            }
        }

        private Rectangle2D healthBarBounds() {
            return new Rectangle2D.Double(getWidth() - 92, 104, 42, 410);
        }

        private Rectangle2D expandedHealthBarBounds() {
            Rectangle2D bar = healthBarBounds();
            return new Rectangle2D.Double(
                    bar.getX() - 22,
                    bar.getY() - 20,
                    bar.getWidth() + 44,
                    bar.getHeight() + 40
            );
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
            paintBoss(g);
            paintHealthBar(g);
            paintWeapon(g);
            paintPlayerBullets(g);
            paintBossBullets(g);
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
            paintStaticHealthBar(g);
            paintHint(g);
            g.dispose();
        }

        private void paintBoss(Graphics2D g) {
            Rectangle2D bounds = bossBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            g.drawImage(bossSprite(width), x, y, null);
        }

        private BufferedImage bossSprite(int width) {
            if (bossSprite != null && bossSpriteWidth == width) {
                return bossSprite;
            }
            bossSpriteWidth = width;
            bossSprite = new BufferedImage(width + 1, BOSS_HEIGHT + 1, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = bossSprite.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AppTheme.INK);
            g.setStroke(BOSS_STROKE);
            int x = 0;
            int y = 0;
            int height = BOSS_HEIGHT;
            int centerX = width / 2;
            g.drawOval(x, y + 88, width, height - 88);
            int leftTipX = x + 24;
            int middleTipX = centerX;
            int rightTipX = x + width - 24;
            int outerTipY = y + 42;
            int middleTipY = y + 26;
            int crownBottomY = y + 124;
            Path2D crown = new Path2D.Double();
            crown.moveTo(x + 44, crownBottomY);
            crown.lineTo(leftTipX, outerTipY);
            crown.lineTo(x + 82, y + 91);
            crown.lineTo(middleTipX, middleTipY);
            crown.lineTo(x + width - 82, y + 91);
            crown.lineTo(rightTipX, outerTipY);
            crown.lineTo(x + width - 44, crownBottomY);
            crown.closePath();
            g.setColor(AppTheme.PAPER);
            g.fill(crown);
            g.fillOval(leftTipX - 18, outerTipY - 18, 36, 36);
            g.fillOval(middleTipX - 18, middleTipY - 18, 36, 36);
            g.fillOval(rightTipX - 18, outerTipY - 18, 36, 36);
            g.setColor(AppTheme.INK);
            g.draw(crown);
            g.drawOval(leftTipX - 18, outerTipY - 18, 36, 36);
            g.drawOval(middleTipX - 18, middleTipY - 18, 36, 36);
            g.drawOval(rightTipX - 18, outerTipY - 18, 36, 36);
            g.drawLine(x + width / 3 - 26, y + 164, x + width / 3 + 5, y + 179);
            g.drawLine(x + width / 3 + 5, y + 179, x + width / 3 - 26, y + 194);
            g.drawLine(x + width * 2 / 3 + 26, y + 164, x + width * 2 / 3 - 5, y + 179);
            g.drawLine(x + width * 2 / 3 - 5, y + 179, x + width * 2 / 3 + 26, y + 194);
            g.drawLine(centerX - 28, y + 224, centerX + 28, y + 224);
            g.dispose();
            return bossSprite;
        }

        private void paintStaticHealthBar(Graphics2D g) {
            Rectangle2D bounds = healthBarBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            int height = (int) bounds.getHeight();
            int gap = 5;
            int segmentHeight = (height - gap * (HEALTH_SEGMENTS + 1)) / HEALTH_SEGMENTS;

            g.drawRect(x - 8, y - 8, width + 16, height + 16);
            for (int index = 0; index < HEALTH_SEGMENTS; index++) {
                int segmentY = y + gap + index * (segmentHeight + gap);
                g.drawRect(x + 4, segmentY, width - 8, segmentHeight);
            }
            paintHeart(g, x + width / 2, y + height + 55);
        }

        private void paintHealthBar(Graphics2D g) {
            Rectangle2D bounds = healthBarBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            int height = (int) bounds.getHeight();
            int gap = 5;
            int segmentHeight = (height - gap * (HEALTH_SEGMENTS + 1)) / HEALTH_SEGMENTS;
            int visibleSegments = (int) Math.ceil(healthRatio * HEALTH_SEGMENTS);
            for (int index = HEALTH_SEGMENTS - visibleSegments; index < HEALTH_SEGMENTS; index++) {
                int segmentY = y + gap + index * (segmentHeight + gap);
                g.fillRect(x + 4, segmentY, width - 8, segmentHeight);
            }
            int handleY = y + (int) Math.round((1 - healthRatio) * height);
            g.setStroke(HEALTH_HANDLE_STROKE);
            g.drawLine(x - 15, handleY, x + width + 15, handleY);
            g.setStroke(NORMAL_STROKE);
        }

        private void paintHeart(Graphics2D g, int centerX, int centerY) {
            g.fillOval(centerX - 25, centerY - 18, 28, 28);
            g.fillOval(centerX - 3, centerY - 18, 28, 28);
            int[] xPoints = {centerX - 25, centerX + 25, centerX};
            int[] yPoints = {centerY - 2, centerY - 2, centerY + 30};
            g.fillPolygon(xPoints, yPoints, 3);
        }

        private void paintWeapon(Graphics2D g) {
            int baseline = weaponBaseline();
            int centerX = (int) Math.round(weaponX);
            g.drawRect(centerX - 22, baseline - 18, 44, 18);
            g.drawLine(centerX, baseline - 18, centerX, baseline - 42);
            g.drawLine(centerX - 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX + 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX - 22, baseline, centerX - 30, baseline + 8);
            g.drawLine(centerX + 22, baseline, centerX + 30, baseline + 8);
        }

        private void paintPlayerBullets(Graphics2D g) {
            for (PlayerBullet bullet : playerBullets) {
                g.fillOval(bullet.x - 4, (int) Math.round(bullet.y) - 9, 8, 16);
            }
        }

        private void paintBossBullets(Graphics2D g) {
            for (BossBullet bullet : bossBullets) {
                g.drawOval((int) bullet.x - 7, (int) bullet.y - 7, 14, 14);
            }
        }

        private void paintHint(Graphics2D g) {
            g.setFont(HINT_FONT);
            g.drawString("A / D 左右移动    鼠标左键单发射击", 30, getHeight() - 16);
        }
    }

    private static final class PlayerBullet {
        private final int x;
        private double y;

        PlayerBullet(int x, int y) {
            this.x = x;
            this.y = y;
        }

        Rectangle2D bounds() {
            return new Rectangle2D.Double(x - 4, y - 9, 8, 16);
        }
    }

    private static final class BossBullet {
        private double x;
        private double y;
        private final double velocityX;
        private final double velocityY;

        BossBullet(double x, double y, double velocityX, double velocityY) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
        }

        Rectangle2D bounds() {
            return new Rectangle2D.Double(x - 7, y - 7, 14, 14);
        }
    }
}
