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

/**
 * 功能：第五关窗口。
 * 实现方式：组织第五关天花板尖刺、移动旗帜、通关失败流程和返回逻辑。
 */
public class LevelFiveFrame extends JFrame {
    private static final int LEVEL = 5;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelFiveGamePanel gamePanel = new LevelFiveGamePanel();
    private boolean returned;

    /**
     * 功能：执行 LevelFiveFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelFiveFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第5关");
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

        JLabel levelLabel = new JLabel("第 5 关", SwingConstants.RIGHT);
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
            JOptionPane.showMessageDialog(
                    this,
                    "恭喜通关！\n第 6 关已经解锁。",
                    "通关",
                    JOptionPane.INFORMATION_MESSAGE
            );
            returnToLevelSelection();
        } catch (SQLException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException exception` 后执行错误提示、回滚或兜底处理。
            JOptionPane.showMessageDialog(
                    this,
                    "保存进度失败：" + exception.getMessage(),
                    "数据库错误",
                    JOptionPane.ERROR_MESSAGE
            );
            gamePanel.resumeAfterDatabaseError();
        }
    }

    /**
     * 功能：处理关卡失败。
     * 实现方式：停止游戏并弹出重新开始或退出关卡的选择框。
     */
    private void failLevel() {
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
            gamePanel.resetGame();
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
     * 功能：第五关核心游戏面板。
     * 实现方式：用按键触发尖刺下落，用定时器更新人物、旗帜和尖刺状态。
     */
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

        /**
         * 功能：执行 LevelFiveGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelFiveGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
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
            corpseTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateCorpse());
            corpseTimer.setCoalesce(true);
        }

        /**
         * 功能：开始或继续游戏。
         * 实现方式：清空输入状态，启动 Swing Timer，并请求键盘焦点。
         */
        void startGame() {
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
            corpseTimer.stop();
        }

        /**
         * 功能：重置关卡状态。
         * 实现方式：恢复角色、陷阱、子弹或旗帜等初始状态，并重新启动 Timer。
         */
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

        /**
         * 功能：数据库保存失败后恢复游戏。
         * 实现方式：取消完成状态，重新启动计时器并把焦点交回游戏面板。
         */
        void resumeAfterDatabaseError() {
            successScheduled = false;
            finished = false;
            paused = false;
            animationTimer.start();
            focusGame();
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
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused && !finished` 成立后进入代码块。
                    if (!paused && !finished) {
                        moveLeft = true;
                        startSpikeDrop();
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
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused && !finished` 成立后进入代码块。
                    if (!paused && !finished) {
                        moveRight = true;
                        startSpikeDrop();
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
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!jumpKeyDown && !paused && !finished` 成立后进入代码块。
                    if (!jumpKeyDown && !paused && !finished) {
                        startSpikeDrop();
                        // 功能：根据条件选择是否执行该分支；实现方式：判断 `onGround` 成立后进入代码块。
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
         * 功能：启动天花板尖刺下落。
         * 实现方式：把 spikeDropping 标志设为 true，让后续帧开始更新尖刺位置。
         */
        private void startSpikeDrop() {
            spikeDropping = true;
        }

        /**
         * 功能：清空移动状态。
         * 实现方式：把左右移动布尔值复位，避免失焦或暂停后继续移动。
         */
        private void clearMovementState() {
            moveLeft = false;
            moveRight = false;
        }

        /**
         * 功能：清空所有输入状态。
         * 实现方式：同时复位移动和跳跃/拖动相关状态。
         */
        private void clearInputState() {
            clearMovementState();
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
            ensureFlagPosition();
            updateFlag();
            updatePlayer();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `characterBounds().intersects(flagBounds())` 成立后进入代码块。
            if (characterBounds().intersects(flagBounds())) {
                scheduleSuccess();
                return;
            }
            updateSpikes();
            repaint();
        }

        /**
         * 功能：更新旗帜阶段和位置。
         * 实现方式：按阶段计时并移动旗帜到中间或玩家附近。
         */
        private void updateFlag() {
            phaseElapsedMilliseconds += ANIMATION_DELAY_MILLISECONDS;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `flagPhase == FlagPhase.FIRST_WAIT` 成立后进入代码块。
            if (flagPhase == FlagPhase.FIRST_WAIT) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `phaseElapsedMilliseconds >= WAIT_MILLISECONDS` 成立后进入代码块。
                if (phaseElapsedMilliseconds >= WAIT_MILLISECONDS) {
                    enterFlagPhase(FlagPhase.MOVE_TO_MIDDLE);
                }
            } else if (flagPhase == FlagPhase.MOVE_TO_MIDDLE) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `flagPhase == FlagPhase.MOVE_TO_MIDDLE` 是否成立。
                flagX = Math.max(middleFlagX(), flagX - FLAG_MOVE_SPEED * FRAME_SCALE);
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `flagX <= middleFlagX()` 成立后进入代码块。
                if (flagX <= middleFlagX()) {
                    enterFlagPhase(FlagPhase.SECOND_WAIT);
                }
            } else if (flagPhase == FlagPhase.SECOND_WAIT) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `flagPhase == FlagPhase.SECOND_WAIT` 是否成立。
                if (phaseElapsedMilliseconds >= WAIT_MILLISECONDS) {
                    enterFlagPhase(FlagPhase.MOVE_TO_PLAYER);
                }
            } else if (flagPhase == FlagPhase.MOVE_TO_PLAYER) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `flagPhase == FlagPhase.MOVE_TO_PLAYER` 是否成立。
                flagX = Math.max(nearPlayerFlagX(), flagX - FLAG_MOVE_SPEED * FRAME_SCALE);
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `flagX <= nearPlayerFlagX()` 成立后进入代码块。
                if (flagX <= nearPlayerFlagX()) {
                    enterFlagPhase(FlagPhase.READY);
                }
            }
        }

        /**
         * 功能：切换旗帜阶段。
         * 实现方式：保存新阶段并把阶段计时清零。
         */
        private void enterFlagPhase(FlagPhase phase) {
            flagPhase = phase;
            phaseElapsedMilliseconds = 0;
        }

        /**
         * 功能：更新玩家运动。
         * 实现方式：根据左右输入和跳跃速度改变玩家位置，并处理落地。
         */
        private void updatePlayer() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveLeft` 成立后进入代码块。
            if (moveLeft) {
                playerX -= CHARACTER_SPEED * FRAME_SCALE;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveRight` 成立后进入代码块。
            if (moveRight) {
                playerX += CHARACTER_SPEED * FRAME_SCALE;
            }
            playerX = Math.max(24, Math.min(getWidth() - 24, playerX));

            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!onGround` 成立后进入代码块。
            if (!onGround) {
                playerLift += verticalVelocity * FRAME_SCALE;
                verticalVelocity -= GRAVITY * FRAME_SCALE;
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `playerLift <= 0` 成立后进入代码块。
                if (playerLift <= 0) {
                    playerLift = 0;
                    verticalVelocity = 0;
                    onGround = true;
                }
            }
        }

        /**
         * 功能：更新尖刺位置与碰撞。
         * 实现方式：尖刺下落时增加 y 坐标，并在碰到人物顶部时触发失败。
         */
        private void updateSpikes() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!spikeDropping` 成立后进入代码块。
            if (!spikeDropping) {
                return;
            }
            spikeLineY += SPIKE_DROP_SPEED * FRAME_SCALE;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `spikeLineY + SPIKE_HEIGHT >= characterBounds().ge...` 成立后进入代码块。
            if (spikeLineY + SPIKE_HEIGHT >= characterBounds().getMinY()) {
                scheduleFailure();
            }
        }

        /**
         * 功能：安排通关流程。
         * 实现方式：防止重复触发，停止游戏、播放成功音效并延迟保存进度。
         */
        private void scheduleSuccess() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `successScheduled || finished` 成立后进入代码块。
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

        /**
         * 功能：安排失败流程。
         * 实现方式：防止重复触发，停止游戏、播放死亡音效并延迟显示失败弹窗。
         */
        private void scheduleFailure() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `failureScheduled || finished` 成立后进入代码块。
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

        /**
         * 功能：启动死亡下落动画。
         * 实现方式：记录尸体初始位置和速度，并启动尸体动画计时器。
         */
        private void startCorpseFall() {
            corpseVisible = true;
            corpseBaselineY = baseline() - playerLift;
            corpseVelocity = Math.max(0, -verticalVelocity);
            corpseTimer.start();
        }

        /**
         * 功能：更新死亡动画。
         * 实现方式：按重力改变尸体位置，到达地面后停止尸体计时器。
         */
        private void updateCorpse() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!corpseVisible` 成立后进入代码块。
            if (!corpseVisible) {
                corpseTimer.stop();
                return;
            }
            corpseVelocity += CORPSE_GRAVITY * FRAME_SCALE;
            corpseBaselineY = Math.min(baseline(), corpseBaselineY + corpseVelocity * FRAME_SCALE);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `corpseBaselineY >= baseline()` 成立后进入代码块。
            if (corpseBaselineY >= baseline()) {
                corpseTimer.stop();
            }
            repaint();
        }

        /**
         * 功能：计算地面基准线。
         * 实现方式：根据当前面板高度减去底部留白得到人物站立基线。
         */
        private int baseline() {
            return getHeight() - 66;
        }

        /**
         * 功能：计算旗帜中间位置。
         * 实现方式：根据当前窗口宽度和玩家位置取中间目标坐标。
         */
        private double middleFlagX() {
            return (getWidth() - 92 + playerX) / 2.0;
        }

        /**
         * 功能：计算旗帜靠近玩家的位置。
         * 实现方式：在玩家横坐标附近设置旗帜最终位置。
         */
        private double nearPlayerFlagX() {
            return playerX + 29;
        }

        /**
         * 功能：确保旗帜初始位置。
         * 实现方式：在面板宽度有效后把旗帜放到右侧初始位置。
         */
        private void ensureFlagPosition() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!flagInitialized && getWidth() > 0` 成立后进入代码块。
            if (!flagInitialized && getWidth() > 0) {
                flagX = getWidth() - 92;
                flagInitialized = true;
            }
        }

        /**
         * 功能：计算人物碰撞区域。
         * 实现方式：按人物中心坐标、顶部坐标、宽度和高度生成 Rectangle2D。
         */
        private Rectangle2D characterBounds() {
            return new Rectangle2D.Double(
                    playerX - 18,
                    baseline() - CHARACTER_HEIGHT - playerLift,
                    36,
                    CHARACTER_HEIGHT
            );
        }

        /**
         * 功能：计算旗帜碰撞区域。
         * 实现方式：根据旗帜 x 坐标和地面基线返回通关触发矩形。
         */
        private Rectangle2D flagBounds() {
            return new Rectangle2D.Double(flagX - 5, baseline() - 88, 12, 88);
        }

        @Override
        /**
         * 功能：绘制当前面板。
         * 实现方式：调用 super 清屏后使用 Graphics2D 按当前状态绘制背景、角色和界面元素。
         */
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

        /**
         * 功能：确保静态图层可用。
         * 实现方式：在尺寸变化时重新绘制缓存图层，减少每帧重复绘制成本。
         */
        private void ensureStaticLayer() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `staticLayer != null && staticLayerWidth == getWid...` 成立后进入代码块。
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

        /**
         * 功能：绘制天花板尖刺。
         * 实现方式：按当前尖刺线 y 坐标循环绘制一排三角形。
         */
        private void paintSpikedCeiling(Graphics2D g) {
            int y = (int) Math.round(spikeLineY);
            g.drawLine(22, y, getWidth() - 22, y);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int x = 22; x < getWidth() - 22; x += SPIKE_WIDTH` 的循环规则逐次执行代码块。
            for (int x = 22; x < getWidth() - 22; x += SPIKE_WIDTH) {
                int right = Math.min(x + SPIKE_WIDTH, getWidth() - 22);
                int[] xPoints = {x, x + (right - x) / 2, right};
                int[] yPoints = {y, y + SPIKE_HEIGHT, y};
                g.fillPolygon(xPoints, yPoints, 3);
            }
        }

        /**
         * 功能：绘制旗帜。
         * 实现方式：调用 GameAssets 在当前旗帜位置绘制终点旗帜。
         */
        private void paintFlag(Graphics2D g) {
            int x = (int) Math.round(flagX);
            GameAssets.drawFlag(g, x, baseline(), 126);
        }

        /**
         * 功能：绘制人物角色。
         * 实现方式：根据死亡、跳跃、行走状态选择不同角色绘制方式。
         */
        private void paintCharacter(Graphics2D g) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `finished && corpseVisible` 成立后进入代码块。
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

        /**
         * 功能：绘制操作提示。
         * 实现方式：在面板底部显示当前关卡的按键或鼠标操作说明。
         */
        private void paintHint(Graphics2D g) {
            g.setColor(AppTheme.MUTED);
            g.setFont(HINT_FONT);
            g.drawString("A / D 左右移动    空格或 W 跳跃", 30, getHeight() - 18);
            g.setColor(AppTheme.INK);
        }
    }

    /**
     * 功能：第五关旗帜阶段枚举。
     * 实现方式：描述旗帜等待、移动到中间、再次等待、靠近玩家和就绪等阶段。
     */
    private enum FlagPhase {
        FIRST_WAIT,
        MOVE_TO_MIDDLE,
        SECOND_WAIT,
        MOVE_TO_PLAYER,
        READY
    }
}
