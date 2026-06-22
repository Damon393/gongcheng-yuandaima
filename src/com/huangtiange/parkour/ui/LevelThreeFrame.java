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

/**
 * 功能：第三关窗口。
 * 实现方式：组织第三关遮挡物拖动、人物移动、通关流程和返回逻辑。
 */
public class LevelThreeFrame extends JFrame {
    private static final int LEVEL = 3;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelThreeGamePanel gamePanel = new LevelThreeGamePanel();
    private boolean returned;

    /**
     * 功能：执行 LevelThreeFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelThreeFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第3关");
        setSize(new Dimension(1100, 720));
        setMinimumSize(new Dimension(900, 620));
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

        JLabel levelLabel = new JLabel("第 3 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n第 4 关已经解锁。",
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
            gamePanel.setFinished(false);
            gamePanel.setPaused(false);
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
     * 功能：第三关核心游戏面板。
     * 实现方式：用键盘控制人物、鼠标拖动遮挡物，并通过碰撞限制遮挡物位置。
     */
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

        /**
         * 功能：执行 LevelThreeGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelThreeGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            installKeyboardControls();
            installMouseControls();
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
         * 功能：设置关卡结束状态。
         * 实现方式：更新 finished 标志以阻止后续输入和定时更新。
         */
        void setFinished(boolean finished) {
            this.finished = finished;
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
         * 功能：安装鼠标控制。
         * 实现方式：通过 MouseAdapter 处理点击、拖动和释放等鼠标交互。
         */
        private void installMouseControls() {
            MouseAdapter mouseAdapter = new MouseAdapter() {
                @Override
                /**
                 * 功能：处理鼠标按下事件。
                 * 实现方式：根据点击位置触发射击、拖动或选择逻辑。
                 */
                public void mousePressed(MouseEvent event) {
                    ensureCoverPosition();
                    focusGame();
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!paused && !finished && cover.contains(event.getP...` 成立后进入代码块。
                    if (!paused && !finished && cover.contains(event.getPoint())) {
                        draggingCover = true;
                        dragOffsetX = (int) (event.getX() - cover.x);
                        dragOffsetY = (int) (event.getY() - cover.y);
                    }
                }

                @Override
                /**
                 * 功能：处理鼠标拖动事件。
                 * 实现方式：持续更新被拖动对象或血条状态。
                 */
                public void mouseDragged(MouseEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!draggingCover || paused || finished` 成立后进入代码块。
                    if (!draggingCover || paused || finished) {
                        return;
                    }
                    double nextX = clamp(event.getX() - dragOffsetX, 10, getWidth() - cover.width - 10);
                    double nextY = clamp(event.getY() - dragOffsetY, 10, getHeight() - cover.height - 10);
                    Rectangle2D nextCover = new Rectangle2D.Double(nextX, nextY, cover.width, cover.height);
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!nextCover.intersects(characterBounds())` 成立后进入代码块。
                    if (!nextCover.intersects(characterBounds())) {
                        cover.x = nextX;
                        cover.y = nextY;
                    }
                }

                @Override
                /**
                 * 功能：处理鼠标释放事件。
                 * 实现方式：结束拖动状态，避免后续鼠标移动继续影响对象。
                 */
                public void mouseReleased(MouseEvent event) {
                    draggingCover = false;
                }
            };
            addMouseListener(mouseAdapter);
            addMouseMotionListener(mouseAdapter);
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
            ensureCoverPosition();
            updateHorizontalMovement();
            updateGroundSupport();
            updateVerticalMovement();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `characterBounds().intersects(flagBounds())` 成立后进入代码块。
            if (characterBounds().intersects(flagBounds())) {
                finished = true;
                stopGame();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(LevelThreeFrame.this::completeLevel);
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

            double nextPlayerX = Math.max(26, Math.min(getWidth() - 26, playerX + movement));
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D obstacle : obstacleBounds()` 的循环规则逐次执行代码块。
            for (Rectangle2D obstacle : obstacleBounds()) {
                Rectangle2D nextBounds = characterBounds(nextPlayerX, playerLift);
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!nextBounds.intersects(obstacle)` 成立后进入代码块。
                if (!nextBounds.intersects(obstacle)) {
                    continue;
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `movement > 0` 成立后进入代码块。
                if (movement > 0) {
                    nextPlayerX = obstacle.getMinX() - 18;
                } else {
                    // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                    nextPlayerX = obstacle.getMaxX() + 18;
                }
            }
            playerX = Math.max(26, Math.min(getWidth() - 26, nextPlayerX));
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
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D obstacle : obstacleBounds()` 的循环规则逐次执行代码块。
            for (Rectangle2D obstacle : obstacleBounds()) {
                if (horizontallyOverlaps(character, obstacle)
                        && Math.abs(character.getMaxY() - obstacle.getMinY()) < 0.1) {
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
                double blockingBottom = Double.NEGATIVE_INFINITY;
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D obstacle : obstacleBounds()` 的循环规则逐次执行代码块。
                for (Rectangle2D obstacle : obstacleBounds()) {
                    if (characterBounds().intersects(obstacle)
                            && previousBounds.getMinY() >= obstacle.getMaxY() - 0.1) {
                        blockingBottom = Math.max(blockingBottom, obstacle.getMaxY());
                    }
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `blockingBottom != Double.NEGATIVE_INFINITY` 成立后进入代码块。
                if (blockingBottom != Double.NEGATIVE_INFINITY) {
                    playerLift = baseline() - CHARACTER_HEIGHT - blockingBottom;
                    verticalVelocity = 0;
                }
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                double landingTop = Double.POSITIVE_INFINITY;
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Rectangle2D obstacle : obstacleBounds()` 的循环规则逐次执行代码块。
                for (Rectangle2D obstacle : obstacleBounds()) {
                    if (characterBounds().intersects(obstacle)
                            && previousBounds.getMaxY() <= obstacle.getMinY() + 0.1) {
                        landingTop = Math.min(landingTop, obstacle.getMinY());
                    }
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `landingTop != Double.POSITIVE_INFINITY` 成立后进入代码块。
                if (landingTop != Double.POSITIVE_INFINITY) {
                    playerLift = baseline() - landingTop;
                    verticalVelocity = 0;
                    onGround = true;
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
         * 功能：计算地面基准线。
         * 实现方式：根据当前面板高度减去底部留白得到人物站立基线。
         */
        private int baseline() {
            return getHeight() - 78;
        }

        /**
         * 功能：执行 brickX 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private int brickX() {
            return getWidth() / 2 - BRICK_SIZE / 2;
        }

        /**
         * 功能：执行 brickY 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private int brickY() {
            return baseline() - GOAL_HEIGHT_ABOVE_GROUND;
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
         * 功能：计算obstacleBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D[] obstacleBounds() {
            return new Rectangle2D[] {cover, brickBounds()};
        }

        /**
         * 功能：计算brickBounds对应的矩形区域。
         * 实现方式：根据坐标、尺寸和面板状态返回 Rectangle2D。
         */
        private Rectangle2D brickBounds() {
            return new Rectangle2D.Double(brickX(), brickY(), BRICK_SIZE, BRICK_SIZE);
        }

        /**
         * 功能：判断两个矩形水平是否重叠。
         * 实现方式：比较左右边界，供落地、顶砖和站立判断使用。
         */
        private boolean horizontallyOverlaps(Rectangle2D first, Rectangle2D second) {
            return first.getMaxX() > second.getMinX() && first.getMinX() < second.getMaxX();
        }

        /**
         * 功能：计算旗帜碰撞区域。
         * 实现方式：根据旗帜 x 坐标和地面基线返回通关触发矩形。
         */
        private Rectangle2D flagBounds() {
            int poleX = brickX() + BRICK_SIZE / 2;
            return new Rectangle2D.Double(poleX - 8, brickY() - BRICK_SIZE, BRICK_SIZE, BRICK_SIZE);
        }

        /**
         * 功能：确保ensureCoverPosition对应资源可用。
         * 实现方式：检查当前状态，必要时重新初始化或刷新缓存。
         */
        private void ensureCoverPosition() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `coverInitialized || getWidth() <= 0 || getHeight(...` 成立后进入代码块。
            if (coverInitialized || getWidth() <= 0 || getHeight() <= 0) {
                return;
            }
            cover.width = Math.min(COVER_WIDTH, getWidth() - 40);
            cover.height = BRICK_SIZE * 3 + COVER_PADDING * 2;
            cover.x = (getWidth() - cover.width) / 2.0;
            cover.y = Math.max(42, brickY() - BRICK_SIZE * 2 - COVER_PADDING);
            coverInitialized = true;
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
            g.drawLine(36, baseline(), getWidth() - 36, baseline());
            paintGoal(g);
            paintHint(g);
            g.dispose();
        }

        /**
         * 功能：绘制paintGoal对应的界面元素。
         * 实现方式：使用 Graphics2D 绘制图形、图片或文字。
         */
        private void paintGoal(Graphics2D g) {
            int x = brickX();
            int y = brickY();
            int poleX = x + BRICK_SIZE / 2;

            g.drawRect(x, y, BRICK_SIZE, BRICK_SIZE);
            g.drawLine(x, y + BRICK_SIZE / 2, x + BRICK_SIZE, y + BRICK_SIZE / 2);
            g.drawLine(x + BRICK_SIZE / 2, y, x + BRICK_SIZE / 2, y + BRICK_SIZE);
            GameAssets.drawFlag(g, poleX, y, BRICK_SIZE * 2);
        }

        /**
         * 功能：绘制人物角色。
         * 实现方式：根据死亡、跳跃、行走状态选择不同角色绘制方式。
         */
        private void paintCharacter(Graphics2D g) {
            int y = baseline() - (int) Math.round(playerLift);
            GameAssets.drawCharacter(g, (int) Math.round(playerX), y, !onGround, moveLeft || moveRight);
        }

        /**
         * 功能：绘制paintCover对应的界面元素。
         * 实现方式：使用 Graphics2D 绘制图形、图片或文字。
         */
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
}
