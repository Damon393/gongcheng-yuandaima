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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.sql.SQLException;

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

public class LevelFiveFrame extends JFrame {
    private static final int LEVEL = 5;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelFiveGamePanel gamePanel = new LevelFiveGamePanel();
    private boolean returned;

    public LevelFiveFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第5关");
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

        JLabel levelLabel = new JLabel("第 5 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n第 6 关已经解锁。",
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
                "你被淘汰了！",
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

    private final class LevelFiveGamePanel extends JPanel {
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final int WAIT_MILLISECONDS = 30_000;
        private static final double CHARACTER_SPEED = 4.25;
        private static final int CHARACTER_HEIGHT = 82;
        private static final int CORPSE_HEIGHT = 42;
        private static final double JUMP_VELOCITY = 18.0;
        private static final double GRAVITY = 0.9;
        private static final int SPIKE_HEIGHT = 32;
        private static final int SPIKE_WIDTH = 30;
        private static final int SPIKE_DROP_SPEED = 30;
        private static final double FLAG_MOVE_SPEED = 0.45;
        private static final int FAILURE_DELAY_MILLISECONDS = 900;
        private static final double CORPSE_GRAVITY = 1.15;
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 13);

        private final Timer animationTimer;
        private final Timer corpseTimer;

        private double playerX = 92;
        private double playerLift;
        private double verticalVelocity;
        private double spikeLineY = 72;
        private double flagX;
        private int phaseElapsedMilliseconds;
        private boolean flagInitialized;
        private boolean spikeDropping;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean jumpKeyDown;
        private boolean onGround = true;
        private boolean paused;
        private boolean finished;
        private boolean successScheduled;
        private boolean failureScheduled;
        private boolean corpseVisible;
        private double corpseBaselineY;
        private double corpseVelocity;
        private FlagPhase flagPhase = FlagPhase.FIRST_WAIT;
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;

        LevelFiveGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            installKeyboardControls();
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent event) {
                    clearInputState();
                }
            });
            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
            corpseTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateCorpse());
            corpseTimer.setCoalesce(true);
        }

        void startGame() {
            clearInputState();
            animationTimer.start();
            focusGame();
        }

        void stopGame() {
            clearInputState();
            animationTimer.stop();
            corpseTimer.stop();
        }

        void resetGame() {
            playerX = 92;
            playerLift = 0;
            verticalVelocity = 0;
            spikeLineY = 72;
            phaseElapsedMilliseconds = 0;
            flagInitialized = false;
            spikeDropping = false;
            onGround = true;
            paused = false;
            finished = false;
            successScheduled = false;
            failureScheduled = false;
            corpseVisible = false;
            corpseBaselineY = 0;
            corpseVelocity = 0;
            corpseTimer.stop();
            flagPhase = FlagPhase.FIRST_WAIT;
            clearInputState();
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
                clearInputState();
            }
        }

        private void installKeyboardControls() {
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed A"), "moveLeft");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released A"), "stopLeft");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed D"), "moveRight");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released D"), "stopRight");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed SPACE"), "jump");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released SPACE"), "stopJump");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed W"), "jump");
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("released W"), "stopJump");

            getActionMap().put("moveLeft", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!paused && !finished) {
                        moveLeft = true;
                        startSpikeDrop();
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
                        startSpikeDrop();
                    }
                }
            });
            getActionMap().put("stopRight", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    moveRight = false;
                }
            });
            getActionMap().put("jump", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!jumpKeyDown && !paused && !finished) {
                        startSpikeDrop();
                        if (onGround) {
                            onGround = false;
                            verticalVelocity = JUMP_VELOCITY;
                            AppAudio.playEffect(AppAudio.Effect.JUMP);
                        }
                    }
                    jumpKeyDown = true;
                }
            });
            getActionMap().put("stopJump", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    jumpKeyDown = false;
                }
            });
        }

        private void startSpikeDrop() {
            spikeDropping = true;
        }

        private void clearMovementState() {
            moveLeft = false;
            moveRight = false;
        }

        private void clearInputState() {
            clearMovementState();
            jumpKeyDown = false;
        }

        private void updateGame() {
            if (paused || finished) {
                return;
            }
            ensureFlagPosition();
            updateFlag();
            updatePlayer();
            if (characterBounds().intersects(flagBounds())) {
                scheduleSuccess();
                return;
            }
            updateSpikes();
            repaint();
        }

        private void updateFlag() {
            phaseElapsedMilliseconds += ANIMATION_DELAY_MILLISECONDS;
            if (flagPhase == FlagPhase.FIRST_WAIT) {
                if (phaseElapsedMilliseconds >= WAIT_MILLISECONDS) {
                    enterFlagPhase(FlagPhase.MOVE_TO_MIDDLE);
                }
            } else if (flagPhase == FlagPhase.MOVE_TO_MIDDLE) {
                flagX = Math.max(middleFlagX(), flagX - FLAG_MOVE_SPEED * FRAME_SCALE);
                if (flagX <= middleFlagX()) {
                    enterFlagPhase(FlagPhase.SECOND_WAIT);
                }
            } else if (flagPhase == FlagPhase.SECOND_WAIT) {
                if (phaseElapsedMilliseconds >= WAIT_MILLISECONDS) {
                    enterFlagPhase(FlagPhase.MOVE_TO_PLAYER);
                }
            } else if (flagPhase == FlagPhase.MOVE_TO_PLAYER) {
                flagX = Math.max(nearPlayerFlagX(), flagX - FLAG_MOVE_SPEED * FRAME_SCALE);
                if (flagX <= nearPlayerFlagX()) {
                    enterFlagPhase(FlagPhase.READY);
                }
            }
        }

        private void enterFlagPhase(FlagPhase phase) {
            flagPhase = phase;
            phaseElapsedMilliseconds = 0;
        }

        private void updatePlayer() {
            if (moveLeft) {
                playerX -= CHARACTER_SPEED * FRAME_SCALE;
            }
            if (moveRight) {
                playerX += CHARACTER_SPEED * FRAME_SCALE;
            }
            playerX = Math.max(24, Math.min(getWidth() - 24, playerX));

            if (!onGround) {
                playerLift += verticalVelocity * FRAME_SCALE;
                verticalVelocity -= GRAVITY * FRAME_SCALE;
                if (playerLift <= 0) {
                    playerLift = 0;
                    verticalVelocity = 0;
                    onGround = true;
                }
            }
        }

        private void updateSpikes() {
            if (!spikeDropping) {
                return;
            }
            spikeLineY += SPIKE_DROP_SPEED * FRAME_SCALE;
            if (spikeLineY + SPIKE_HEIGHT >= characterBounds().getMinY()) {
                scheduleFailure();
            }
        }

        private void scheduleSuccess() {
            if (successScheduled || finished) {
                return;
            }
            successScheduled = true;
            finished = true;
            stopGame();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.SUCCESS);
            LevelCompletionDelay.run(LevelFiveFrame.this::completeLevel);
        }

        private void scheduleFailure() {
            if (failureScheduled || finished) {
                return;
            }
            failureScheduled = true;
            finished = true;
            clearInputState();
            animationTimer.stop();
            startCorpseFall();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.DEATH);
            Timer timer = new Timer(FAILURE_DELAY_MILLISECONDS, event -> failLevel());
            timer.setRepeats(false);
            timer.start();
        }

        private void startCorpseFall() {
            corpseVisible = true;
            corpseBaselineY = baseline() - playerLift;
            corpseVelocity = Math.max(0, -verticalVelocity);
            corpseTimer.start();
        }

        private void updateCorpse() {
            if (!corpseVisible) {
                corpseTimer.stop();
                return;
            }
            corpseVelocity += CORPSE_GRAVITY * FRAME_SCALE;
            corpseBaselineY = Math.min(baseline(), corpseBaselineY + corpseVelocity * FRAME_SCALE);
            if (corpseBaselineY >= baseline()) {
                corpseTimer.stop();
            }
            repaint();
        }

        private int baseline() {
            return getHeight() - 66;
        }

        private double middleFlagX() {
            return (getWidth() - 92 + playerX) / 2.0;
        }

        private double nearPlayerFlagX() {
            return playerX + 29;
        }

        private void ensureFlagPosition() {
            if (!flagInitialized && getWidth() > 0) {
                flagX = getWidth() - 92;
                flagInitialized = true;
            }
        }

        private Rectangle2D characterBounds() {
            return new Rectangle2D.Double(
                    playerX - 18,
                    baseline() - CHARACTER_HEIGHT - playerLift,
                    36,
                    CHARACTER_HEIGHT
            );
        }

        private Rectangle2D flagBounds() {
            return new Rectangle2D.Double(flagX - 5, baseline() - 88, 12, 88);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            ensureFlagPosition();
            ensureStaticLayer();
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);

            g.drawImage(staticLayer, 0, 0, null);
            paintSpikedCeiling(g);
            paintFlag(g);
            paintCharacter(g);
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
            g.drawLine(32, baseline(), getWidth() - 32, baseline());
            paintHint(g);
            g.dispose();
        }

        private void paintSpikedCeiling(Graphics2D g) {
            int y = (int) Math.round(spikeLineY);
            g.drawLine(22, y, getWidth() - 22, y);
            for (int x = 22; x < getWidth() - 22; x += SPIKE_WIDTH) {
                int right = Math.min(x + SPIKE_WIDTH, getWidth() - 22);
                int[] xPoints = {x, x + (right - x) / 2, right};
                int[] yPoints = {y, y + SPIKE_HEIGHT, y};
                g.fillPolygon(xPoints, yPoints, 3);
            }
        }

        private void paintFlag(Graphics2D g) {
            int x = (int) Math.round(flagX);
            GameAssets.drawFlag(g, x, baseline(), 126);
        }

        private void paintCharacter(Graphics2D g) {
            if (finished && corpseVisible) {
                GameAssets.drawDeadCharacter(
                        g,
                        (int) Math.round(playerX),
                        (int) Math.round(corpseBaselineY),
                        CORPSE_HEIGHT
                );
                return;
            }
            int y = baseline() - (int) Math.round(playerLift);
            GameAssets.drawCharacter(g, (int) Math.round(playerX), y, !onGround, moveLeft || moveRight);
        }

        private void paintHint(Graphics2D g) {
            g.setColor(AppTheme.MUTED);
            g.setFont(HINT_FONT);
            g.drawString("A / D 左右移动    空格或 W 跳跃", 30, getHeight() - 18);
            g.setColor(AppTheme.INK);
        }
    }

    private enum FlagPhase {
        FIRST_WAIT,
        MOVE_TO_MIDDLE,
        SECOND_WAIT,
        MOVE_TO_PLAYER,
        READY
    }
}
