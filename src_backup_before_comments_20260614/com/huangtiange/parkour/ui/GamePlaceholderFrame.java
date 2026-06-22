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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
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

public class GamePlaceholderFrame extends JFrame {
    private static final int LEVEL = 1;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelOneGamePanel gamePanel = new LevelOneGamePanel();
    private boolean returned;

    public GamePlaceholderFrame(User user, int level, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        if (level != LEVEL) {
            throw new IllegalArgumentException("当前占位窗口仅用于第 1 关。");
        }
        initialize();
    }

    private void initialize() {
        setTitle("小游戏 - 第1关");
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

        JLabel levelLabel = new JLabel("第 1 关", SwingConstants.RIGHT);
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
        } catch (SQLException exception) {
            gamePanel.resumeAfterDatabaseError();
            JOptionPane.showMessageDialog(
                    this,
                    "保存进度失败：" + exception.getMessage(),
                    "数据库错误",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }
        JOptionPane.showMessageDialog(
                this,
                "恭喜抵达终点，第 1 关通关。\n第 2 关已经解锁。",
                "通关",
                JOptionPane.INFORMATION_MESSAGE
        );
        returnToLevelSelection();
    }

    private void failAfterFall() {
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
            gamePanel.restartAfterFallFailure();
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

    private final class LevelOneGamePanel extends JPanel {
        private static final int ANIMATION_DELAY_MILLISECONDS = 16;
        private static final int TILE_SIZE = 58;
        private static final int WORLD_TILE_COUNT = 51;
        private static final int PIT_START_TILE = 11;
        private static final int PIT_END_TILE = 14;
        private static final int CHARACTER_HEIGHT = 82;
        private static final int CHARACTER_WIDTH = 40;
        private static final double CHARACTER_SPEED = 4.25;
        private static final double JUMP_VELOCITY = -16.9;
        private static final double GRAVITY = 0.78;
        private static final double INITIAL_SPAWN_X = TILE_SIZE * 4.0;
        private static final double CHECKPOINT_X = TILE_SIZE * 27.5;
        private static final double KEY_X = TILE_SIZE * 20.0;
        private static final double KEY_Y_IN_TILES = 4.1;
        private static final double FIRST_PIPE_X = TILE_SIZE * 30.5;
        private static final double SECOND_PIPE_X = TILE_SIZE * 37.5;
        private static final double PIPE_WIDTH = TILE_SIZE * 2.0;
        private static final double PIPE_HEIGHT = TILE_SIZE * 3.0;
        private static final double PIPE_RIM_HEIGHT = 30.0;
        private static final double PIPE_RIM_OVERHANG = 24.0;
        private static final double FINISH_FLAG_X = TILE_SIZE * 46.5;
        private static final double OPENING_LUCKY_BLOCK_X_IN_TILES = 5.0;
        private static final double OPENING_LUCKY_BLOCK_HEIGHT_IN_TILES = 3.0;
        private static final double GO_TRAP_LEFT_X = TILE_SIZE * 6.0;
        private static final double GO_TRAP_RIGHT_X = PIT_START_TILE * TILE_SIZE;
        private static final double GO_TRAP_TRIGGER_X = TILE_SIZE * 8.5;
        private static final double GO_TRAP_HEIGHT = TILE_SIZE * 3.04;
        private static final double GO_TRAP_HEIGHT_IN_TILES = 5.04;
        private static final double GO_TRAP_FALL_ACCELERATION = 2.4;
        private static final int HAZARD_DEATH_DELAY_FRAMES = 55;
        private static final double CORPSE_GRAVITY = 1.05;
        private static final int CORPSE_HEIGHT = 54;
        private static final int PIPE_CEILING_BLOCK_COUNT = 5;
        private static final int MISSILE_COUNTDOWN_FRAMES = 180;
        private static final double MISSILE_SPEED = 7.2;
        private static final double MISSILE_WIDTH = 44;
        private static final double MISSILE_HEIGHT = 22;
        private static final double SECOND_PIPE_MISSILE_SPEED = 6.2;
        private static final int FALLING_GROUND_START_TILE = 41;
        private static final int FALLING_GROUND_END_TILE = 43;

        private final Timer animationTimer;
        private final List<MapBlock> floatingBlocks = new ArrayList<>();
        private final List<PipeCeilingBlock> pipeCeilingBlocks = new ArrayList<>();
        private final List<HiddenBlock> extraHiddenBlocks = new ArrayList<>();
        private final List<Rectangle2D> stableGroundSurfaces = new ArrayList<>();
        private final List<Rectangle2D> collapsibleGroundSurfaces = new ArrayList<>();
        private final Map<BufferedImage, Map<Long, BufferedImage>> scaledImageCache = new IdentityHashMap<>();
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;
        private int cachedGroundTop = Integer.MIN_VALUE;
        private final BufferedImage groundTile = loadLevelAsset("level1_ground_tile.png");
        private final BufferedImage cloud = loadLevelAsset("level1_cloud.png");
        private final BufferedImage cloudSpikes = loadLevelAsset("level1_cloud_spikes.jpg");
        private final BufferedImage grass = loadLevelAsset("level1_grass.png");
        private final BufferedImage luckyBlock = loadLevelAsset("level1_lucky_block.png");
        private final BufferedImage key = loadLevelAsset("level1_key.png");

        private double playerX = INITIAL_SPAWN_X;
        private double playerY;
        private double respawnX = INITIAL_SPAWN_X;
        private double verticalVelocity;
        private boolean playerInitialized;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean jumpKeyDown;
        private boolean onGround = true;
        private boolean pitRescueJumpAvailable = true;
        private boolean pitRescueJumpAllowed;
        private boolean fallFailureDialogPending;
        private boolean paused;
        private boolean checkpointActivated;
        private boolean keyCollected;
        private boolean finished;
        private MapBlock openingLuckyBlock;
        private boolean goTrapVisible;
        private boolean goTrapFalling;
        private boolean goTrapLanded;
        private double goTrapY;
        private double goTrapVelocity;
        private boolean cloudSpikesVisible;
        private boolean grassSpikesVisible;
        private boolean keyTrapVisible;
        private boolean pipeTrapTriggered;
        private int missileCountdownFrames;
        private boolean missilesActive;
        private double leftMissileX;
        private double rightMissileX;
        private boolean secondPipeMissileTriggered;
        private boolean secondPipeMissileActive;
        private double secondPipeMissileX;
        private double secondPipeMissileY;
        private boolean fallingGroundCollapsed;
        private boolean dying;
        private int deathDelayFrames;
        private boolean corpseVisible;
        private double corpseY;
        private double corpseVelocity;
        private int bonusMessageFrames;
        private String statusMessage = "";

        LevelOneGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            initializeFloatingBlocks();
            initializePipeCeilingBlocks();
            initializeExtraHiddenBlocks();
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
        }

        void startGame() {
            ensurePlayerPosition();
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

        void setPaused(boolean paused) {
            this.paused = paused;
            if (paused) {
                clearInputState();
            }
        }

        private void initializeFloatingBlocks() {
            openingLuckyBlock = addLuckyBlock(
                    OPENING_LUCKY_BLOCK_X_IN_TILES,
                    OPENING_LUCKY_BLOCK_HEIGHT_IN_TILES
            );
            addBrickBlock(17.5, 3.0);
            addLuckyBlock(18.5, 3.0);
            addBrickBlock(19.5, 3.0);
            addLuckyBlock(20.5, 3.0);
            addBrickBlock(21.5, 3.0);
            addBrickBlock(18.5, 5.45);
            addLuckyBlock(19.5, 5.45);
            addBrickBlock(20.5, 5.45);
        }

        private void initializePipeCeilingBlocks() {
            for (int index = 0; index < PIPE_CEILING_BLOCK_COUNT; index++) {
                pipeCeilingBlocks.add(new PipeCeilingBlock(index));
            }
        }

        private void initializeExtraHiddenBlocks() {
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 11.3, OPENING_LUCKY_BLOCK_HEIGHT_IN_TILES));
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 33.1, PIPE_HEIGHT / TILE_SIZE + 2.5));
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 34.4, PIPE_HEIGHT / TILE_SIZE + 2.5));
        }

        private void addBrickBlock(double tileX, double heightInTiles) {
            floatingBlocks.add(new MapBlock(tileX * TILE_SIZE, heightInTiles, false));
        }

        private MapBlock addLuckyBlock(double tileX, double heightInTiles) {
            MapBlock block = new MapBlock(tileX * TILE_SIZE, heightInTiles, true);
            floatingBlocks.add(block);
            return block;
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
                    if (!paused) {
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
                    if (!paused) {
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
                    if (!paused && !finished && !jumpKeyDown) {
                        if (onGround) {
                            jump();
                        } else if (pitRescueJumpAllowed && pitRescueJumpAvailable) {
                            pitRescueJumpAvailable = false;
                            pitRescueJumpAllowed = false;
                            jump();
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

        private void jump() {
            onGround = false;
            pitRescueJumpAllowed = false;
            verticalVelocity = JUMP_VELOCITY;
            AppAudio.playEffect(AppAudio.Effect.JUMP);
        }

        private void clearInputState() {
            moveLeft = false;
            moveRight = false;
            jumpKeyDown = false;
        }

        private void updateGame() {
            if (paused || finished) {
                return;
            }
            ensurePlayerPosition();
            if (dying) {
                updateCorpseFall();
                deathDelayFrames--;
                if (deathDelayFrames <= 0) {
                    respawnPlayer();
                }
                repaint();
                return;
            }
            updateHorizontalMovement();
            updateVerticalMovement();
            updateGoTrap();
            updateEnvironmentalHazards();
            updatePipeTrap();
            updateSecondPipeMissile();
            updateFallingGroundTrap();
            updateKey();
            updateCheckpoint();
            updateFinish();
            if (bonusMessageFrames > 0) {
                bonusMessageFrames--;
            }
            if (playerY > getHeight() + TILE_SIZE) {
                scheduleFallFailure();
            }
            repaint();
        }

        private void updateHorizontalMovement() {
            double movement = 0;
            if (moveLeft) {
                movement -= CHARACTER_SPEED;
            }
            if (moveRight) {
                movement += CHARACTER_SPEED;
            }
            if (movement == 0) {
                return;
            }

            double nextX = clamp(playerX + movement, CHARACTER_WIDTH / 2.0, worldWidth() - CHARACTER_WIDTH / 2.0);
            Rectangle2D nextBounds = horizontalCollisionBounds(nextX, playerY);
            for (Rectangle2D bounds : solidObstacleBounds()) {
                if (!nextBounds.intersects(bounds)) {
                    continue;
                }
                if (movement > 0) {
                    nextX = bounds.getMinX() - CHARACTER_WIDTH / 2.0;
                } else {
                    nextX = bounds.getMaxX() + CHARACTER_WIDTH / 2.0;
                }
                nextBounds = horizontalCollisionBounds(nextX, playerY);
            }
            playerX = nextX;
            if (onGround && !hasSupport(characterBounds())) {
                onGround = false;
                verticalVelocity = 0;
                pitRescueJumpAllowed = pitRescueJumpAvailable && isAbovePit(characterBounds());
            }
        }

        private void updateVerticalMovement() {
            if (onGround) {
                return;
            }

            Rectangle2D previousBounds = characterBounds();
            verticalVelocity += GRAVITY;
            double nextY = playerY + verticalVelocity;
            Rectangle2D nextBounds = characterBounds(playerX, nextY);

            if (verticalVelocity < 0) {
                for (MapBlock block : floatingBlocks) {
                    Rectangle2D bounds = block.bounds();
                    if (horizontallyOverlaps(nextBounds, bounds)
                            && previousBounds.getMinY() >= bounds.getMaxY()
                            && nextBounds.getMinY() <= bounds.getMaxY()) {
                        nextY = bounds.getMaxY();
                        verticalVelocity = 0;
                        triggerLuckyBlock(block);
                    }
                }
                if (goTrapVisible && !goTrapFalling) {
                    Rectangle2D bounds = goTrapBounds();
                    if (horizontallyOverlaps(nextBounds, bounds)
                            && previousBounds.getMinY() >= bounds.getMaxY()
                            && nextBounds.getMinY() <= bounds.getMaxY()) {
                        nextY = bounds.getMaxY();
                        verticalVelocity = 0;
                    }
                }
                for (PipeCeilingBlock block : pipeCeilingBlocks) {
                    Rectangle2D bounds = block.bounds();
                    if (horizontallyOverlaps(nextBounds, bounds)
                            && previousBounds.getMinY() >= bounds.getMaxY()
                            && nextBounds.getMinY() <= bounds.getMaxY()) {
                        nextY = bounds.getMaxY();
                        verticalVelocity = 0;
                        revealPipeCeilingBlock(block);
                    }
                }
                for (HiddenBlock block : extraHiddenBlocks) {
                    Rectangle2D bounds = block.bounds();
                    if (horizontallyOverlaps(nextBounds, bounds)
                            && previousBounds.getMinY() >= bounds.getMaxY()
                            && nextBounds.getMinY() <= bounds.getMaxY()) {
                        nextY = bounds.getMaxY();
                        verticalVelocity = 0;
                        block.visible = true;
                    }
                }
            } else {
                double landingY = Double.POSITIVE_INFINITY;
                for (Rectangle2D surface : landingSurfaces()) {
                    if (horizontallyOverlaps(nextBounds, surface)
                            && previousBounds.getMaxY() <= surface.getMinY()
                            && nextBounds.getMaxY() >= surface.getMinY()) {
                        landingY = Math.min(landingY, surface.getMinY() - CHARACTER_HEIGHT);
                    }
                }
                if (landingY != Double.POSITIVE_INFINITY) {
                    nextY = landingY;
                    verticalVelocity = 0;
                    onGround = true;
                    pitRescueJumpAvailable = true;
                    pitRescueJumpAllowed = false;
                }
            }
            playerY = nextY;
        }

        private void updateGoTrap() {
            if (!goTrapVisible) {
                return;
            }
            Rectangle2D bounds = goTrapBounds();
            if (!goTrapFalling && !goTrapLanded
                    && Math.abs(playerX - GO_TRAP_TRIGGER_X) <= TILE_SIZE * 0.42
                    && characterBounds().getMaxY() >= bounds.getMaxY()) {
                goTrapFalling = true;
                goTrapVelocity = 0;
            }
            if (!goTrapFalling) {
                return;
            }
            goTrapVelocity += GO_TRAP_FALL_ACCELERATION;
            goTrapY = Math.min(goTrapY + goTrapVelocity, groundTop() - GO_TRAP_HEIGHT);
            if (goTrapBounds().intersects(characterBounds())) {
                killPlayer("你被淘汰！");
                return;
            }
            if (goTrapY >= groundTop() - GO_TRAP_HEIGHT) {
                goTrapFalling = false;
                goTrapLanded = true;
            }
        }

        private void triggerLuckyBlock(MapBlock block) {
            if (!block.lucky || block.triggered) {
                return;
            }
            block.triggered = true;
            if (block == openingLuckyBlock) {
                activateGoTrap();
            }
            showStatus("金币 +1", 90);
            AppAudio.playEffect(AppAudio.Effect.COIN);
        }

        private void activateGoTrap() {
            goTrapVisible = true;
            resetGoTrapPosition();
        }

        private void updateKey() {
            if (!keyCollected && characterBounds().intersects(keyBounds())) {
                keyCollected = true;
                keyTrapVisible = true;
                showStatus("好奇心害死猫", 110);
            }
        }

        private void updateEnvironmentalHazards() {
            Rectangle2D character = characterBounds();
            if (!cloudSpikesVisible && character.intersects(cloudBounds())) {
                cloudSpikesVisible = true;
                killPlayer("你被淘汰！");
                return;
            }
            if (!grassSpikesVisible && character.intersects(grassHazardBounds())) {
                grassSpikesVisible = true;
                killPlayer("你被淘汰！");
                return;
            }
            if (keyTrapVisible
                    && (character.intersects(keyTrapLeftWallBounds())
                    || character.intersects(keyTrapRightWallBounds()))) {
                killPlayer("你被淘汰！");
            }
        }

        private void killPlayer(String message) {
            if (dying || finished) {
                return;
            }
            dying = true;
            deathDelayFrames = HAZARD_DEATH_DELAY_FRAMES;
            corpseVisible = true;
            corpseY = playerY;
            corpseVelocity = Math.max(0, verticalVelocity);
            showStatus(message, HAZARD_DEATH_DELAY_FRAMES);
            clearInputState();
            AppAudio.playEffect(AppAudio.Effect.DEATH);
        }

        private void scheduleFallFailure() {
            if (fallFailureDialogPending || dying || finished) {
                return;
            }
            fallFailureDialogPending = true;
            dying = true;
            corpseVisible = false;
            clearInputState();
            animationTimer.stop();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.DEATH);
            SwingUtilities.invokeLater(GamePlaceholderFrame.this::failAfterFall);
        }

        private void restartAfterFallFailure() {
            respawnPlayer();
            animationTimer.start();
            focusGame();
            repaint();
        }

        private void updateCorpseFall() {
            if (!corpseVisible) {
                return;
            }
            corpseVelocity += CORPSE_GRAVITY;
            double nextCorpseY = corpseY + corpseVelocity;
            int corpseTile = (int) Math.floor(playerX / TILE_SIZE);
            boolean hasGroundBelow = !isPitTile(corpseTile) && !isCollapsedGroundTile(corpseTile);
            if (hasGroundBelow && nextCorpseY + CHARACTER_HEIGHT >= groundTop()) {
                corpseY = groundTop() - CHARACTER_HEIGHT;
                corpseVelocity = 0;
                return;
            }
            corpseY = nextCorpseY;
            if (corpseY > getHeight() + TILE_SIZE) {
                corpseVisible = false;
            }
        }

        private void revealPipeCeilingBlock(PipeCeilingBlock block) {
            if (block.visible) {
                return;
            }
            block.visible = true;
            boolean allVisible = true;
            for (PipeCeilingBlock candidate : pipeCeilingBlocks) {
                if (!candidate.visible) {
                    allVisible = false;
                    break;
                }
            }
            if (allVisible && !pipeTrapTriggered) {
                pipeTrapTriggered = true;
                missileCountdownFrames = MISSILE_COUNTDOWN_FRAMES;
                showStatus("管道陷阱已启动", 90);
            }
        }

        private void updatePipeTrap() {
            if (missileCountdownFrames > 0) {
                missileCountdownFrames--;
                if (missileCountdownFrames == 0) {
                    activateMissiles();
                }
                return;
            }
            if (!missilesActive) {
                return;
            }
            leftMissileX += MISSILE_SPEED;
            rightMissileX -= MISSILE_SPEED;
            if (leftMissileBounds().intersects(characterBounds())
                    || rightMissileBounds().intersects(characterBounds())) {
                killPlayer("你被导弹淘汰！");
                return;
            }
            if (leftMissileX > secondPipeRimBounds().getMinX()
                    || rightMissileX + MISSILE_WIDTH < firstPipeRimBounds().getMaxX()) {
                activateMissiles();
            }
        }

        private void updateSecondPipeMissile() {
            if (!secondPipeMissileTriggered && isStandingOnSecondPipe()) {
                secondPipeMissileTriggered = true;
                secondPipeMissileActive = true;
                secondPipeMissileX = secondPipeRimBounds().getCenterX() - MISSILE_HEIGHT / 2;
                secondPipeMissileY = secondPipeRimBounds().getMinY() - MISSILE_WIDTH;
                
            }
            if (!secondPipeMissileActive) {
                return;
            }
            secondPipeMissileY -= SECOND_PIPE_MISSILE_SPEED;
            if (secondPipeMissileBounds().intersects(characterBounds())) {
                killPlayer("你被导弹淘汰！");
                return;
            }
            if (secondPipeMissileY + MISSILE_WIDTH < -TILE_SIZE) {
                secondPipeMissileActive = false;
            }
        }

        private boolean isStandingOnSecondPipe() {
            Rectangle2D character = characterBounds();
            Rectangle2D rim = secondPipeRimBounds();
            return horizontallyOverlaps(character, rim)
                    && Math.abs(character.getMaxY() - rim.getMinY()) <= 3;
        }

        private void updateFallingGroundTrap() {
            if (fallingGroundCollapsed) {
                return;
            }
            Rectangle2D character = characterBounds();
            int tile = (int) Math.floor(playerX / TILE_SIZE);
            if (onGround
                    && tile >= FALLING_GROUND_START_TILE
                    && tile <= FALLING_GROUND_END_TILE
                    && character.getMaxY() >= groundTop() - 2) {
                fallingGroundCollapsed = true;
                onGround = false;
                verticalVelocity = 0;
                pitRescueJumpAllowed = false;
               
            }
        }

        private void activateMissiles() {
            missilesActive = true;
            leftMissileX = firstPipeRimBounds().getMaxX();
            rightMissileX = secondPipeRimBounds().getMinX() - MISSILE_WIDTH;
        }

        private void resetPipeTrap() {
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                block.visible = false;
            }
            pipeTrapTriggered = false;
            missileCountdownFrames = 0;
            missilesActive = false;
        }

        private void updateCheckpoint() {
            if (!checkpointActivated && characterBounds().intersects(checkpointBounds())) {
                checkpointActivated = true;
                respawnX = CHECKPOINT_X + TILE_SIZE * 0.8;
                showStatus("检查点已记录", 120);
            }
        }

        private void updateFinish() {
            if (!finished && characterBounds().intersects(finishFlagBounds())) {
                finished = true;
                stopGame();
                repaint();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(GamePlaceholderFrame.this::completeLevel);
            }
        }

        private void resumeAfterDatabaseError() {
            finished = false;
            animationTimer.start();
            focusGame();
        }

        private void showStatus(String message, int frames) {
            statusMessage = message;
            bonusMessageFrames = frames;
        }

        private void respawnPlayer() {
            playerX = respawnX;
            playerY = groundTop() - CHARACTER_HEIGHT;
            verticalVelocity = 0;
            onGround = true;
            pitRescueJumpAvailable = true;
            pitRescueJumpAllowed = false;
            fallFailureDialogPending = false;
            dying = false;
            deathDelayFrames = 0;
            corpseVisible = false;
            corpseVelocity = 0;
            cloudSpikesVisible = false;
            grassSpikesVisible = false;
            openingLuckyBlock.triggered = false;
            goTrapVisible = false;
            goTrapFalling = false;
            goTrapLanded = false;
            if (keyTrapVisible) {
                keyCollected = false;
                keyTrapVisible = false;
            }
            resetPipeTrap();
            resetExtraHiddenBlocks();
            secondPipeMissileTriggered = false;
            secondPipeMissileActive = false;
            fallingGroundCollapsed = false;
            clearInputState();
        }

        private void resetExtraHiddenBlocks() {
            for (HiddenBlock block : extraHiddenBlocks) {
                block.visible = false;
            }
        }

        private void ensurePlayerPosition() {
            if (!playerInitialized && getHeight() > 0) {
                playerY = groundTop() - CHARACTER_HEIGHT;
                playerInitialized = true;
            }
        }

        private void ensureGroundSurfaceCache() {
            int currentGroundTop = groundTop();
            if (cachedGroundTop == currentGroundTop) {
                return;
            }
            cachedGroundTop = currentGroundTop;
            stableGroundSurfaces.clear();
            collapsibleGroundSurfaces.clear();
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                if (isPitTile(tile)) {
                    continue;
                }
                Rectangle2D surface = new Rectangle2D.Double(
                        tile * TILE_SIZE,
                        currentGroundTop,
                        TILE_SIZE,
                        TILE_SIZE
                );
                if (isCollapsibleGroundTile(tile)) {
                    collapsibleGroundSurfaces.add(surface);
                } else {
                    stableGroundSurfaces.add(surface);
                }
            }
        }

        private List<Rectangle2D> landingSurfaces() {
            ensureGroundSurfaceCache();
            List<Rectangle2D> surfaces = new ArrayList<>(
                    stableGroundSurfaces.size()
                            + collapsibleGroundSurfaces.size()
                            + floatingBlocks.size()
                            + pipeCeilingBlocks.size()
                            + extraHiddenBlocks.size()
                            + 5
            );
            surfaces.addAll(stableGroundSurfaces);
            if (!fallingGroundCollapsed) {
                surfaces.addAll(collapsibleGroundSurfaces);
            }
            for (MapBlock block : floatingBlocks) {
                surfaces.add(block.bounds());
            }
            if (goTrapVisible && !goTrapFalling) {
                surfaces.add(goTrapBounds());
            }
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                if (block.visible) {
                    surfaces.add(block.bounds());
                }
            }
            for (HiddenBlock block : extraHiddenBlocks) {
                if (block.visible) {
                    surfaces.add(block.bounds());
                }
            }
            surfaces.add(firstPipeBounds());
            surfaces.add(firstPipeRimBounds());
            surfaces.add(secondPipeBounds());
            surfaces.add(secondPipeRimBounds());
            return surfaces;
        }

        private List<Rectangle2D> solidObstacleBounds() {
            List<Rectangle2D> obstacles = new ArrayList<>();
            for (MapBlock block : floatingBlocks) {
                obstacles.add(block.bounds());
            }
            if (goTrapVisible && !goTrapFalling) {
                obstacles.add(goTrapBounds());
            }
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                if (block.visible) {
                    obstacles.add(block.bounds());
                }
            }
            for (HiddenBlock block : extraHiddenBlocks) {
                if (block.visible) {
                    obstacles.add(block.bounds());
                }
            }
            obstacles.add(firstPipeBounds());
            obstacles.add(firstPipeRimBounds());
            obstacles.add(secondPipeBounds());
            obstacles.add(secondPipeRimBounds());
            return obstacles;
        }

        private boolean hasSupport(Rectangle2D character) {
            Rectangle2D feet = new Rectangle2D.Double(
                    character.getMinX() + 5,
                    character.getMaxY() - 1,
                    character.getWidth() - 10,
                    5
            );
            for (Rectangle2D surface : landingSurfaces()) {
                if (feet.intersects(surface)) {
                    return true;
                }
            }
            return false;
        }

        private Rectangle2D characterBounds() {
            return characterBounds(playerX, playerY);
        }

        private Rectangle2D characterBounds(double centerX, double topY) {
            return new Rectangle2D.Double(
                    centerX - CHARACTER_WIDTH / 2.0,
                    topY,
                    CHARACTER_WIDTH,
                    CHARACTER_HEIGHT
            );
        }

        private Rectangle2D horizontalCollisionBounds(double centerX, double topY) {
            return new Rectangle2D.Double(
                    centerX - CHARACTER_WIDTH / 2.0 + 4,
                    topY + 6,
                    CHARACTER_WIDTH - 8,
                    CHARACTER_HEIGHT - 12
            );
        }

        private Rectangle2D checkpointBounds() {
            return new Rectangle2D.Double(
                    CHECKPOINT_X - 14,
                    groundTop() - 92,
                    28,
                    92
            );
        }

        private Rectangle2D keyBounds() {
            int size = TILE_SIZE - 6;
            return new Rectangle2D.Double(
                    KEY_X - size / 2.0,
                    groundTop() - KEY_Y_IN_TILES * TILE_SIZE,
                    size,
                    size
            );
        }

        private Rectangle2D cloudBounds() {
            return new Rectangle2D.Double(
                    GO_TRAP_RIGHT_X + TILE_SIZE * 1.45,
                    groundTop() - TILE_SIZE * (GO_TRAP_HEIGHT_IN_TILES + 4.35),
                    TILE_SIZE * 3.0,
                    TILE_SIZE * 2.0
            );
        }

        private Rectangle2D grassHazardBounds() {
            return new Rectangle2D.Double(
                    (PIT_END_TILE + 3.5) * TILE_SIZE,
                    groundTop() - TILE_SIZE * 0.55,
                    TILE_SIZE * 3.0,
                    TILE_SIZE * 0.55
            );
        }

        private Rectangle2D keyTrapLeftWallBounds() {
            return keyTrapWallBounds(TILE_SIZE * 18.1);
        }

        private Rectangle2D keyTrapRightWallBounds() {
            return keyTrapWallBounds(TILE_SIZE * 21.9);
        }

        private Rectangle2D keyTrapWallBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - TILE_SIZE * 4.45,
                    TILE_SIZE * 0.18,
                    TILE_SIZE * 1.45
            );
        }

        private Rectangle2D goTrapBounds() {
            return new Rectangle2D.Double(
                    GO_TRAP_LEFT_X,
                    goTrapY,
                    GO_TRAP_RIGHT_X - GO_TRAP_LEFT_X,
                    GO_TRAP_HEIGHT
            );
        }

        private void resetGoTrapPosition() {
            if (!goTrapVisible) {
                return;
            }
            goTrapY = groundTop() - GO_TRAP_HEIGHT_IN_TILES * TILE_SIZE;
            goTrapVelocity = 0;
            goTrapFalling = false;
            goTrapLanded = false;
        }

        private Rectangle2D firstPipeBounds() {
            return pipeBounds(FIRST_PIPE_X);
        }

        private Rectangle2D secondPipeBounds() {
            return pipeBounds(SECOND_PIPE_X);
        }

        private Rectangle2D pipeBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - PIPE_HEIGHT + PIPE_RIM_HEIGHT,
                    PIPE_WIDTH,
                    PIPE_HEIGHT - PIPE_RIM_HEIGHT
            );
        }

        private Rectangle2D firstPipeRimBounds() {
            return pipeRimBounds(FIRST_PIPE_X);
        }

        private Rectangle2D secondPipeRimBounds() {
            return pipeRimBounds(SECOND_PIPE_X);
        }

        private Rectangle2D pipeRimBounds(double x) {
            return new Rectangle2D.Double(
                    x - PIPE_RIM_OVERHANG,
                    groundTop() - PIPE_HEIGHT,
                    PIPE_WIDTH + PIPE_RIM_OVERHANG * 2,
                    PIPE_RIM_HEIGHT
            );
        }

        private Rectangle2D pipeCeilingBlockBounds(int index) {
            double left = firstPipeRimBounds().getMaxX();
            double width = (secondPipeRimBounds().getMinX() - left) / PIPE_CEILING_BLOCK_COUNT;
            return new Rectangle2D.Double(
                    left + index * width,
                    groundTop() - PIPE_HEIGHT,
                    width,
                    TILE_SIZE
            );
        }

        private Rectangle2D leftMissileBounds() {
            return missileBounds(leftMissileX);
        }

        private Rectangle2D rightMissileBounds() {
            return missileBounds(rightMissileX);
        }

        private Rectangle2D missileBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - CHARACTER_HEIGHT * 0.62,
                    MISSILE_WIDTH,
                    MISSILE_HEIGHT
            );
        }

        private Rectangle2D secondPipeMissileBounds() {
            return new Rectangle2D.Double(
                    secondPipeMissileX,
                    secondPipeMissileY,
                    MISSILE_HEIGHT,
                    MISSILE_WIDTH
            );
        }

        private Rectangle2D finishFlagBounds() {
            return new Rectangle2D.Double(FINISH_FLAG_X - 8, groundTop() - 124, 72, 124);
        }

        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        private boolean isPitTile(int tile) {
            return tile >= PIT_START_TILE && tile <= PIT_END_TILE;
        }

        private boolean isCollapsedGroundTile(int tile) {
            return fallingGroundCollapsed && isCollapsibleGroundTile(tile);
        }

        private boolean isCollapsibleGroundTile(int tile) {
            return tile >= FALLING_GROUND_START_TILE
                    && tile <= FALLING_GROUND_END_TILE;
        }

        private boolean isAbovePit(Rectangle2D character) {
            double pitLeft = PIT_START_TILE * TILE_SIZE;
            double pitRight = (PIT_END_TILE + 1) * TILE_SIZE;
            return character.getMaxX() > pitLeft && character.getMinX() < pitRight;
        }

        private int groundTop() {
            return getHeight() - TILE_SIZE * 2 - 34;
        }

        private int worldWidth() {
            return WORLD_TILE_COUNT * TILE_SIZE;
        }

        private double cameraX() {
            double target = playerX - getWidth() * 0.36;
            return clamp(target, 0, Math.max(0, worldWidth() - getWidth()));
        }

        private double clamp(double value, double minimum, double maximum) {
            return Math.max(minimum, Math.min(maximum, value));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            ensurePlayerPosition();
            ensureStaticLayer();
            Graphics2D g = (Graphics2D) graphics.create();
            configureGameGraphics(g);
            double camera = cameraX();
            if (staticLayer != null) {
                g.drawImage(staticLayer, (int) -Math.round(camera), 0, null);
            }
            g.translate(-camera, 0);

            paintCollapsibleGround(g);
            paintCloud(g);
            paintGrass(g);
            paintFloatingBlocks(g);
            paintGoTrap(g);
            paintKey(g);
            paintKeyTrap(g);
            paintCheckpoint(g);
            paintExtraHiddenBlocks(g);
            paintPipeCeilingBlocks(g);
            paintMissiles(g);
            paintSecondPipeMissile(g);
            paintCharacter(g);
            g.translate(camera, 0);
            paintCountdownOverlay(g);
            paintHint(g);
            paintStatus(g);
            g.dispose();
        }

        private void ensureStaticLayer() {
            int width = Math.max(worldWidth(), getWidth());
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            if (staticLayer != null
                    && staticLayerWidth == width
                    && staticLayerHeight == height) {
                return;
            }
            staticLayerWidth = width;
            staticLayerHeight = height;
            staticLayer = new BufferedImage(staticLayerWidth, staticLayerHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = staticLayer.createGraphics();
            configureGameGraphics(g);
            paintStableGround(g);
            paintPipes(g);
            paintFinishFlag(g);
            g.dispose();
        }

        private void configureGameGraphics(Graphics2D g) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setColor(AppTheme.INK);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }

        private void paintStableGround(Graphics2D g) {
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                if (isPitTile(tile) || isCollapsibleGroundTile(tile)) {
                    continue;
                }
                paintGroundTile(g, tile);
            }
        }

        private void paintCollapsibleGround(Graphics2D g) {
            if (fallingGroundCollapsed) {
                return;
            }
            for (int tile = FALLING_GROUND_START_TILE; tile <= FALLING_GROUND_END_TILE; tile++) {
                if (!isPitTile(tile)) {
                    paintGroundTile(g, tile);
                }
            }
        }

        private void paintGround(Graphics2D g) {
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                if (isPitTile(tile) || isCollapsedGroundTile(tile)) {
                    continue;
                }
                paintGroundTile(g, tile);
            }
        }

        private void paintGroundTile(Graphics2D g, int tile) {
            for (int row = 0; row < 2; row++) {
                paintImageOrTile(
                        g,
                        groundTile,
                        tile * TILE_SIZE,
                        groundTop() + row * TILE_SIZE,
                        TILE_SIZE,
                        TILE_SIZE
                );
            }
        }

        private void paintCloud(Graphics2D g) {
            Rectangle2D bounds = cloudBounds();
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            if (cloudSpikesVisible) {
                paintImageOrOutline(g, cloudSpikes, x, y, width, height, true);
            } else {
                paintImageOrOutline(g, cloud, x, y, width, height, true);
            }
        }

        private void paintGrass(Graphics2D g) {
            Rectangle2D hazardBounds = grassHazardBounds();
            int width = (int) Math.round(hazardBounds.getWidth());
            int height = TILE_SIZE;
            int x = (int) Math.round(hazardBounds.getX());
            int y = groundTop() - height;
            paintImageOrOutline(g, grass, x, y, width, height, false);
            if (grassSpikesVisible) {
                paintRedSpikeRow(g, x, groundTop(), width, 20, true);
            }
        }

        private void paintFloatingBlocks(Graphics2D g) {
            for (MapBlock block : floatingBlocks) {
                Rectangle2D bounds = block.bounds();
                int x = (int) Math.round(bounds.getX());
                int y = (int) Math.round(bounds.getY());
                if (block.lucky) {
                    if (block.triggered) {
                        g.setColor(new Color(235, 235, 235));
                        g.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        g.setColor(AppTheme.INK);
                        g.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                        drawCentered(g, "✓", x + TILE_SIZE / 2, y + TILE_SIZE / 2 + 10);
                    } else {
                        paintImageOrOutline(g, luckyBlock, x, y, TILE_SIZE, TILE_SIZE, false);
                    }
                } else {
                    paintBrick(g, x, y, TILE_SIZE, TILE_SIZE);
                }
            }
        }

        private void paintGoTrap(Graphics2D g) {
            if (!goTrapVisible) {
                return;
            }
            Rectangle2D bounds = goTrapBounds();
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            g.setColor(new Color(248, 248, 248));
            g.fillRect(x, y, width, height);
            g.setColor(AppTheme.INK);
            g.drawRect(x, y, width, height);
            g.setFont(new Font("SansSerif", Font.BOLD, 42));
            drawCentered(g, "GO!!!", x + width / 2, y + height / 2 + 15);
        }

        private void paintKeyTrap(Graphics2D g) {
            if (!keyTrapVisible) {
                return;
            }
            paintRedSpikeColumn(g, keyTrapLeftWallBounds(), true);
            paintRedSpikeColumn(g, keyTrapRightWallBounds(), false);
        }

        private void paintCheckpoint(Graphics2D g) {
            int x = (int) Math.round(CHECKPOINT_X);
            int top = groundTop() - 86;
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x, groundTop(), x, top + 18);
            g.drawRect(x - 18, groundTop() - 10, 36, 10);
            int[] diamondX = {x, x + 18, x, x - 18};
            int[] diamondY = {top, top + 18, top + 36, top + 18};
            if (checkpointActivated) {
                g.fillPolygon(diamondX, diamondY, 4);
            } else {
                g.drawPolygon(diamondX, diamondY, 4);
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString("存档点", x - 22, top - 10);
        }

        private void paintKey(Graphics2D g) {
            if (keyCollected) {
                return;
            }
            Rectangle2D bounds = keyBounds();
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int size = (int) Math.round(bounds.getWidth());
            paintImageOrOutline(g, key, x, y, size, size, false);
        }

        private void paintPipes(Graphics2D g) {
            paintPipe(g, firstPipeBounds(), firstPipeRimBounds());
            paintPipe(g, secondPipeBounds(), secondPipeRimBounds());
        }

        private void paintPipeCeilingBlocks(Graphics2D g) {
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                if (!block.visible) {
                    continue;
                }
                Rectangle2D bounds = block.bounds();
                int x = (int) Math.round(bounds.getX());
                int y = (int) Math.round(bounds.getY());
                int width = (int) Math.round(bounds.getWidth());
                int height = (int) Math.round(bounds.getHeight());
                paintBrick(g, x, y, width, height);
            }
        }

        private void paintExtraHiddenBlocks(Graphics2D g) {
            for (HiddenBlock block : extraHiddenBlocks) {
                if (!block.visible) {
                    continue;
                }
                Rectangle2D bounds = block.bounds();
                paintMetalBlock(
                        g,
                        (int) Math.round(bounds.getX()),
                        (int) Math.round(bounds.getY()),
                        (int) Math.round(bounds.getWidth()),
                        (int) Math.round(bounds.getHeight())
                );
            }
        }

        private void paintMissiles(Graphics2D g) {
            if (!missilesActive) {
                return;
            }
            paintMissile(g, leftMissileBounds(), true);
            paintMissile(g, rightMissileBounds(), false);
        }

        private void paintSecondPipeMissile(Graphics2D g) {
            if (!secondPipeMissileActive) {
                return;
            }
            paintVerticalMissile(g, secondPipeMissileBounds());
        }

        private void paintMissile(Graphics2D g, Rectangle2D bounds, boolean pointingRight) {
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int tipX = pointingRight ? x + width : x;
            int bodyLeft = pointingRight ? x : x + height / 2;
            int bodyRight = pointingRight ? x + width - height / 2 : x + width;
            int[] triangleX = pointingRight
                    ? new int[]{bodyRight, tipX, bodyRight}
                    : new int[]{bodyLeft, tipX, bodyLeft};
            int[] triangleY = {y, y + height / 2, y + height};
            g.setColor(Color.RED);
            g.fillRect(bodyLeft, y + 3, bodyRight - bodyLeft, height - 6);
            g.fillPolygon(triangleX, triangleY, 3);
            g.setColor(AppTheme.INK);
            g.drawRect(bodyLeft, y + 3, bodyRight - bodyLeft, height - 6);
            g.drawPolygon(triangleX, triangleY, 3);
        }

        private void paintVerticalMissile(Graphics2D g, Rectangle2D bounds) {
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int tipY = y;
            int bodyTop = y + width / 2;
            int bodyBottom = y + height;
            int[] triangleX = {x, x + width / 2, x + width};
            int[] triangleY = {bodyTop, tipY, bodyTop};
            g.setColor(Color.RED);
            g.fillRect(x + 3, bodyTop, width - 6, bodyBottom - bodyTop);
            g.fillPolygon(triangleX, triangleY, 3);
            g.setColor(AppTheme.INK);
            g.drawRect(x + 3, bodyTop, width - 6, bodyBottom - bodyTop);
            g.drawPolygon(triangleX, triangleY, 3);
        }

        private void paintCountdownOverlay(Graphics2D g) {
            if (missileCountdownFrames <= 0) {
                return;
            }
            g.setColor(new Color(0, 0, 0, 175));
            g.fillRect(0, 0, getWidth(), getHeight());
            int seconds = Math.max(1, (missileCountdownFrames + 59) / 60);
            g.setColor(Color.RED);
            g.setFont(new Font("SansSerif", Font.BOLD, 92));
            drawCentered(g, String.valueOf(seconds), getWidth() / 2, getHeight() / 2 + 30);
            g.setColor(AppTheme.INK);
        }

        private void paintPipe(Graphics2D g, Rectangle2D bodyBounds, Rectangle2D rimBounds) {
            int x = (int) Math.round(bodyBounds.getX());
            int y = (int) Math.round(bodyBounds.getY());
            int width = (int) Math.round(bodyBounds.getWidth());
            int height = (int) Math.round(bodyBounds.getHeight());
            int detailX = x + width - 20;
            int detailTop = y + 22;
            g.drawRect(x, y, width, height);
            g.draw(rimBounds);
            g.drawLine(detailX, detailTop, detailX, detailTop + 36);
        }

        private void paintFinishFlag(Graphics2D g) {
            GameAssets.drawFlag(g, (int) Math.round(FINISH_FLAG_X), groundTop(), 124);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString("终点", (int) Math.round(FINISH_FLAG_X) - 12, groundTop() - 136);
        }

        private void paintCharacter(Graphics2D g) {
            if (dying) {
                if (corpseVisible) {
                    GameAssets.drawDeadCharacter(
                            g,
                            (int) Math.round(playerX),
                            (int) Math.round(corpseY + CHARACTER_HEIGHT),
                            CORPSE_HEIGHT
                    );
                }
                return;
            }
            GameAssets.drawCharacter(
                    g,
                    (int) Math.round(playerX),
                    (int) Math.round(playerY + CHARACTER_HEIGHT),
                    !onGround,
                    moveLeft || moveRight,
                    CHARACTER_HEIGHT
            );
        }

        private void paintHint(Graphics2D g) {
            g.setColor(AppTheme.MUTED);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g.drawString("A / D 左右移动    空格或 W 跳跃", 30, getHeight() - 14);
            g.setColor(AppTheme.INK);
        }

        private void paintStatus(Graphics2D g) {
            if (bonusMessageFrames <= 0) {
                return;
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            drawCentered(g, statusMessage, getWidth() / 2, 50);
        }

        private void paintImageOrTile(Graphics2D g, BufferedImage image, int x, int y, int width, int height) {
            if (image != null) {
                g.drawImage(getScaledImage(image, width, height), x, y, null);
            } else {
                paintBrick(g, x, y, width, height);
            }
        }

        private void paintImageOrOutline(
                Graphics2D g,
                BufferedImage image,
                int x,
                int y,
                int width,
                int height,
                boolean rounded
        ) {
            if (image != null) {
                g.drawImage(getScaledImage(image, width, height), x, y, null);
            } else if (rounded) {
                g.drawRoundRect(x, y, width, height, height / 2, height / 2);
            } else {
                g.drawRect(x, y, width, height);
            }
        }

        private BufferedImage getScaledImage(BufferedImage source, int width, int height) {
            if (source == null || width <= 0 || height <= 0) {
                return source;
            }
            long sizeKey = ((long) width << 32) ^ (height & 0xffffffffL);
            Map<Long, BufferedImage> cachedSizes = scaledImageCache.computeIfAbsent(
                    source,
                    ignored -> new HashMap<>()
            );
            BufferedImage cached = cachedSizes.get(sizeKey);
            if (cached != null) {
                return cached;
            }
            BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D scaledGraphics = scaled.createGraphics();
            scaledGraphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );
            scaledGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            scaledGraphics.drawImage(source, 0, 0, width, height, null);
            scaledGraphics.dispose();
            cachedSizes.put(sizeKey, scaled);
            return scaled;
        }

        private void paintBrick(Graphics2D g, int x, int y, int width, int height) {
            g.drawRect(x, y, width, height);
            g.drawLine(x, y + height / 2, x + width, y + height / 2);
            g.drawLine(x + width / 2, y, x + width / 2, y + height / 2);
            g.drawLine(x + width / 4, y + height / 2, x + width / 4, y + height);
            g.drawLine(x + width * 3 / 4, y + height / 2, x + width * 3 / 4, y + height);
        }

        private void paintMetalBlock(Graphics2D g, int x, int y, int width, int height) {
            g.setColor(new Color(220, 216, 218));
            g.fillRect(x, y, width, height);
            g.setColor(AppTheme.INK);
            g.drawRect(x, y, width, height);
            int dotSize = Math.max(4, Math.min(width, height) / 10);
            g.fillOval(x + 8, y + 8, dotSize, dotSize);
            g.fillOval(x + width - 8 - dotSize, y + 8, dotSize, dotSize);
            g.fillOval(x + 8, y + height - 8 - dotSize, dotSize, dotSize);
            g.fillOval(x + width - 8 - dotSize, y + height - 8 - dotSize, dotSize, dotSize);
        }

        private void paintRedSpikesAround(Graphics2D g, Rectangle2D bounds, int spikeSize) {
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            paintRedSpikeRow(g, x, y, width, spikeSize, false);
            paintRedSpikeRow(g, x, y + height, width, spikeSize, true);
            paintRedSpikeColumn(
                    g,
                    new Rectangle2D.Double(x - spikeSize, y, spikeSize, height),
                    false
            );
            paintRedSpikeColumn(
                    g,
                    new Rectangle2D.Double(x + width, y, spikeSize, height),
                    true
            );
        }

        private void paintRedSpikeRow(
                Graphics2D g,
                int left,
                int baseline,
                int width,
                int spikeSize,
                boolean pointingUp
        ) {
            g.setColor(Color.RED);
            for (int x = left; x < left + width; x += spikeSize) {
                int right = Math.min(x + spikeSize, left + width);
                int tipY = pointingUp ? baseline - spikeSize : baseline + spikeSize;
                g.fillPolygon(
                        new int[]{x, right, (x + right) / 2},
                        new int[]{baseline, baseline, tipY},
                        3
                );
            }
            g.setColor(AppTheme.INK);
        }

        private void paintRedSpikeColumn(Graphics2D g, Rectangle2D bounds, boolean pointingRight) {
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int spikeSize = 16;
            g.setColor(Color.RED);
            for (int top = y; top < y + height; top += spikeSize) {
                int bottom = Math.min(top + spikeSize, y + height);
                int tipX = pointingRight ? x + width + spikeSize : x - spikeSize;
                int baseX = pointingRight ? x + width : x;
                g.fillPolygon(
                        new int[]{baseX, baseX, tipX},
                        new int[]{top, bottom, (top + bottom) / 2},
                        3
                );
            }
            g.setColor(AppTheme.INK);
        }

        private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, centerX - textWidth / 2, baselineY);
        }

        private BufferedImage loadLevelAsset(String filename) {
            try (InputStream stream = GamePlaceholderFrame.class.getResourceAsStream("/assets/" + filename)) {
                if (stream != null) {
                    return ImageIO.read(stream);
                }
            } catch (IOException ignored) {
            }
            File file = new File("assets", filename);
            if (file.isFile()) {
                try {
                    return ImageIO.read(file);
                } catch (IOException ignored) {
                }
            }
            return null;
        }

        private final class MapBlock {
            private final double x;
            private final double heightInTiles;
            private final boolean lucky;
            private boolean triggered;

            private MapBlock(double x, double heightInTiles, boolean lucky) {
                this.x = x;
                this.heightInTiles = heightInTiles;
                this.lucky = lucky;
            }

            private Rectangle2D bounds() {
                return new Rectangle2D.Double(
                        x,
                        groundTop() - heightInTiles * TILE_SIZE,
                        TILE_SIZE,
                        TILE_SIZE
                );
            }
        }

        private final class PipeCeilingBlock {
            private final int index;
            private boolean visible;

            private PipeCeilingBlock(int index) {
                this.index = index;
            }

            private Rectangle2D bounds() {
                return pipeCeilingBlockBounds(index);
            }
        }

        private final class HiddenBlock {
            private final double x;
            private final double heightInTiles;
            private boolean visible;

            private HiddenBlock(double x, double heightInTiles) {
                this.x = x;
                this.heightInTiles = heightInTiles;
            }

            private Rectangle2D bounds() {
                return new Rectangle2D.Double(
                        x,
                        groundTop() - heightInTiles * TILE_SIZE,
                        TILE_SIZE,
                        TILE_SIZE
                );
            }
        }
    }
}
