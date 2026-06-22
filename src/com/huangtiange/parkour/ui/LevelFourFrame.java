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

/**
 * 功能：第四关窗口。
 * 实现方式：组织第四关问答选项、隐藏尖刺、通关失败流程和返回逻辑。
 */
public class LevelFourFrame extends JFrame {
    private static final int LEVEL = 4;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelFourGamePanel gamePanel = new LevelFourGamePanel();
    private boolean returned;

    /**
     * 功能：执行 LevelFourFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelFourFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第4关");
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

        JLabel levelLabel = new JLabel("第 4 关", SwingConstants.RIGHT);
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
                    "回答正确！\n第 5 关已经解锁。",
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
                "选项错误！",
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
     * 功能：第四关核心游戏面板。
     * 实现方式：用键盘控制人物跳跃，通过撞击选项方块触发隐藏尖刺。
     */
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

        /**
         * 功能：执行 LevelFourGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelFourGamePanel() {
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
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
            for (int index = 0; index < revealedSpikes.length; index++) {
                revealedSpikes[index] = false;
            }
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
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!jumpKeyDown && onGround && !paused && !finished` 成立后进入代码块。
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
            updateHorizontalMovement();
            updateGroundSupport();
            updateVerticalMovement();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!finished && characterBounds().intersects(liuYiBo...` 成立后进入代码块。
            if (!finished && characterBounds().intersects(liuYiBounds())) {
                scheduleSuccess();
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
                movement -= CHARACTER_SPEED * FRAME_SCALE;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveRight` 成立后进入代码块。
            if (moveRight) {
                movement += CHARACTER_SPEED * FRAME_SCALE;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement == 0` 成立后进入代码块。
            if (movement == 0) {
                return;
            }

            double nextPlayerX = Math.max(24, Math.min(getWidth() - 24, playerX + movement));
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
            for (int index = 0; index < revealedSpikes.length; index++) {
                Rectangle2D block = blockBounds(index);
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!characterBounds(nextPlayerX, playerLift).interse...` 成立后进入代码块。
                if (!characterBounds(nextPlayerX, playerLift).intersects(block)) {
                    continue;
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement > 0` 成立后进入代码块。
                if (movement > 0) {
                    nextPlayerX = block.getMinX() - 18;
                } else {
                    // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                    nextPlayerX = block.getMaxX() + 18;
                }
            }
            playerX = Math.max(24, Math.min(getWidth() - 24, nextPlayerX));
        }

        /**
         * 功能：检查脚下支撑。
         * 实现方式：判断人物是否仍站在地面或平台上，离开支撑时进入下落状态。
         */
        private void updateGroundSupport() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `!onGround` 成立后进入代码块。
            if (!onGround) {
                return;
            }
            Rectangle2D character = characterBounds();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `Math.abs(character.getMaxY() - baseline()) < 0.1` 成立后进入代码块。
            if (Math.abs(character.getMaxY() - baseline()) < 0.1) {
                return;
            }
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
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
            double movement = verticalVelocity * FRAME_SCALE;
            playerLift += movement;
            verticalVelocity -= GRAVITY * FRAME_SCALE;

            // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement > 0` 成立后进入代码块。
            if (movement > 0) {
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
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
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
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

            // 功能：根据条件选择是否执行该分支；实现方式：判断 `playerLift <= 0` 成立后进入代码块。
            if (playerLift <= 0) {
                playerLift = 0;
                verticalVelocity = 0;
                onGround = true;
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
            LevelCompletionDelay.run(LevelFourFrame.this::completeLevel);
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
            return getHeight() - 64;
        }

        /**
         * 功能：计算选项方块起始位置。
         * 实现方式：根据窗口宽度和方块总宽度让选项居中。
         */
        private int blocksStartX() {
            return 76;
        }

        /**
         * 功能：计算选项方块区域。
         * 实现方式：根据方块序号、起始位置和尺寸返回矩形。
         */
        private Rectangle2D blockBounds(int index) {
            int x = blocksStartX() + index * (BLOCK_SIZE + BLOCK_GAP);
            int y = baseline() - 176;
            return new Rectangle2D.Double(x, y, BLOCK_SIZE, BLOCK_SIZE);
        }

        /**
         * 功能：计算人物碰撞区域。
         * 实现方式：按人物中心坐标、顶部坐标、宽度和高度生成 Rectangle2D。
         */
        private Rectangle2D characterBounds() {
            return characterBounds(playerX, playerLift);
        }

        /**
         * 功能：计算人物碰撞区域。
         * 实现方式：按人物中心坐标、顶部坐标、宽度和高度生成 Rectangle2D。
         */
        private Rectangle2D characterBounds(double centerX, double lift) {
            return new Rectangle2D.Double(
                    centerX - 18,
                    baseline() - CHARACTER_HEIGHT - lift,
                    36,
                    CHARACTER_HEIGHT
            );
        }

        /**
         * 功能：判断两个矩形水平是否重叠。
         * 实现方式：比较左右边界，供落地、顶砖和站立判断使用。
         */
        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        /**
         * 功能：计算提示牌 x 坐标。
         * 实现方式：根据窗口宽度和文字牌宽度放置在右侧合适位置。
         */
        private int signX() {
            return Math.max(520, getWidth() - signWidth() - 46);
        }

        /**
         * 功能：计算提示牌宽度。
         * 实现方式：用 FontMetrics 取两行文字最大宽度并加内边距。
         */
        private int signWidth() {
            FontMetrics firstLineMetrics = getFontMetrics(SIGN_FONT);
            FontMetrics secondLineMetrics = getFontMetrics(SIGN_SECONDARY_FONT);
            int contentWidth = Math.max(
                    firstLineMetrics.stringWidth(SIGN_FIRST_LINE),
                    secondLineMetrics.stringWidth(SIGN_SECOND_LINE)
            );
            return contentWidth + SIGN_HORIZONTAL_PADDING * 2;
        }

        /**
         * 功能：计算提示牌高度。
         * 实现方式：按字体高度、行距和内边距计算。
         */
        private int signHeight() {
            return getFontMetrics(SIGN_FONT).getHeight()
                    + getFontMetrics(SIGN_SECONDARY_FONT).getHeight()
                    + SIGN_LINE_GAP
                    + SIGN_VERTICAL_PADDING * 2;
        }

        /**
         * 功能：计算提示牌首行基线。
         * 实现方式：根据地面和最大跳跃高度确定文字纵向位置。
         */
        private int signFirstLineBaseline() {
            return baseline() - MAX_JUMP_HEIGHT + 10;
        }

        /**
         * 功能：计算正确文字碰撞区域。
         * 实现方式：用 FontMetrics 定位“刘毅”两个字的矩形区域作为通关目标。
         */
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
        /**
         * 功能：绘制当前面板。
         * 实现方式：调用 super 清屏后使用 Graphics2D 按当前状态绘制背景、角色和界面元素。
         */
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
            paintQuestion(g);
            g.drawLine(30, baseline(), getWidth() - 30, baseline());
            paintStaticBlocks(g);
            paintSign(g);
            paintHint(g);
            g.dispose();
        }

        /**
         * 功能：绘制第四关题目。
         * 实现方式：居中绘制问题和 A/B/C/D 选项文字。
         */
        private void paintQuestion(Graphics2D g) {
            int centerX = getWidth() / 2;
            g.setFont(QUESTION_FONT);
            drawCentered(g, "谁是世界上最帅气的男人？", centerX, 62);
            g.setFont(ANSWER_FONT);
            drawCentered(g, "A. 吴彦祖    B. 成龙    C. 迈克尔 杰克逊    D. 蔡徐坤", centerX, 104);
        }

        /**
         * 功能：绘制静态选项方块。
         * 实现方式：遍历选项方块并在方块中绘制 A/B/C/D 标签。
         */
        private void paintStaticBlocks(Graphics2D g) {
            g.setFont(BLOCK_FONT);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
            for (int index = 0; index < revealedSpikes.length; index++) {
                Rectangle2D bounds = blockBounds(index);
                int x = (int) bounds.getX();
                int y = (int) bounds.getY();
                int size = (int) bounds.getWidth();
                g.drawRect(x, y, size, size);
                drawCentered(g, String.valueOf((char) ('A' + index)), x + size / 2, y + size / 2 + 10);
            }
        }

        /**
         * 功能：绘制已触发尖刺。
         * 实现方式：遍历布尔数组，仅给已触发的方块绘制尖刺。
         */
        private void paintRevealedSpikes(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < revealedSpikes.length; ind...` 的循环规则逐次执行代码块。
            for (int index = 0; index < revealedSpikes.length; index++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!revealedSpikes[index]` 成立后进入代码块。
                if (!revealedSpikes[index]) {
                    continue;
                }
                Rectangle2D bounds = blockBounds(index);
                paintSpikes(g, (int) bounds.getX(), (int) bounds.getY(), (int) bounds.getWidth());
            }
        }

        /**
         * 功能：绘制红色三角尖刺。
         * 实现方式：在方块边缘循环填充三角形多边形。
         */
        private void paintSpikes(Graphics2D g, int x, int y, int size) {
            Color previousColor = g.getColor();
            g.setColor(Color.RED);
            int spikeWidth = size / 3;
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < 3; index++` 的循环规则逐次执行代码块。
            for (int index = 0; index < 3; index++) {
                int left = x + index * spikeWidth;
                int[] xPoints = {left, left + spikeWidth / 2, left + spikeWidth};
                int[] yPoints = {y + size, y + size + 34, y + size};
                g.fillPolygon(xPoints, yPoints, 3);
            }
            g.setColor(previousColor);
        }

        /**
         * 功能：绘制提示牌。
         * 实现方式：根据文字尺寸绘制牌子边框和两行提示文字。
         */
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

        /**
         * 功能：居中绘制文字。
         * 实现方式：用 FontMetrics 计算文字宽度后调整 x 坐标。
         */
        private void drawCentered(Graphics2D g, String text, int centerX, int baselineY) {
            int textWidth = g.getFontMetrics().stringWidth(text);
            g.drawString(text, centerX - textWidth / 2, baselineY);
        }
    }
}
