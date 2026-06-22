package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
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

public class LevelFourFrame extends JFrame {
    private static final int LEVEL = 4;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelFourGamePanel gamePanel = new LevelFourGamePanel();
    private boolean returned;

    public LevelFourFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第4关");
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

        JLabel levelLabel = new JLabel("第 4 关", SwingConstants.RIGHT);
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
                    "回答正确！\n第 5 关已经解锁。",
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
                "选项错误！",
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

    private final class LevelFourGamePanel extends JPanel {
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final double CHARACTER_SPEED = 4.25;
        private static final int CHARACTER_HEIGHT = 82;
        private static final int CORPSE_HEIGHT = 42;
        private static final double JUMP_VELOCITY = 18.0;
        private static final double GRAVITY = 0.9;
        private static final int BLOCK_SIZE = 62;
        private static final int BLOCK_GAP = 24;
        private static final int MAX_JUMP_HEIGHT =
                (int) Math.round(JUMP_VELOCITY * JUMP_VELOCITY / (2 * GRAVITY));
        private static final int FAILURE_DELAY_MILLISECONDS = 900;
        private static final double CORPSE_GRAVITY = 1.15;
        private static final String SIGN_FIRST_LINE = "感谢刘毅老师的认真教学！";
        private static final String SIGN_SECOND_LINE = "制作人：24级计算机3班黄天戈";
        private static final Font SIGN_FONT = new Font("SansSerif", Font.BOLD, 20);
        private static final Font SIGN_SECONDARY_FONT = new Font("SansSerif", Font.PLAIN, 17);
        private static final Font QUESTION_FONT = new Font("SansSerif", Font.BOLD, 28);
        private static final Font ANSWER_FONT = new Font("SansSerif", Font.PLAIN, 19);
        private static final Font BLOCK_FONT = new Font("SansSerif", Font.BOLD, 26);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 13);
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final int SIGN_HORIZONTAL_PADDING = 20;
        private static final int SIGN_VERTICAL_PADDING = 18;
        private static final int SIGN_LINE_GAP = 16;

        private final Timer animationTimer;
        private final Timer corpseTimer;
        private final boolean[] revealedSpikes = new boolean[4];

        private double playerX = 80;
        private double playerLift;
        private double verticalVelocity;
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
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;

