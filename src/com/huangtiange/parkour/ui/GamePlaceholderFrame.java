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

/**
 * 功能：第一关跑酷窗口。
 * 实现方式：组织第一关界面、暂停/通关/失败流程和返回关卡选择的回调。
 */
public class GamePlaceholderFrame extends JFrame {
    private static final int LEVEL = 1;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelOneGamePanel gamePanel = new LevelOneGamePanel();
    private boolean returned;

    /**
     * 功能：执行 GamePlaceholderFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public GamePlaceholderFrame(User user, int level, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `level != LEVEL` 成立后进入代码块。
        if (level != LEVEL) {
            throw new IllegalArgumentException("当前占位窗口仅用于第 1 关。");
        }
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第1关");
        setSize(new Dimension(1180, 760));
        setMinimumSize(new Dimension(1000, 680));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            /**
             * 功能：窗口打开后的处理。
             * 实现方式：在窗口显示后启动游戏或请求面板焦点。
             */
            public void windowOpened(WindowEvent event) {
                gamePanel.startGame();
            }

            @Override
            /**
             * 功能：窗口关闭前的处理。
             * 实现方式：停止游戏并返回关卡选择页，避免计时器继续运行。
             */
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

    /**
     * 功能：处理暂停操作。
     * 实现方式：暂停面板更新并弹出继续或退出关卡的选择框。
     */
    private void pauseGame() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `gamePanel.isFinished()` 成立后进入代码块。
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
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `choice == 1` 成立后进入代码块。
        if (choice == 1) {
            returnToLevelSelection();
        } else {
            // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
            gamePanel.setPaused(false);
            gamePanel.focusGame();
        }
    }

    /**
     * 功能：保存通关进度。
     * 实现方式：用 GREATEST 更新完成关卡和解锁关卡，避免重复挑战旧关卡导致进度倒退。
     */
    private void completeLevel() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `returned` 成立后进入代码块。
        if (returned) {
            return;
        }
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            progressDao.completeLevel(user.getId(), LEVEL);
        } catch (SQLException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException exception` 后执行错误提示、回滚或兜底处理。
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

    /**
     * 功能：处理掉落失败。
     * 实现方式：在人物跌出画面后弹出失败选择框。
     */
    private void failAfterFall() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `returned` 成立后进入代码块。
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
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `choice == 0` 成立后进入代码块。
        if (choice == 0) {
            gamePanel.restartAfterFallFailure();
        } else {
            // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
            returnToLevelSelection();
        }
    }

    /**
     * 功能：返回关卡选择页。
     * 实现方式：停止当前游戏窗口、释放窗口并执行回调显示主页。
     */
    private void returnToLevelSelection() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `returned` 成立后进入代码块。
        if (returned) {
            return;
        }
        returned = true;
        gamePanel.stopGame();
        dispose();
        returnCallback.run();
    }

    /**
     * 功能：第一关核心游戏面板。
     * 实现方式：用键盘状态、Swing Timer、矩形碰撞和 Graphics2D 绘制实现跑酷关卡。
     */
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

        /**
         * 功能：执行 LevelOneGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelOneGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            initializeFloatingBlocks();
            initializePipeCeilingBlocks();
            initializeExtraHiddenBlocks();
            installKeyboardControls();
            addFocusListener(new FocusAdapter() {
                @Override
                /**
                 * 功能：焦点丢失后的处理。
                 * 实现方式：清空输入状态，避免窗口失焦后角色继续移动。
                 */
                public void focusLost(FocusEvent event) {
                    clearInputState();
                }
            });
            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
        }

        /**
         * 功能：开始或继续游戏。
         * 实现方式：清空输入状态，启动 Swing Timer，并请求键盘焦点。
         */
        void startGame() {
            ensurePlayerPosition();
            clearInputState();
            animationTimer.start();
            focusGame();
        }

        /**
         * 功能：停止游戏。
         * 实现方式：清空输入状态并停止所有相关 Timer。
         */
        void stopGame() {
            clearInputState();
            animationTimer.stop();
        }

        /**
         * 功能：请求游戏面板焦点。
         * 实现方式：通过 SwingUtilities.invokeLater 延迟调用 requestFocusInWindow。
         */
        void focusGame() {
            SwingUtilities.invokeLater(this::requestFocusInWindow);
        }

        /**
         * 功能：切换静音状态。
         * 实现方式：把当前静音布尔值取反并同步通知音频模块。
         */
        void toggleMuted() {
            AppSoundSettings.toggleMuted();
        }

        /**
         * 功能：返回静音状态。
         * 实现方式：读取 AppSoundSettings 中保存的全局静音布尔值。
         */
        boolean isMuted() {
            return AppSoundSettings.isMuted();
        }

        /**
         * 功能：返回关卡结束状态。
         * 实现方式：读取 finished 标志，供暂停和窗口关闭逻辑判断。
         */
        boolean isFinished() {
            return finished;
        }

        /**
         * 功能：设置暂停状态。
         * 实现方式：保存 paused 标志，暂停时清空输入，避免按键状态卡住。
         */
        void setPaused(boolean paused) {
            this.paused = paused;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused` 成立后进入代码块。
            if (paused) {
                clearInputState();
            }
        }

        /**
         * 功能：执行 initializeFloatingBlocks 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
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

        /**
         * 功能：执行 initializePipeCeilingBlocks 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private void initializePipeCeilingBlocks() {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < PIPE_CEILING_BLOCK_COUNT; ...` 的循环规则逐次执行代码块。
            for (int index = 0; index < PIPE_CEILING_BLOCK_COUNT; index++) {
                pipeCeilingBlocks.add(new PipeCeilingBlock(index));
            }
        }

        /**
         * 功能：执行 initializeExtraHiddenBlocks 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private void initializeExtraHiddenBlocks() {
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 11.3, OPENING_LUCKY_BLOCK_HEIGHT_IN_TILES));
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 33.1, PIPE_HEIGHT / TILE_SIZE + 2.5));
            extraHiddenBlocks.add(new HiddenBlock(TILE_SIZE * 34.4, PIPE_HEIGHT / TILE_SIZE + 2.5));
        }

        /**
         * 功能：执行 addBrickBlock 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private void addBrickBlock(double tileX, double heightInTiles) {
            floatingBlocks.add(new MapBlock(tileX * TILE_SIZE, heightInTiles, false));
        }

        /**
         * 功能：执行 addLuckyBlock 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private MapBlock addLuckyBlock(double tileX, double heightInTiles) {
            MapBlock block = new MapBlock(tileX * TILE_SIZE, heightInTiles, true);
            floatingBlocks.add(block);
            return block;
        }

        /**
         * 功能：安装键盘控制。
         * 实现方式：用 InputMap/ActionMap 把 A、D、空格、W 映射为移动和跳跃状态。
         */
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
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused` 成立后进入代码块。
                    if (!paused) {
                        moveLeft = true;
                    }
                }
            });
            getActionMap().put("stopLeft", new AbstractAction() {
                @Override
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    moveLeft = false;
                }
            });
            getActionMap().put("moveRight", new AbstractAction() {
                @Override
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused` 成立后进入代码块。
                    if (!paused) {
                        moveRight = true;
                    }
                }
            });
            getActionMap().put("stopRight", new AbstractAction() {
                @Override
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    moveRight = false;
                }
            });
            getActionMap().put("jump", new AbstractAction() {
                @Override
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused && !finished && !jumpKeyDown` 成立后进入代码块。
                    if (!paused && !finished && !jumpKeyDown) {
                        // 功能：根据条件选择是否执行该分支；实现方式：判断 `onGround` 成立后进入代码块。
                        if (onGround) {
                            jump();
                        } else if (pitRescueJumpAllowed && pitRescueJumpAvailable) {
                            // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `pitRescueJumpAllowed && pitRescueJumpAvailable` 是否成立。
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
                /**
                 * 功能：处理按钮或按键动作。
                 * 实现方式：根据绑定的 Action 修改状态变量或执行对应业务逻辑。
                 */
                public void actionPerformed(ActionEvent event) {
                    jumpKeyDown = false;
                }
            });
        }

        /**
         * 功能：执行跳跃动作。
         * 实现方式：设置离地状态、竖直初速度并播放跳跃音效。
         */
        private void jump() {
            onGround = false;
            pitRescueJumpAllowed = false;
            verticalVelocity = JUMP_VELOCITY;
            AppAudio.playEffect(AppAudio.Effect.JUMP);
        }

        /**
         * 功能：清空所有输入状态。
         * 实现方式：同时复位移动和跳跃/拖动相关状态。
         */
        private void clearInputState() {
            moveLeft = false;
            moveRight = false;
            jumpKeyDown = false;
        }

        /**
         * 功能：更新一帧游戏状态。
         * 实现方式：由 Swing Timer 调用，依次处理移动、碰撞、陷阱、通关和重绘。
         */
        private void updateGame() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused || finished` 成立后进入代码块。
            if (paused || finished) {
                return;
            }
            ensurePlayerPosition();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `dying` 成立后进入代码块。
            if (dying) {
                updateCorpseFall();
                deathDelayFrames--;
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `deathDelayFrames <= 0` 成立后进入代码块。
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `bonusMessageFrames > 0` 成立后进入代码块。
            if (bonusMessageFrames > 0) {
                bonusMessageFrames--;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `playerY > getHeight() + TILE_SIZE` 成立后进入代码块。
            if (playerY > getHeight() + TILE_SIZE) {
                scheduleFallFailure();
            }
            repaint();
        }

        /**
         * 功能：更新横向移动。
         * 实现方式：根据左右按键状态计算下一位置，并用矩形碰撞阻挡穿墙。
         */
        private void updateHorizontalMovement() {
            double movement = 0;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveLeft` 成立后进入代码块。
            if (moveLeft) {
                movement -= CHARACTER_SPEED;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveRight` 成立后进入代码块。
            if (moveRight) {
                movement += CHARACTER_SPEED;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement == 0` 成立后进入代码块。
            if (movement == 0) {
                return;
            }

            double nextX = clamp(playerX + movement, CHARACTER_WIDTH / 2.0, worldWidth() - CHARACTER_WIDTH / 2.0);
            Rectangle2D nextBounds = horizontalCollisionBounds(nextX, playerY);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D bounds : solidObstacleBounds()` 的循环规则逐次执行代码块。
            for (Rectangle2D bounds : solidObstacleBounds()) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!nextBounds.intersects(bounds)` 成立后进入代码块。
                if (!nextBounds.intersects(bounds)) {
                    continue;
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement > 0` 成立后进入代码块。
                if (movement > 0) {
                    nextX = bounds.getMinX() - CHARACTER_WIDTH / 2.0;
                } else {
                    // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                    nextX = bounds.getMaxX() + CHARACTER_WIDTH / 2.0;
                }
                nextBounds = horizontalCollisionBounds(nextX, playerY);
            }
            playerX = nextX;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `onGround && !hasSupport(characterBounds())` 成立后进入代码块。
            if (onGround && !hasSupport(characterBounds())) {
                onGround = false;
                verticalVelocity = 0;
                pitRescueJumpAllowed = pitRescueJumpAvailable && isAbovePit(characterBounds());
            }
        }

        /**
         * 功能：更新竖直运动。
         * 实现方式：根据重力和竖直速度计算跳跃/下落，并处理顶砖和落地。
         */
        private void updateVerticalMovement() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `onGround` 成立后进入代码块。
            if (onGround) {
                return;
            }

            Rectangle2D previousBounds = characterBounds();
            verticalVelocity += GRAVITY;
            double nextY = playerY + verticalVelocity;
            Rectangle2D nextBounds = characterBounds(playerX, nextY);

            // 功能：根据条件选择是否执行该分支；实现方式：判断 `verticalVelocity < 0` 成立后进入代码块。
            if (verticalVelocity < 0) {
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `MapBlock block : floatingBlocks` 的循环规则逐次执行代码块。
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
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `goTrapVisible && !goTrapFalling` 成立后进入代码块。
                if (goTrapVisible && !goTrapFalling) {
                    Rectangle2D bounds = goTrapBounds();
                    if (horizontallyOverlaps(nextBounds, bounds)
                            && previousBounds.getMinY() >= bounds.getMaxY()
                            && nextBounds.getMinY() <= bounds.getMaxY()) {
                        nextY = bounds.getMaxY();
                        verticalVelocity = 0;
                    }
                }
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock block : pipeCeilingBlocks` 的循环规则逐次执行代码块。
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
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `HiddenBlock block : extraHiddenBlocks` 的循环规则逐次执行代码块。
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
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                double landingY = Double.POSITIVE_INFINITY;
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D surface : landingSurfaces()` 的循环规则逐次执行代码块。
                for (Rectangle2D surface : landingSurfaces()) {
                    if (horizontallyOverlaps(nextBounds, surface)
                            && previousBounds.getMaxY() <= surface.getMinY()
                            && nextBounds.getMaxY() >= surface.getMinY()) {
                        landingY = Math.min(landingY, surface.getMinY() - CHARACTER_HEIGHT);
                    }
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `landingY != Double.POSITIVE_INFINITY` 成立后进入代码块。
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

        /**
         * 功能：更新掉落陷阱。
         * 实现方式：检测玩家触发范围，让陷阱加速下落并检查是否撞到角色。
         */
        private void updateGoTrap() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!goTrapVisible` 成立后进入代码块。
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!goTrapFalling` 成立后进入代码块。
            if (!goTrapFalling) {
                return;
            }
            goTrapVelocity += GO_TRAP_FALL_ACCELERATION;
            goTrapY = Math.min(goTrapY + goTrapVelocity, groundTop() - GO_TRAP_HEIGHT);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `goTrapBounds().intersects(characterBounds())` 成立后进入代码块。
            if (goTrapBounds().intersects(characterBounds())) {
                killPlayer("你被淘汰！");
                return;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `goTrapY >= groundTop() - GO_TRAP_HEIGHT` 成立后进入代码块。
            if (goTrapY >= groundTop() - GO_TRAP_HEIGHT) {
                goTrapFalling = false;
                goTrapLanded = true;
            }
        }

        /**
         * 功能：触发幸运方块。
         * 实现方式：标记方块已触发，按方块类型激活陷阱并显示提示。
         */
        private void triggerLuckyBlock(MapBlock block) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!block.lucky || block.triggered` 成立后进入代码块。
            if (!block.lucky || block.triggered) {
                return;
            }
            block.triggered = true;
            
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `block == openingLuckyBlock` 成立后进入代码块

            if (block == openingLuckyBlock) {
                activateGoTrap();
            }
            showStatus("金币 +1", 90);
            AppAudio.playEffect(AppAudio.Effect.COIN);
        }

        /**
         * 功能：激活掉落陷阱。
         * 实现方式：显示陷阱并重置其初始位置。
         */
        private void activateGoTrap() {
            goTrapVisible = true;
            resetGoTrapPosition();
        }

        /**
         * 功能：更新钥匙拾取。
         * 实现方式：用角色碰撞框和钥匙区域相交判断是否拾取并触发陷阱。
         */
        private void updateKey() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!keyCollected && characterBounds().intersects(key...` 成立后进入代码块。
            if (!keyCollected && characterBounds().intersects(keyBounds())) {
                keyCollected = true;
                keyTrapVisible = true;
                showStatus("好奇心害死猫", 110);
            }
        }

        /**
         * 功能：更新环境陷阱。
         * 实现方式：检测云朵、草地、钥匙墙等区域与人物碰撞并触发死亡。
         */
        private void updateEnvironmentalHazards() {
            Rectangle2D character = characterBounds();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!cloudSpikesVisible && character.intersects(cloud...` 成立后进入代码块。
            if (!cloudSpikesVisible && character.intersects(cloudBounds())) {
                cloudSpikesVisible = true;
                killPlayer("你被淘汰！");
                return;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!grassSpikesVisible && character.intersects(grass...` 成立后进入代码块。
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

        /**
         * 功能：处理玩家被淘汰。
         * 实现方式：设置死亡状态、尸体动画参数、提示文字并清空输入。
         */
        private void killPlayer(String message) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `dying || finished` 成立后进入代码块。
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

        /**
         * 功能：安排掉落失败流程。
         * 实现方式：停止游戏计时器，播放死亡音效，并延迟弹出失败对话框。
         */
        private void scheduleFallFailure() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `fallFailureDialogPending || dying || finished` 成立后进入代码块。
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

        /**
         * 功能：从掉落失败重新开始。
         * 实现方式：清理失败标志并把人物恢复到复活点。
         */
        private void restartAfterFallFailure() {
            respawnPlayer();
            animationTimer.start();
            focusGame();
            repaint();
        }

        /**
         * 功能：更新尸体下落动画。
         * 实现方式：按重力增加尸体速度和位置，形成死亡后的下落效果。
         */
        private void updateCorpseFall() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!corpseVisible` 成立后进入代码块。
            if (!corpseVisible) {
                return;
            }
            corpseVelocity += CORPSE_GRAVITY;
            double nextCorpseY = corpseY + corpseVelocity;
            int corpseTile = (int) Math.floor(playerX / TILE_SIZE);
            boolean hasGroundBelow = !isPitTile(corpseTile) && !isCollapsedGroundTile(corpseTile);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `hasGroundBelow && nextCorpseY + CHARACTER_HEIGHT ...` 成立后进入代码块。
            if (hasGroundBelow && nextCorpseY + CHARACTER_HEIGHT >= groundTop()) {
                corpseY = groundTop() - CHARACTER_HEIGHT;
                corpseVelocity = 0;
                return;
            }
            corpseY = nextCorpseY;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `corpseY > getHeight() + TILE_SIZE` 成立后进入代码块。
            if (corpseY > getHeight() + TILE_SIZE) {
                corpseVisible = false;
            }
        }

        /**
         * 功能：显示管道隐藏方块。
         * 实现方式：标记隐藏方块为可见，并在全部显示后启动导弹陷阱倒计时。
         */
        private void revealPipeCeilingBlock(PipeCeilingBlock block) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.visible` 成立后进入代码块。
            if (block.visible) {
                return;
            }
            block.visible = true;
            boolean allVisible = true;
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock candidate : pipeCeilingBlocks` 的循环规则逐次执行代码块。
            for (PipeCeilingBlock candidate : pipeCeilingBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!candidate.visible` 成立后进入代码块。
                if (!candidate.visible) {
                    allVisible = false;
                    break;
                }
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `allVisible && !pipeTrapTriggered` 成立后进入代码块。
            if (allVisible && !pipeTrapTriggered) {
                pipeTrapTriggered = true;
                missileCountdownFrames = MISSILE_COUNTDOWN_FRAMES;
                showStatus("管道陷阱已启动", 90);
            }
        }

        /**
         * 功能：更新管道导弹陷阱。
         * 实现方式：处理导弹倒计时、水平移动、碰撞检测和循环发射。
         */
        private void updatePipeTrap() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `missileCountdownFrames > 0` 成立后进入代码块。
            if (missileCountdownFrames > 0) {
                missileCountdownFrames--;
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `missileCountdownFrames == 0` 成立后进入代码块。
                if (missileCountdownFrames == 0) {
                    activateMissiles();
                }
                return;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!missilesActive` 成立后进入代码块。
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

        /**
         * 功能：更新第二管道导弹。
         * 实现方式：玩家站上第二管道后发射竖直导弹并检测碰撞。
         */
        private void updateSecondPipeMissile() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!secondPipeMissileTriggered && isStandingOnSecond...` 成立后进入代码块。
            if (!secondPipeMissileTriggered && isStandingOnSecondPipe()) {
                secondPipeMissileTriggered = true;
                secondPipeMissileActive = true;
                secondPipeMissileX = secondPipeRimBounds().getCenterX() - MISSILE_HEIGHT / 2;
                secondPipeMissileY = secondPipeRimBounds().getMinY() - MISSILE_WIDTH;
                
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!secondPipeMissileActive` 成立后进入代码块。
            if (!secondPipeMissileActive) {
                return;
            }
            secondPipeMissileY -= SECOND_PIPE_MISSILE_SPEED;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `secondPipeMissileBounds().intersects(characterBou...` 成立后进入代码块。
            if (secondPipeMissileBounds().intersects(characterBounds())) {
                killPlayer("你被导弹淘汰！");
                return;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `secondPipeMissileY + MISSILE_WIDTH < -TILE_SIZE` 成立后进入代码块。
            if (secondPipeMissileY + MISSILE_WIDTH < -TILE_SIZE) {
                secondPipeMissileActive = false;
            }
        }

        /**
         * 功能：判断是否站在第二根管道。
         * 实现方式：比较人物脚底和管道顶面位置并判断水平重叠。
         */
        private boolean isStandingOnSecondPipe() {
            Rectangle2D character = characterBounds();
            Rectangle2D rim = secondPipeRimBounds();
            return horizontallyOverlaps(character, rim)
                    && Math.abs(character.getMaxY() - rim.getMinY()) <= 3;
        }

        /**
         * 功能：更新塌陷地面陷阱。
         * 实现方式：根据玩家所在瓦片和站立状态触发地面塌陷。
         */
        private void updateFallingGroundTrap() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `fallingGroundCollapsed` 成立后进入代码块。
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

        /**
         * 功能：激活水平导弹。
         * 实现方式：初始化左右导弹的位置并设置导弹活动状态。
         */
        private void activateMissiles() {
            missilesActive = true;
            leftMissileX = firstPipeRimBounds().getMaxX();
            rightMissileX = secondPipeRimBounds().getMinX() - MISSILE_WIDTH;
        }

        /**
         * 功能：重置管道陷阱。
         * 实现方式：隐藏管道方块、清空倒计时并关闭导弹活动状态。
         */
        private void resetPipeTrap() {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock block : pipeCeilingBlocks` 的循环规则逐次执行代码块。
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                block.visible = false;
            }
            pipeTrapTriggered = false;
            missileCountdownFrames = 0;
            missilesActive = false;
        }

        /**
         * 功能：更新检查点。
         * 实现方式：检测角色是否碰到检查点并记录新的复活坐标。
         */
        private void updateCheckpoint() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!checkpointActivated && characterBounds().interse...` 成立后进入代码块。
            if (!checkpointActivated && characterBounds().intersects(checkpointBounds())) {
                checkpointActivated = true;
                respawnX = CHECKPOINT_X + TILE_SIZE * 0.8;
                showStatus("检查点已记录", 120);
            }
        }

        /**
         * 功能：检测通关终点。
         * 实现方式：角色碰到旗帜区域后停止游戏、播放成功音效并延迟保存进度。
         */
        private void updateFinish() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!finished && characterBounds().intersects(finishF...` 成立后进入代码块。
            if (!finished && characterBounds().intersects(finishFlagBounds())) {
                finished = true;
                stopGame();
                repaint();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(GamePlaceholderFrame.this::completeLevel);
            }
        }

        /**
         * 功能：数据库保存失败后恢复游戏。
         * 实现方式：取消完成状态，重新启动计时器并把焦点交回游戏面板。
         */
        private void resumeAfterDatabaseError() {
            finished = false;
            animationTimer.start();
            focusGame();
        }

        /**
         * 功能：显示临时状态提示。
         * 实现方式：保存提示文字和持续帧数，供绘制阶段展示。
         */
        private void showStatus(String message, int frames) {
            statusMessage = message;
            bonusMessageFrames = frames;
        }

        /**
         * 功能：复活玩家。
         * 实现方式：恢复人物位置、速度、输入状态和各类陷阱初始状态。
         */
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `keyTrapVisible` 成立后进入代码块。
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

        /**
         * 功能：重置额外隐藏方块。
         * 实现方式：遍历隐藏方块并重新设为不可见。
         */
        private void resetExtraHiddenBlocks() {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `HiddenBlock block : extraHiddenBlocks` 的循环规则逐次执行代码块。
            for (HiddenBlock block : extraHiddenBlocks) {
                block.visible = false;
            }
        }

        /**
         * 功能：确保玩家初始位置有效。
         * 实现方式：在面板尺寸可用后设置人物默认坐标。
         */
        private void ensurePlayerPosition() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!playerInitialized && getHeight() > 0` 成立后进入代码块。
            if (!playerInitialized && getHeight() > 0) {
                playerY = groundTop() - CHARACTER_HEIGHT;
                playerInitialized = true;
            }
        }

        /**
         * 功能：构建地面表面缓存。
         * 实现方式：根据地形、坑洞、管道和可见方块生成可落脚区域列表。
         */
        private void ensureGroundSurfaceCache() {
            int currentGroundTop = groundTop();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `cachedGroundTop == currentGroundTop` 成立后进入代码块。
            if (cachedGroundTop == currentGroundTop) {
                return;
            }
            cachedGroundTop = currentGroundTop;
            stableGroundSurfaces.clear();
            collapsibleGroundSurfaces.clear();
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int tile = 0; tile < WORLD_TILE_COUNT; tile++` 的循环规则逐次执行代码块。
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `isPitTile(tile)` 成立后进入代码块。
                if (isPitTile(tile)) {
                    continue;
                }
                Rectangle2D surface = new Rectangle2D.Double(
                        tile * TILE_SIZE,
                        currentGroundTop,
                        TILE_SIZE,
                        TILE_SIZE
                );
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `isCollapsibleGroundTile(tile)` 成立后进入代码块。
                if (isCollapsibleGroundTile(tile)) {
                    collapsibleGroundSurfaces.add(surface);
                } else {
                    // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                    stableGroundSurfaces.add(surface);
                }
            }
        }

        /**
         * 功能：获取可落脚表面。
         * 实现方式：返回地面、平台、管道等矩形列表，供落地判断使用。
         */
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!fallingGroundCollapsed` 成立后进入代码块。
            if (!fallingGroundCollapsed) {
                surfaces.addAll(collapsibleGroundSurfaces);
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `MapBlock block : floatingBlocks` 的循环规则逐次执行代码块。
            for (MapBlock block : floatingBlocks) {
                surfaces.add(block.bounds());
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `goTrapVisible && !goTrapFalling` 成立后进入代码块。
            if (goTrapVisible && !goTrapFalling) {
                surfaces.add(goTrapBounds());
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock block : pipeCeilingBlocks` 的循环规则逐次执行代码块。
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.visible` 成立后进入代码块。
                if (block.visible) {
                    surfaces.add(block.bounds());
                }
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `HiddenBlock block : extraHiddenBlocks` 的循环规则逐次执行代码块。
            for (HiddenBlock block : extraHiddenBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.visible` 成立后进入代码块。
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

        /**
         * 功能：获取实体障碍区域。
         * 实现方式：返回可阻挡横向移动的墙体、管道和方块矩形列表。
         */
        private List<Rectangle2D> solidObstacleBounds() {
            List<Rectangle2D> obstacles = new ArrayList<>();
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `MapBlock block : floatingBlocks` 的循环规则逐次执行代码块。
            for (MapBlock block : floatingBlocks) {
                obstacles.add(block.bounds());
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `goTrapVisible && !goTrapFalling` 成立后进入代码块。
            if (goTrapVisible && !goTrapFalling) {
                obstacles.add(goTrapBounds());
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock block : pipeCeilingBlocks` 的循环规则逐次执行代码块。
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.visible` 成立后进入代码块。
                if (block.visible) {
                    obstacles.add(block.bounds());
                }
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `HiddenBlock block : extraHiddenBlocks` 的循环规则逐次执行代码块。
            for (HiddenBlock block : extraHiddenBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.visible` 成立后进入代码块。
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

        /**
         * 功能：判断人物脚下是否有支撑。
         * 实现方式：用脚部小矩形和可落脚表面做相交判断。
         */
        private boolean hasSupport(Rectangle2D character) {
            Rectangle2D feet = new Rectangle2D.Double(
                    character.getMinX() + 5,
                    character.getMaxY() - 1,
                    character.getWidth() - 10,
                    5
            );
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D surface : landingSurfaces()` 的循环规则逐次执行代码块。
            for (Rectangle2D surface : landingSurfaces()) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `feet.intersects(surface)` 成立后进入代码块。
                if (feet.intersects(surface)) {
                    return true;
                }
            }
            return false;
        }

        /**
         * 功能：计算人物碰撞区域。
         * 实现方式：按人物中心坐标、顶部坐标、宽度和高度生成 Rectangle2D。
         */
        private Rectangle2D characterBounds() {
            return characterBounds(playerX, playerY);
        }

        /**
         * 功能：计算人物碰撞区域。
         * 实现方式：按人物中心坐标、顶部坐标、宽度和高度生成 Rectangle2D。
         */
        private Rectangle2D characterBounds(double centerX, double topY) {
            return new Rectangle2D.Double(
                    centerX - CHARACTER_WIDTH / 2.0,
                    topY,
                    CHARACTER_WIDTH,
                    CHARACTER_HEIGHT
            );
        }

        /**
         * 功能：计算横向碰撞区域。
         * 实现方式：用略缩小的人物矩形减少边缘误判。
         */
        private Rectangle2D horizontalCollisionBounds(double centerX, double topY) {
            return new Rectangle2D.Double(
                    centerX - CHARACTER_WIDTH / 2.0 + 4,
                    topY + 6,
                    CHARACTER_WIDTH - 8,
                    CHARACTER_HEIGHT - 12
            );
        }

        /**
         * 功能：计算检查点区域。
         * 实现方式：根据检查点坐标和地面高度返回可触发矩形。
         */
        private Rectangle2D checkpointBounds() {
            return new Rectangle2D.Double(
                    CHECKPOINT_X - 14,
                    groundTop() - 92,
                    28,
                    92
            );
        }

        /**
         * 功能：计算钥匙区域。
         * 实现方式：根据钥匙坐标和瓦片尺寸返回拾取碰撞框。
         */
        private Rectangle2D keyBounds() {
            int size = TILE_SIZE - 6;
            return new Rectangle2D.Double(
                    KEY_X - size / 2.0,
                    groundTop() - KEY_Y_IN_TILES * TILE_SIZE,
                    size,
                    size
            );
        }

        /**
         * 功能：计算云朵陷阱区域。
         * 实现方式：根据陷阱常量和地面高度返回云朵危险矩形。
         */
        private Rectangle2D cloudBounds() {
            return new Rectangle2D.Double(
                    GO_TRAP_RIGHT_X + TILE_SIZE * 1.45,
                    groundTop() - TILE_SIZE * (GO_TRAP_HEIGHT_IN_TILES + 4.35),
                    TILE_SIZE * 3.0,
                    TILE_SIZE * 2.0
            );
        }

        /**
         * 功能：计算草地陷阱区域。
         * 实现方式：根据坑洞结束位置和瓦片尺寸返回危险矩形。
         */
        private Rectangle2D grassHazardBounds() {
            return new Rectangle2D.Double(
                    (PIT_END_TILE + 3.5) * TILE_SIZE,
                    groundTop() - TILE_SIZE * 0.55,
                    TILE_SIZE * 3.0,
                    TILE_SIZE * 0.55
            );
        }

        /**
         * 功能：计算钥匙陷阱左墙区域。
         * 实现方式：调用统一墙体区域方法生成左侧危险墙碰撞框。
         */
        private Rectangle2D keyTrapLeftWallBounds() {
            return keyTrapWallBounds(TILE_SIZE * 18.1);
        }

        /**
         * 功能：计算钥匙陷阱右墙区域。
         * 实现方式：调用统一墙体区域方法生成右侧危险墙碰撞框。
         */
        private Rectangle2D keyTrapRightWallBounds() {
            return keyTrapWallBounds(TILE_SIZE * 21.9);
        }

        /**
         * 功能：计算钥匙陷阱墙体区域。
         * 实现方式：按给定 x 坐标和固定高度宽度生成危险墙矩形。
         */
        private Rectangle2D keyTrapWallBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - TILE_SIZE * 4.45,
                    TILE_SIZE * 0.18,
                    TILE_SIZE * 1.45
            );
        }

        /**
         * 功能：计算掉落陷阱区域。
         * 实现方式：按陷阱左右边界、当前 y 坐标和高度生成碰撞框。
         */
        private Rectangle2D goTrapBounds() {
            return new Rectangle2D.Double(
                    GO_TRAP_LEFT_X,
                    goTrapY,
                    GO_TRAP_RIGHT_X - GO_TRAP_LEFT_X,
                    GO_TRAP_HEIGHT
            );
        }

        /**
         * 功能：重置掉落陷阱位置。
         * 实现方式：把陷阱放回初始高度并清空速度。
         */
        private void resetGoTrapPosition() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!goTrapVisible` 成立后进入代码块。
            if (!goTrapVisible) {
                return;
            }
            goTrapY = groundTop() - GO_TRAP_HEIGHT_IN_TILES * TILE_SIZE;
            goTrapVelocity = 0;
            goTrapFalling = false;
            goTrapLanded = false;
        }

        /**
         * 功能：计算firstPipeBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D firstPipeBounds() {
            return pipeBounds(FIRST_PIPE_X);
        }

        /**
         * 功能：计算secondPipeBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D secondPipeBounds() {
            return pipeBounds(SECOND_PIPE_X);
        }

        /**
         * 功能：计算管道主体区域。
         * 实现方式：按管道 x 坐标、地面高度和管道高度生成矩形。
         */
        private Rectangle2D pipeBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - PIPE_HEIGHT + PIPE_RIM_HEIGHT,
                    PIPE_WIDTH,
                    PIPE_HEIGHT - PIPE_RIM_HEIGHT
            );
        }

        /**
         * 功能：计算firstPipeRimBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D firstPipeRimBounds() {
            return pipeRimBounds(FIRST_PIPE_X);
        }

        /**
         * 功能：计算secondPipeRimBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D secondPipeRimBounds() {
            return pipeRimBounds(SECOND_PIPE_X);
        }

        /**
         * 功能：计算管道口区域。
         * 实现方式：按管道位置生成比主体更宽的管道口矩形。
         */
        private Rectangle2D pipeRimBounds(double x) {
            return new Rectangle2D.Double(
                    x - PIPE_RIM_OVERHANG,
                    groundTop() - PIPE_HEIGHT,
                    PIPE_WIDTH + PIPE_RIM_OVERHANG * 2,
                    PIPE_RIM_HEIGHT
            );
        }

        /**
         * 功能：计算管道隐藏块区域。
         * 实现方式：根据隐藏块序号生成位于管道上方的方块矩形。
         */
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

        /**
         * 功能：计算leftMissileBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D leftMissileBounds() {
            return missileBounds(leftMissileX);
        }

        /**
         * 功能：计算rightMissileBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D rightMissileBounds() {
            return missileBounds(rightMissileX);
        }

        /**
         * 功能：计算导弹碰撞区域。
         * 实现方式：根据导弹 x 坐标和固定尺寸生成水平导弹矩形。
         */
        private Rectangle2D missileBounds(double x) {
            return new Rectangle2D.Double(
                    x,
                    groundTop() - CHARACTER_HEIGHT * 0.62,
                    MISSILE_WIDTH,
                    MISSILE_HEIGHT
            );
        }

        /**
         * 功能：计算第二管道导弹区域。
         * 实现方式：根据竖直导弹当前坐标和尺寸生成碰撞框。
         */
        private Rectangle2D secondPipeMissileBounds() {
            return new Rectangle2D.Double(
                    secondPipeMissileX,
                    secondPipeMissileY,
                    MISSILE_HEIGHT,
                    MISSILE_WIDTH
            );
        }

        /**
         * 功能：计算终点旗帜区域。
         * 实现方式：根据旗帜位置和高度生成通关触发矩形。
         */
        private Rectangle2D finishFlagBounds() {
            return new Rectangle2D.Double(FINISH_FLAG_X - 8, groundTop() - 124, 72, 124);
        }

        /**
         * 功能：判断两个矩形水平是否重叠。
         * 实现方式：比较左右边界，供落地、顶砖和站立判断使用。
         */
        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        /**
         * 功能：判断瓦片是否为坑洞。
         * 实现方式：比较瓦片编号是否落在坑洞起止范围内。
         */
        private boolean isPitTile(int tile) {
            return tile >= PIT_START_TILE && tile <= PIT_END_TILE;
        }

        /**
         * 功能：判断瓦片是否已经塌陷。
         * 实现方式：结合塌陷状态和塌陷区域范围返回结果。
         */
        private boolean isCollapsedGroundTile(int tile) {
            return fallingGroundCollapsed && isCollapsibleGroundTile(tile);
        }

        /**
         * 功能：判断瓦片是否属于可塌陷地面。
         * 实现方式：比较瓦片编号是否落在可塌陷区域内。
         */
        private boolean isCollapsibleGroundTile(int tile) {
            return tile >= FALLING_GROUND_START_TILE
                    && tile <= FALLING_GROUND_END_TILE;
        }

        /**
         * 功能：判断人物是否位于坑洞上方。
         * 实现方式：比较人物矩形和坑洞左右边界是否重叠。
         */
        private boolean isAbovePit(Rectangle2D character) {
            double pitLeft = PIT_START_TILE * TILE_SIZE;
            double pitRight = (PIT_END_TILE + 1) * TILE_SIZE;
            return character.getMaxX() > pitLeft && character.getMinX() < pitRight;
        }

        /**
         * 功能：计算地面顶部 y 坐标。
         * 实现方式：根据面板高度、瓦片尺寸和底部留白计算。
         */
        private int groundTop() {
            return getHeight() - TILE_SIZE * 2 - 34;
        }

        /**
         * 功能：计算关卡世界宽度。
         * 实现方式：用世界瓦片数量乘以单个瓦片尺寸。
         */
        private int worldWidth() {
            return WORLD_TILE_COUNT * TILE_SIZE;
        }

        /**
         * 功能：计算横向镜头偏移。
         * 实现方式：让镜头跟随人物并限制在世界边界内。
         */
        private double cameraX() {
            double target = playerX - getWidth() * 0.36;
            return clamp(target, 0, Math.max(0, worldWidth() - getWidth()));
        }

        /**
         * 功能：限制数值范围。
         * 实现方式：把给定值夹在最小值和最大值之间。
         */
        private double clamp(double value, double minimum, double maximum) {
            return Math.max(minimum, Math.min(maximum, value));
        }

        @Override
        /**
         * 功能：绘制当前面板。
         * 实现方式：调用 super 清屏后使用 Graphics2D 按当前状态绘制背景、角色和界面元素。
         */
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            ensurePlayerPosition();
            ensureStaticLayer();
            Graphics2D g = (Graphics2D) graphics.create();
            configureGameGraphics(g);
            double camera = cameraX();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `staticLayer != null` 成立后进入代码块。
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

        /**
         * 功能：确保静态图层可用。
         * 实现方式：在尺寸变化时重新绘制缓存图层，减少每帧重复绘制成本。
         */
        private void ensureStaticLayer() {
            int width = Math.max(worldWidth(), getWidth());
            int height = getHeight();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `width <= 0 || height <= 0` 成立后进入代码块。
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

        /**
         * 功能：配置游戏绘图参数。
         * 实现方式：设置抗锯齿、描边和颜色等 Graphics2D 状态。
         */
        private void configureGameGraphics(Graphics2D g) {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setColor(AppTheme.INK);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }

        /**
         * 功能：绘制稳定地面。
         * 实现方式：遍历非坑洞、非塌陷瓦片并绘制地面块。
         */
        private void paintStableGround(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int tile = 0; tile < WORLD_TILE_COUNT; tile++` 的循环规则逐次执行代码块。
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `isPitTile(tile) || isCollapsibleGroundTile(tile)` 成立后进入代码块。
                if (isPitTile(tile) || isCollapsibleGroundTile(tile)) {
                    continue;
                }
                paintGroundTile(g, tile);
            }
        }

        /**
         * 功能：绘制可塌陷地面。
         * 实现方式：根据塌陷状态决定是否绘制对应地面瓦片。
         */
        private void paintCollapsibleGround(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `fallingGroundCollapsed` 成立后进入代码块。
            if (fallingGroundCollapsed) {
                return;
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int tile = FALLING_GROUND_START_TILE; tile <= FAL...` 的循环规则逐次执行代码块。
            for (int tile = FALLING_GROUND_START_TILE; tile <= FALLING_GROUND_END_TILE; tile++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!isPitTile(tile)` 成立后进入代码块。
                if (!isPitTile(tile)) {
                    paintGroundTile(g, tile);
                }
            }
        }

        /**
         * 功能：绘制地面区域。
         * 实现方式：按瓦片范围循环绘制地砖。
         */
        private void paintGround(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int tile = 0; tile < WORLD_TILE_COUNT; tile++` 的循环规则逐次执行代码块。
            for (int tile = 0; tile < WORLD_TILE_COUNT; tile++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `isPitTile(tile) || isCollapsedGroundTile(tile)` 成立后进入代码块。
                if (isPitTile(tile) || isCollapsedGroundTile(tile)) {
                    continue;
                }
                paintGroundTile(g, tile);
            }
        }

        /**
         * 功能：绘制单个地砖。
         * 实现方式：优先绘制资源图片，缺失时使用线条方块兜底。
         */
        private void paintGroundTile(Graphics2D g, int tile) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int row = 0; row < 2; row++` 的循环规则逐次执行代码块。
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

        /**
         * 功能：绘制云朵陷阱。
         * 实现方式：根据尖刺是否显现选择普通云朵或尖刺云朵图片。
         */
        private void paintCloud(Graphics2D g) {
            Rectangle2D bounds = cloudBounds();
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `cloudSpikesVisible` 成立后进入代码块。
            if (cloudSpikesVisible) {
                paintImageOrOutline(g, cloudSpikes, x, y, width, height, true);
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                paintImageOrOutline(g, cloud, x, y, width, height, true);
            }
        }

        /**
         * 功能：绘制草地和草地陷阱。
         * 实现方式：绘制草地图，并在陷阱触发后叠加红色尖刺。
         */
        private void paintGrass(Graphics2D g) {
            Rectangle2D hazardBounds = grassHazardBounds();
            int width = (int) Math.round(hazardBounds.getWidth());
            int height = TILE_SIZE;
            int x = (int) Math.round(hazardBounds.getX());
            int y = groundTop() - height;
            paintImageOrOutline(g, grass, x, y, width, height, false);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `grassSpikesVisible` 成立后进入代码块。
            if (grassSpikesVisible) {
                paintRedSpikeRow(g, x, groundTop(), width, 20, true);
            }
        }

        /**
         * 功能：绘制浮动方块。
         * 实现方式：遍历砖块和幸运方块，根据类型选择图片或方块样式。
         */
        private void paintFloatingBlocks(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `MapBlock block : floatingBlocks` 的循环规则逐次执行代码块。
            for (MapBlock block : floatingBlocks) {
                Rectangle2D bounds = block.bounds();
                int x = (int) Math.round(bounds.getX());
                int y = (int) Math.round(bounds.getY());
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.lucky` 成立后进入代码块。
                if (block.lucky) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `block.triggered` 成立后进入代码块。
                    if (block.triggered) {
                        g.setColor(new Color(235, 235, 235));
                        g.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        g.setColor(AppTheme.INK);
                        g.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                        drawCentered(g, "✓", x + TILE_SIZE / 2, y + TILE_SIZE / 2 + 10);
                    } else {
                        // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                        paintImageOrOutline(g, luckyBlock, x, y, TILE_SIZE, TILE_SIZE, false);
                    }
                } else {
                    // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                    paintBrick(g, x, y, TILE_SIZE, TILE_SIZE);
                }
            }
        }

        /**
         * 功能：绘制掉落陷阱。
         * 实现方式：在陷阱可见时绘制金属块和周围尖刺。
         */
        private void paintGoTrap(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!goTrapVisible` 成立后进入代码块。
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

        /**
         * 功能：绘制钥匙触发的墙体陷阱。
         * 实现方式：当陷阱可见时绘制左右墙体和红色尖刺。
         */
        private void paintKeyTrap(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!keyTrapVisible` 成立后进入代码块。
            if (!keyTrapVisible) {
                return;
            }
            paintRedSpikeColumn(g, keyTrapLeftWallBounds(), true);
            paintRedSpikeColumn(g, keyTrapRightWallBounds(), false);
        }

        /**
         * 功能：绘制检查点。
         * 实现方式：绘制检查点标志并根据是否激活显示不同文字。
         */
        private void paintCheckpoint(Graphics2D g) {
            int x = (int) Math.round(CHECKPOINT_X);
            int top = groundTop() - 86;
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x, groundTop(), x, top + 18);
            g.drawRect(x - 18, groundTop() - 10, 36, 10);
            int[] diamondX = {x, x + 18, x, x - 18};
            int[] diamondY = {top, top + 18, top + 36, top + 18};
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `checkpointActivated` 成立后进入代码块。
            if (checkpointActivated) {
                g.fillPolygon(diamondX, diamondY, 4);
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                g.drawPolygon(diamondX, diamondY, 4);
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString("存档点", x - 22, top - 10);
        }

        /**
         * 功能：绘制钥匙。
         * 实现方式：未拾取时绘制钥匙图片，缺失时用圆形和线条兜底。
         */
        private void paintKey(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `keyCollected` 成立后进入代码块。
            if (keyCollected) {
                return;
            }
            Rectangle2D bounds = keyBounds();
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int size = (int) Math.round(bounds.getWidth());
            paintImageOrOutline(g, key, x, y, size, size, false);
        }

        /**
         * 功能：绘制管道。
         * 实现方式：分别绘制两个管道主体和管道口。
         */
        private void paintPipes(Graphics2D g) {
            paintPipe(g, firstPipeBounds(), firstPipeRimBounds());
            paintPipe(g, secondPipeBounds(), secondPipeRimBounds());
        }

        /**
         * 功能：绘制管道隐藏方块。
         * 实现方式：只绘制已经被顶出的隐藏方块。
         */
        private void paintPipeCeilingBlocks(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PipeCeilingBlock block : pipeCeilingBlocks` 的循环规则逐次执行代码块。
            for (PipeCeilingBlock block : pipeCeilingBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!block.visible` 成立后进入代码块。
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

        /**
         * 功能：绘制额外隐藏方块。
         * 实现方式：遍历可见隐藏块并绘制金属块效果。
         */
        private void paintExtraHiddenBlocks(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `HiddenBlock block : extraHiddenBlocks` 的循环规则逐次执行代码块。
            for (HiddenBlock block : extraHiddenBlocks) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!block.visible` 成立后进入代码块。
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

        /**
         * 功能：绘制水平导弹。
         * 实现方式：根据导弹活动状态绘制左右两枚导弹。
         */
        private void paintMissiles(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!missilesActive` 成立后进入代码块。
            if (!missilesActive) {
                return;
            }
            paintMissile(g, leftMissileBounds(), true);
            paintMissile(g, rightMissileBounds(), false);
        }

        /**
         * 功能：绘制第二管道导弹。
         * 实现方式：根据导弹活动状态绘制竖直导弹。
         */
        private void paintSecondPipeMissile(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!secondPipeMissileActive` 成立后进入代码块。
            if (!secondPipeMissileActive) {
                return;
            }
            paintVerticalMissile(g, secondPipeMissileBounds());
        }

        /**
         * 功能：绘制水平导弹图形。
         * 实现方式：用矩形和三角形组合表现导弹身体和方向。
         */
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

        /**
         * 功能：绘制竖直导弹图形。
         * 实现方式：用矩形和三角形组合表现向上发射的导弹。
         */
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

        /**
         * 功能：绘制导弹倒计时提示。
         * 实现方式：在导弹启动前把剩余秒数画到管道附近。
         */
        private void paintCountdownOverlay(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `missileCountdownFrames <= 0` 成立后进入代码块。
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

        /**
         * 功能：绘制单个管道。
         * 实现方式：用矩形主体和管道口组成管道形状。
         */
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

        /**
         * 功能：绘制终点旗帜。
         * 实现方式：调用资源工具绘制旗帜并添加终点文字。
         */
        private void paintFinishFlag(Graphics2D g) {
            GameAssets.drawFlag(g, (int) Math.round(FINISH_FLAG_X), groundTop(), 124);
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString("终点", (int) Math.round(FINISH_FLAG_X) - 12, groundTop() - 136);
        }

        /**
         * 功能：绘制人物角色。
         * 实现方式：根据死亡、跳跃、行走状态选择不同角色绘制方式。
         */
        private void paintCharacter(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `dying` 成立后进入代码块。
            if (dying) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `corpseVisible` 成立后进入代码块。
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

        /**
         * 功能：绘制操作提示。
         * 实现方式：在面板底部显示当前关卡的按键或鼠标操作说明。
         */
        private void paintHint(Graphics2D g) {
            g.setColor(AppTheme.MUTED);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g.drawString("A / D 左右移动    空格或 W 跳跃", 30, getHeight() - 14);
            g.setColor(AppTheme.INK);
        }

        /**
         * 功能：绘制状态文字。
         * 实现方式：在临时提示帧数大于 0 时居中显示状态信息。
         */
        private void paintStatus(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `bonusMessageFrames <= 0` 成立后进入代码块。
            if (bonusMessageFrames <= 0) {
                return;
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            drawCentered(g, statusMessage, getWidth() / 2, 50);
        }

        /**
         * 功能：绘制图片或方块兜底。
         * 实现方式：图片存在时缩放绘制，缺失时绘制砖块样式。
         */
        private void paintImageOrTile(Graphics2D g, BufferedImage image, int x, int y, int width, int height) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `image != null` 成立后进入代码块。
            if (image != null) {
                g.drawImage(getScaledImage(image, width, height), x, y, null);
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `image != null` 成立后进入代码块。
            if (image != null) {
                g.drawImage(getScaledImage(image, width, height), x, y, null);
            } else if (rounded) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `rounded` 是否成立。
                g.drawRoundRect(x, y, width, height, height / 2, height / 2);
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                g.drawRect(x, y, width, height);
            }
        }

        /**
         * 功能：获取缩放图片。
         * 实现方式：按宽高作为缓存键复用缩放结果，避免每帧重复缩放。
         */
        private BufferedImage getScaledImage(BufferedImage source, int width, int height) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `source == null || width <= 0 || height <= 0` 成立后进入代码块。
            if (source == null || width <= 0 || height <= 0) {
                return source;
            }
            long sizeKey = ((long) width << 32) ^ (height & 0xffffffffL);
            Map<Long, BufferedImage> cachedSizes = scaledImageCache.computeIfAbsent(
                    source,
                    ignored -> new HashMap<>()
            );
            BufferedImage cached = cachedSizes.get(sizeKey);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `cached != null` 成立后进入代码块。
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

        /**
         * 功能：绘制砖块线稿。
         * 实现方式：用矩形和分割线表现砖块纹理。
         */
        private void paintBrick(Graphics2D g, int x, int y, int width, int height) {
            g.drawRect(x, y, width, height);
            g.drawLine(x, y + height / 2, x + width, y + height / 2);
            g.drawLine(x + width / 2, y, x + width / 2, y + height / 2);
            g.drawLine(x + width / 4, y + height / 2, x + width / 4, y + height);
            g.drawLine(x + width * 3 / 4, y + height / 2, x + width * 3 / 4, y + height);
        }

        /**
         * 功能：绘制金属块。
         * 实现方式：用浅色填充、边框和角上圆点表现机关方块。
         */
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

        /**
         * 功能：绘制矩形周围红色尖刺。
         * 实现方式：在矩形四边分别绘制尖刺行或列。
         */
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

        /**
         * 功能：绘制一排红色尖刺。
         * 实现方式：循环绘制三角形多边形形成尖刺行。
         */
        private void paintRedSpikeRow(
                Graphics2D g,
                int left,
                int baseline,
                int width,
                int spikeSize,
                boolean pointingUp
        ) {
            g.setColor(Color.RED);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int x = left; x < left + width; x += spikeSize` 的循环规则逐次执行代码块。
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

        /**
         * 功能：绘制一列红色尖刺。
         * 实现方式：循环绘制横向三角形多边形形成尖刺列。
         */
        private void paintRedSpikeColumn(Graphics2D g, Rectangle2D bounds, boolean pointingRight) {
            int x = (int) Math.round(bounds.getX());
            int y = (int) Math.round(bounds.getY());
            int width = (int) Math.round(bounds.getWidth());
            int height = (int) Math.round(bounds.getHeight());
            int spikeSize = 16;
            g.setColor(Color.RED);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int top = y; top < y + height; top += spikeSize` 的循环规则逐次执行代码块。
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

        /**
         * 功能：居中绘制文字。
         * 实现方式：用 FontMetrics 计算文字宽度后调整 x 坐标。
         */
        private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, centerX - textWidth / 2, baselineY);
        }

        /**
         * 功能：加载第一关资源图片。
         * 实现方式：先从 classpath 读取，失败时从本地 assets 目录读取。
         */
        private BufferedImage loadLevelAsset(String filename) {
            // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
            try (InputStream stream = GamePlaceholderFrame.class.getResourceAsStream("/assets/" + filename)) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `stream != null` 成立后进入代码块。
                if (stream != null) {
                    return ImageIO.read(stream);
                }
            } catch (IOException ignored) {
                // 功能：捕获并处理异常情况；实现方式：匹配 `IOException ignored` 后执行错误提示、回滚或兜底处理。
            }
            File file = new File("assets", filename);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `file.isFile()` 成立后进入代码块。
            if (file.isFile()) {
                // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
                try {
                    return ImageIO.read(file);
                } catch (IOException ignored) {
                    // 功能：捕获并处理异常情况；实现方式：匹配 `IOException ignored` 后执行错误提示、回滚或兜底处理。
                }
            }
            return null;
        }

        /**
         * 功能：第一关地图方块对象。
         * 实现方式：保存方块位置、是否幸运方块、是否触发，并计算方块碰撞区域。
         */
        private final class MapBlock {
            private final double x;
            private final double heightInTiles;
            private final boolean lucky;
            private boolean triggered;

            /**
             * 功能：执行 MapBlock 相关逻辑。
             * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
             */
            private MapBlock(double x, double heightInTiles, boolean lucky) {
                this.x = x;
                this.heightInTiles = heightInTiles;
                this.lucky = lucky;
            }

            /**
             * 功能：计算对象碰撞区域。
             * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
             */
            private Rectangle2D bounds() {
                return new Rectangle2D.Double(
                        x,
                        groundTop() - heightInTiles * TILE_SIZE,
                        TILE_SIZE,
                        TILE_SIZE
                );
            }
        }

        /**
         * 功能：第一关管道隐藏方块对象。
         * 实现方式：保存隐藏方块序号和显示状态，并根据序号计算位置。
         */
        private final class PipeCeilingBlock {
            private final int index;
            private boolean visible;

            /**
             * 功能：执行 PipeCeilingBlock 相关逻辑。
             * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
             */
            private PipeCeilingBlock(int index) {
                this.index = index;
            }

            /**
             * 功能：计算对象碰撞区域。
             * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
             */
            private Rectangle2D bounds() {
                return pipeCeilingBlockBounds(index);
            }
        }

        /**
         * 功能：第一关额外隐藏方块对象。
         * 实现方式：保存隐藏方块位置和显示状态，用于跳跃顶出后的碰撞与绘制。
         */
        private final class HiddenBlock {
            private final double x;
            private final double heightInTiles;
            private boolean visible;

            /**
             * 功能：执行 HiddenBlock 相关逻辑。
             * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
             */
            private HiddenBlock(double x, double heightInTiles) {
                this.x = x;
                this.heightInTiles = heightInTiles;
            }

            /**
             * 功能：计算对象碰撞区域。
             * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
             */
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
