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

public class LevelThreeFrame extends JFrame {
    private static final int LEVEL = 3;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelThreeGamePanel gamePanel = new LevelThreeGamePanel();
    private boolean returned;

    public LevelThreeFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第3关");
        setSize(new Dimension(1100, 720));
        setMinimumSize(new Dimension(900, 620));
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

        JLabel levelLabel = new JLabel("第 3 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n第 4 关已经解锁。",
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

    private void returnToLevelSelection() {
        if (returned) {
            return;
        }
        returned = true;
        gamePanel.stopGame();
        dispose();
        returnCallback.run();
    }

    private final class LevelThreeGamePanel extends JPanel {
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final double CHARACTER_SPEED = 4.25;
        private static final int CHARACTER_HEIGHT = 82;
        private static final double JUMP_VELOCITY = 18.0;
        private static final double GRAVITY = 0.9;
        private static final int BRICK_SIZE = 58;
        private static final int GOAL_HEIGHT_ABOVE_GROUND = 210;
        private static final int COVER_WIDTH = 500;
        private static final int COVER_PADDING = 24;
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final Font COVER_FONT = new Font("SansSerif", Font.BOLD, 22);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 13);

        private final Timer animationTimer;
        private final Rectangle2D.Double cover = new Rectangle2D.Double();

        private double playerX = 110;
        private int dragOffsetX;
        private int dragOffsetY;
        private double playerLift;
        private double verticalVelocity;
        private boolean coverInitialized;
        private boolean draggingCover;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean jumpKeyDown;
        private boolean onGround = true;
        private boolean paused;
        private boolean finished;
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;

        LevelThreeGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            installKeyboardControls();
            installMouseControls();
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent event) {
                    clearInputState();
                }
            });
            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
        }

        void startGame() {
            clearInputState();
            animationTimer.start();
            focusGame();
        }

        void stopGame() {
            clearInputState();
            animationTimer.stop();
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
            getActionMap().put("jump", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                    if (!jumpKeyDown && onGround && !paused && !finished) {
                        onGround = false;
                        verticalVelocity = JUMP_VELOCITY;
                        AppAudio.playEffect(AppAudio.Effect.JUMP);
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

        private void installMouseControls() {
            MouseAdapter mouseAdapter = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    ensureCoverPosition();
                    focusGame();
                    if (!paused && !finished && cover.contains(event.getPoint())) {
                        draggingCover = true;
                        dragOffsetX = (int) (event.getX() - cover.x);
                        dragOffsetY = (int) (event.getY() - cover.y);
                    }
                }

                @Override
                public void mouseDragged(MouseEvent event) {
                    if (!draggingCover || paused || finished) {
                        return;
                    }
                    double nextX = clamp(event.getX() - dragOffsetX, 10, getWidth() - cover.width - 10);
                    double nextY = clamp(event.getY() - dragOffsetY, 10, getHeight() - cover.height - 10);
                    Rectangle2D nextCover = new Rectangle2D.Double(nextX, nextY, cover.width, cover.height);
                    if (!nextCover.intersects(characterBounds())) {
                        cover.x = nextX;
                        cover.y = nextY;
                    }
                }

                @Override
                public void mouseReleased(MouseEvent event) {
                    draggingCover = false;
                }
            };
            addMouseListener(mouseAdapter);
            addMouseMotionListener(mouseAdapter);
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
            ensureCoverPosition();
            updateHorizontalMovement();
            updateGroundSupport();
            updateVerticalMovement();
            if (characterBounds().intersects(flagBounds())) {
                finished = true;
                stopGame();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(LevelThreeFrame.this::completeLevel);
            }
            repaint();
        }

        private void updateHorizontalMovement() {
            double movement = 0;
            if (moveLeft) {
                movement -= CHARACTER_SPEED * FRAME_SCALE;
            }
            if (moveRight) {
                movement += CHARACTER_SPEED * FRAME_SCALE;
            }
            if (movement == 0) {
                return;
            }

            double nextPlayerX = Math.max(26, Math.min(getWidth() - 26, playerX + movement));
            for (Rectangle2D obstacle : obstacleBounds()) {
                Rectangle2D nextBounds = characterBounds(nextPlayerX, playerLift);
                if (!nextBounds.intersects(obstacle)) {
                    continue;
                }
                if (movement > 0) {
                    nextPlayerX = obstacle.getMinX() - 18;
                } else {
                    nextPlayerX = obstacle.getMaxX() + 18;
                }
            }
            playerX = Math.max(26, Math.min(getWidth() - 26, nextPlayerX));
        }

        private void updateGroundSupport() {
            if (!onGround) {
                return;
            }
            Rectangle2D character = characterBounds();
            if (Math.abs(character.getMaxY() - baseline()) < 0.1) {
                return;
            }
            for (Rectangle2D obstacle : obstacleBounds()) {
                if (horizontallyOverlaps(character, obstacle)
                        && Math.abs(character.getMaxY() - obstacle.getMinY()) < 0.1) {
                    return;
                }
            }
            onGround = false;
            verticalVelocity = 0;
        }

        private void updateVerticalMovement() {
            if (onGround) {
                return;
            }

            Rectangle2D previousBounds = characterBounds();
            double movement = verticalVelocity * FRAME_SCALE;
            playerLift += movement;
            verticalVelocity -= GRAVITY * FRAME_SCALE;

            if (movement > 0) {
                double blockingBottom = Double.NEGATIVE_INFINITY;
                for (Rectangle2D obstacle : obstacleBounds()) {
                    if (characterBounds().intersects(obstacle)
                            && previousBounds.getMinY() >= obstacle.getMaxY() - 0.1) {
                        blockingBottom = Math.max(blockingBottom, obstacle.getMaxY());
                    }
                }
                if (blockingBottom != Double.NEGATIVE_INFINITY) {
                    playerLift = baseline() - CHARACTER_HEIGHT - blockingBottom;
                    verticalVelocity = 0;
                }
            } else {
                double landingTop = Double.POSITIVE_INFINITY;
                for (Rectangle2D obstacle : obstacleBounds()) {
                    if (characterBounds().intersects(obstacle)
                            && previousBounds.getMaxY() <= obstacle.getMinY() + 0.1) {
                        landingTop = Math.min(landingTop, obstacle.getMinY());
                    }
                }
                if (landingTop != Double.POSITIVE_INFINITY) {
                    playerLift = baseline() - landingTop;
                    verticalVelocity = 0;
                    onGround = true;
                }
            }

            if (playerLift <= 0) {
                playerLift = 0;
                verticalVelocity = 0;
                onGround = true;
            }
        }

        private int baseline() {
            return getHeight() - 78;
        }

        private int brickX() {
            return getWidth() / 2 - BRICK_SIZE / 2;
        }

        private int brickY() {
            return baseline() - GOAL_HEIGHT_ABOVE_GROUND;
        }

        private Rectangle2D characterBounds() {
            return characterBounds(playerX, playerLift);
        }

        private Rectangle2D characterBounds(double centerX, double lift) {
            return new Rectangle2D.Double(
                    centerX - 18,
                    baseline() - CHARACTER_HEIGHT - lift,
                    36,
                    CHARACTER_HEIGHT
            );
        }

        private Rectangle2D[] obstacleBounds() {
            return new Rectangle2D[] {cover, brickBounds()};
        }

        private Rectangle2D brickBounds() {
            return new Rectangle2D.Double(brickX(), brickY(), BRICK_SIZE, BRICK_SIZE);
        }

        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        private Rectangle2D flagBounds() {
            int poleX = brickX() + BRICK_SIZE / 2;
            return new Rectangle2D.Double(poleX - 8, brickY() - BRICK_SIZE, BRICK_SIZE, BRICK_SIZE);
        }

        private void ensureCoverPosition() {
            if (coverInitialized || getWidth() <= 0 || getHeight() <= 0) {
                return;
            }
            cover.width = Math.min(COVER_WIDTH, getWidth() - 40);
            cover.height = BRICK_SIZE * 3 + COVER_PADDING * 2;
            cover.x = (getWidth() - cover.width) / 2.0;
            cover.y = Math.max(42, brickY() - BRICK_SIZE * 2 - COVER_PADDING);
            coverInitialized = true;
        }

        private double clamp(double value, double minimum, double maximum) {
            return Math.max(minimum, Math.min(maximum, value));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            ensureCoverPosition();
            ensureStaticLayer();
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);

            g.drawImage(staticLayer, 0, 0, null);
            paintCharacter(g);
            paintCover(g);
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
            g.drawLine(36, baseline(), getWidth() - 36, baseline());
            paintGoal(g);
            paintHint(g);
            g.dispose();
        }

        private void paintGoal(Graphics2D g) {
            int x = brickX();
            int y = brickY();
            int poleX = x + BRICK_SIZE / 2;

            g.drawRect(x, y, BRICK_SIZE, BRICK_SIZE);
            g.drawLine(x, y + BRICK_SIZE / 2, x + BRICK_SIZE, y + BRICK_SIZE / 2);
            g.drawLine(x + BRICK_SIZE / 2, y, x + BRICK_SIZE / 2, y + BRICK_SIZE);
            GameAssets.drawFlag(g, poleX, y, BRICK_SIZE * 2);
        }

        private void paintCharacter(Graphics2D g) {
            int y = baseline() - (int) Math.round(playerLift);
            GameAssets.drawCharacter(g, (int) Math.round(playerX), y, !onGround, moveLeft || moveRight);
        }

        private void paintCover(Graphics2D g) {
            g.setColor(Color.WHITE);
            g.fill(cover);
            g.setColor(AppTheme.INK);
            g.draw(cover);
            g.setFont(COVER_FONT);
            String text = "该关卡尚未完成，感谢您的支持！";
            int textWidth = g.getFontMetrics().stringWidth(text);
            int textX = (int) (cover.x + (cover.width - textWidth) / 2.0);
            int textY = (int) (cover.y + cover.height / 2.0 + 8);
            g.drawString(text, textX, textY);
        }

        private void paintHint(Graphics2D g) {
            g.setColor(AppTheme.MUTED);
            g.setFont(HINT_FONT);
            g.drawString("A / D 左右移动    空格或 W 跳跃", 30, getHeight() - 18);
            g.setColor(AppTheme.INK);
        }
    }
}