        LevelFourGamePanel() {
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
            playerX = 80;
            playerLift = 0;
            verticalVelocity = 0;
            onGround = true;
            jumpKeyDown = false;
            successScheduled = false;
            failureScheduled = false;
            corpseVisible = false;
            corpseBaselineY = 0;
            corpseVelocity = 0;
            corpseTimer.stop();
            finished = false;
            paused = false;
            for (int index = 0; index < revealedSpikes.length; index++) {
                revealedSpikes[index] = false;
            }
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
            updateHorizontalMovement();
            updateGroundSupport();
            updateVerticalMovement();
            if (!finished && characterBounds().intersects(liuYiBounds())) {
                scheduleSuccess();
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

            double nextPlayerX = Math.max(24, Math.min(getWidth() - 24, playerX + movement));
            for (int index = 0; index < revealedSpikes.length; index++) {
                Rectangle2D block = blockBounds(index);
                if (!characterBounds(nextPlayerX, playerLift).intersects(block)) {
                    continue;
                }
                if (movement > 0) {
                    nextPlayerX = block.getMinX() - 18;
                } else {
                    nextPlayerX = block.getMaxX() + 18;
                }
            }
            playerX = Math.max(24, Math.min(getWidth() - 24, nextPlayerX));
        }

        private void updateGroundSupport() {
            if (!onGround) {
                return;
            }
            Rectangle2D character = characterBounds();
            if (Math.abs(character.getMaxY() - baseline()) < 0.1) {
                return;
            }
            for (int index = 0; index < revealedSpikes.length; index++) {
                Rectangle2D block = blockBounds(index);
                if (horizontallyOverlaps(character, block)
                        && Math.abs(character.getMaxY() - block.getMinY()) < 0.1) {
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
                for (int index = 0; index < revealedSpikes.length; index++) {
                    Rectangle2D block = blockBounds(index);
                    if (characterBounds().intersects(block)
                            && previousBounds.getMinY() >= block.getMaxY() - 0.1) {
                        playerLift = baseline() - CHARACTER_HEIGHT - block.getMaxY();
                        verticalVelocity = 0;
                        revealedSpikes[index] = true;
                        scheduleFailure();
                        return;
                    }
                }
            } else {
                for (int index = 0; index < revealedSpikes.length; index++) {
                    Rectangle2D block = blockBounds(index);
                    if (characterBounds().intersects(block)
                            && previousBounds.getMaxY() <= block.getMinY() + 0.1) {
                        playerLift = baseline() - block.getMinY();
                        verticalVelocity = 0;
                        onGround = true;
                        return;
                    }
                }
            }

            if (playerLift <= 0) {
                playerLift = 0;
                verticalVelocity = 0;
                onGround = true;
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
            LevelCompletionDelay.run(LevelFourFrame.this::completeLevel);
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
            return getHeight() - 64;
        }

        private int blocksStartX() {
            return 76;
        }

        private Rectangle2D blockBounds(int index) {
            int x = blocksStartX() + index * (BLOCK_SIZE + BLOCK_GAP);
            int y = baseline() - 176;
            return new Rectangle2D.Double(x, y, BLOCK_SIZE, BLOCK_SIZE);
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

        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        private int signX() {
            return Math.max(520, getWidth() - signWidth() - 46);
        }

        private int signWidth() {
            FontMetrics firstLineMetrics = getFontMetrics(SIGN_FONT);
            FontMetrics secondLineMetrics = getFontMetrics(SIGN_SECONDARY_FONT);
            int contentWidth = Math.max(
                    firstLineMetrics.stringWidth(SIGN_FIRST_LINE),
                    secondLineMetrics.stringWidth(SIGN_SECOND_LINE)
            );
            return contentWidth + SIGN_HORIZONTAL_PADDING * 2;
        }

        private int signHeight() {
            return getFontMetrics(SIGN_FONT).getHeight()
                    + getFontMetrics(SIGN_SECONDARY_FONT).getHeight()
                    + SIGN_LINE_GAP
                    + SIGN_VERTICAL_PADDING * 2;
        }

        private int signFirstLineBaseline() {
            return baseline() - MAX_JUMP_HEIGHT + 10;
        }

        private Rectangle2D liuYiBounds() {
            FontMetrics metrics = getFontMetrics(SIGN_FONT);
            int textX = signX() + SIGN_HORIZONTAL_PADDING;
            int wordX = textX + metrics.stringWidth("感谢");
            int baselineY = signFirstLineBaseline();
            return new Rectangle2D.Double(
                    wordX,
                    baselineY - metrics.getAscent(),
                    metrics.stringWidth("刘毅"),
                    metrics.getHeight()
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
            paintRevealedSpikes(g);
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
            paintQuestion(g);
            g.drawLine(30, baseline(), getWidth() - 30, baseline());
            paintStaticBlocks(g);
            paintSign(g);
            paintHint(g);
            g.dispose();
        }

        private void paintQuestion(Graphics2D g) {
            int centerX = getWidth() / 2;
            g.setFont(QUESTION_FONT);
            drawCentered(g, "谁是世界上最帅气的男人？", centerX, 62);
            g.setFont(ANSWER_FONT);
            drawCentered(g, "A. 吴彦祖    B. 成龙    C. 迈克尔 杰克逊    D. 蔡徐坤", centerX, 104);
        }

        private void paintStaticBlocks(Graphics2D g) {
            g.setFont(BLOCK_FONT);
            for (int index = 0; index < revealedSpikes.length; index++) {
                Rectangle2D bounds = blockBounds(index);
                int x = (int) bounds.getX();
                int y = (int) bounds.getY();
                int size = (int) bounds.getWidth();
                g.drawRect(x, y, size, size);
                drawCentered(g, String.valueOf((char) ('A' + index)), x + size / 2, y + size / 2 + 10);
            }
        }

        private void paintRevealedSpikes(Graphics2D g) {
            for (int index = 0; index < revealedSpikes.length; index++) {
                if (!revealedSpikes[index]) {
                    continue;
                }
                Rectangle2D bounds = blockBounds(index);
                paintSpikes(g, (int) bounds.getX(), (int) bounds.getY(), (int) bounds.getWidth());
            }
        }

        private void paintSpikes(Graphics2D g, int x, int y, int size) {
            Color previousColor = g.getColor();
            g.setColor(Color.RED);
            int spikeWidth = size / 3;
            for (int index = 0; index < 3; index++) {
                int left = x + index * spikeWidth;
                int[] xPoints = {left, left + spikeWidth / 2, left + spikeWidth};
                int[] yPoints = {y + size, y + size + 34, y + size};
                g.fillPolygon(xPoints, yPoints, 3);
            }
            g.setColor(previousColor);
        }

        private void paintSign(Graphics2D g) {
            int x = signX();
            int firstLineY = signFirstLineBaseline();
            int y = firstLineY - getFontMetrics(SIGN_FONT).getAscent() - SIGN_VERTICAL_PADDING;
            int width = Math.min(signWidth(), getWidth() - x - 32);
            int height = signHeight();

            g.drawRect(x, y, width, height);
            g.drawLine(x + 18, y + height, x + 4, baseline());
            g.drawLine(x + width - 18, y + height, x + width - 4, baseline());

            g.setFont(SIGN_FONT);
            g.drawString(SIGN_FIRST_LINE, x + SIGN_HORIZONTAL_PADDING, firstLineY);
            g.setFont(SIGN_SECONDARY_FONT);
            g.drawString(
                    SIGN_SECOND_LINE,
                    x + SIGN_HORIZONTAL_PADDING,
                    firstLineY + getFontMetrics(SIGN_FONT).getDescent() + SIGN_LINE_GAP
                            + getFontMetrics(SIGN_SECONDARY_FONT).getAscent()
            );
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

        private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, centerX - textWidth / 2, baselineY);
        }
    }
}
