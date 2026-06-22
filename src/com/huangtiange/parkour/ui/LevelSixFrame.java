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

/**
 * 功能：第六关窗口。
 * 实现方式：组织 Boss 关卡、血条拖动、子弹碰撞、成功失败流程和返回逻辑。
 */
public class LevelSixFrame extends JFrame {
    private static final int LEVEL = 6;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelSixGamePanel gamePanel = new LevelSixGamePanel();
    private boolean returned;

    /**
     * 功能：执行 LevelSixFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelSixFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第6关");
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

        JLabel levelLabel = new JLabel("第 6 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n后续关卡敬请期待。",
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
                "你被 Boss 淘汰了！",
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
     * 功能：第六关核心游戏面板。
     * 实现方式：用键盘移动武器、鼠标射击/拖血条、定时器更新 Boss 与子弹。
     */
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

        /**
         * 功能：执行 LevelSixGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelSixGamePanel() {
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
                    clearMovementState();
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
            clearMovementState();
            animationTimer.start();
            focusGame();
        }

        /**
         * 功能：停止游戏。
         * 实现方式：清空输入状态并停止所有相关 Timer。
         */
        void stopGame() {
            clearMovementState();
            animationTimer.stop();
        }

        /**
         * 功能：重置关卡状态。
         * 实现方式：恢复角色、陷阱、子弹或旗帜等初始状态，并重新启动 Timer。
         */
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
                draggingHealth = false;
                clearMovementState();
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
        }

        /**
         * 功能：安装鼠标控制。
         * 实现方式：通过 MouseAdapter 处理点击、拖动和释放等鼠标交互。
         */
        private void installMouseControls() {
            MouseAdapter adapter = new MouseAdapter() {
                @Override
                /**
                 * 功能：处理鼠标按下事件。
                 * 实现方式：根据点击位置触发射击、拖动或选择逻辑。
                 */
                public void mousePressed(MouseEvent event) {
                    focusGame();
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused || finished || !SwingUtilities.isLeftMouse...` 成立后进入代码块。
                    if (paused || finished || !SwingUtilities.isLeftMouseButton(event)) {
                        return;
                    }
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `expandedHealthBarBounds().contains(event.getPoint())` 成立后进入代码块。
                    if (expandedHealthBarBounds().contains(event.getPoint())) {
                        draggingHealth = true;
                        updateDraggedHealth(event.getY());
                    } else {
                        // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                        firePlayerBullet();
                    }
                }

                @Override
                /**
                 * 功能：处理鼠标拖动事件。
                 * 实现方式：持续更新被拖动对象或血条状态。
                 */
                public void mouseDragged(MouseEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `draggingHealth && !paused && !finished` 成立后进入代码块。
                    if (draggingHealth && !paused && !finished) {
                        updateDraggedHealth(event.getY());
                    }
                }

                @Override
                /**
                 * 功能：处理鼠标释放事件。
                 * 实现方式：结束拖动状态，避免后续鼠标移动继续影响对象。
                 */
                public void mouseReleased(MouseEvent event) {
                    draggingHealth = false;
                }
            };
            addMouseListener(adapter);
            addMouseMotionListener(adapter);
        }

        /**
         * 功能：发射玩家子弹。
         * 实现方式：在武器上方创建玩家子弹并播放射击音效。
         */
        private void firePlayerBullet() {
            playerBullets.add(new PlayerBullet((int) Math.round(weaponX), weaponBaseline() - 48));
            AppAudio.playEffect(AppAudio.Effect.SHOT);
        }

        /**
         * 功能：更新拖动血条后的血量。
         * 实现方式：把鼠标 y 坐标换算为血量比例，血量为 0 时通关。
         */
        private void updateDraggedHealth(int mouseY) {
            Rectangle2D bar = healthBarBounds();
            double relativePosition = (mouseY - bar.getMinY()) / bar.getHeight();
            healthRatio = Math.max(0, Math.min(1, 1 - relativePosition));
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `healthRatio <= 0.01` 成立后进入代码块。
            if (healthRatio <= 0.01) {
                healthRatio = 0;
                scheduleSuccess();
            }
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
         * 功能：更新一帧游戏状态。
         * 实现方式：由 Swing Timer 调用，依次处理移动、碰撞、陷阱、通关和重绘。
         */
        private void updateGame() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused || finished` 成立后进入代码块。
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

        /**
         * 功能：更新武器位置。
         * 实现方式：根据左右移动状态改变 weaponX 并限制在窗口范围内。
         */
        private void updateWeapon() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveLeft` 成立后进入代码块。
            if (moveLeft) {
                weaponX -= WEAPON_SPEED * FRAME_SCALE;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveRight` 成立后进入代码块。
            if (moveRight) {
                weaponX += WEAPON_SPEED * FRAME_SCALE;
            }
            weaponX = Math.max(34, Math.min(getWidth() - 34, weaponX));
        }

        /**
         * 功能：更新玩家子弹。
         * 实现方式：移动玩家子弹，碰到 Boss 或飞出屏幕后移除。
         */
        private void updatePlayerBullets() {
            Iterator<PlayerBullet> iterator = playerBullets.iterator();
            Rectangle2D boss = bossBounds();
            // 功能：在条件满足期间重复执行逻辑；实现方式：每轮判断 `iterator.hasNext()` 后继续或退出循环。
            while (iterator.hasNext()) {
                PlayerBullet bullet = iterator.next();
                bullet.y -= PLAYER_BULLET_SPEED * FRAME_SCALE;
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `bullet.bounds().intersects(boss) || bullet.y < -14` 成立后进入代码块。
                if (bullet.bounds().intersects(boss) || bullet.y < -14) {
                    iterator.remove();
                }
            }
        }

        /**
         * 功能：更新 Boss 发射节奏。
         * 实现方式：按冷却时间和难度决定是否发射一组 Boss 子弹。
         */
        private void updateBossFire() {
            fireCooldownMilliseconds -= ANIMATION_DELAY_MILLISECONDS;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `fireCooldownMilliseconds > 0` 成立后进入代码块。
            if (fireCooldownMilliseconds > 0) {
                return;
            }
            int difficulty = difficulty();
            fireBossVolley(difficulty);
            fireCooldownMilliseconds = Math.max(220, 620 - difficulty * 65);
        }

        /**
         * 功能：发射 Boss 子弹组。
         * 实现方式：按难度计算子弹数量、目标方向和速度向量。
         */
        private void fireBossVolley(int difficulty) {
            int bulletCount = 1 + difficulty;
            double originX = bossBounds().getCenterX();
            double originY = bossBounds().getMaxY() - 10;
            double spread = 68 + difficulty * 18;
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < bulletCount; index++` 的循环规则逐次执行代码块。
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

        /**
         * 功能：更新 Boss 子弹。
         * 实现方式：移动 Boss 子弹，碰到玩家武器时触发失败，飞出屏幕后移除。
         */
        private void updateBossBullets() {
            Iterator<BossBullet> iterator = bossBullets.iterator();
            Rectangle2D weapon = weaponBounds();
            // 功能：在条件满足期间重复执行逻辑；实现方式：每轮判断 `iterator.hasNext()` 后继续或退出循环。
            while (iterator.hasNext()) {
                BossBullet bullet = iterator.next();
                bullet.x += bullet.velocityX * FRAME_SCALE;
                bullet.y += bullet.velocityY * FRAME_SCALE;
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `bullet.bounds().intersects(weapon)` 成立后进入代码块。
                if (bullet.bounds().intersects(weapon)) {
                    iterator.remove();
                    scheduleFailure();
                    return;
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `bullet.x < -20 || bullet.x > getWidth() + 20 || b...` 成立后进入代码块。
                if (bullet.x < -20 || bullet.x > getWidth() + 20 || bullet.y > getHeight() + 20) {
                    iterator.remove();
                }
            }
        }

        /**
         * 功能：计算 Boss 当前难度。
         * 实现方式：根据已进行时间逐步提高难度并限制最大值。
         */
        private int difficulty() {
            return Math.min(MAX_DIFFICULTY, elapsedMilliseconds / 8_000);
        }

        /**
         * 功能：更新 Boss 移动。
         * 实现方式：让 Boss 水平往返移动，并维护浮动动画相位。
         */
        private void updateBossMovement() {
            ensureBossPosition();
            bossCenterX += BOSS_HORIZONTAL_SPEED * FRAME_SCALE * bossDirection;
            bossFloatPhase += BOSS_FLOAT_SPEED * FRAME_SCALE;

            double minimumCenterX = bossWidth() / 2.0 + 54;
            double maximumCenterX = getWidth() - bossWidth() / 2.0 - 154;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `bossCenterX <= minimumCenterX` 成立后进入代码块。
            if (bossCenterX <= minimumCenterX) {
                bossCenterX = minimumCenterX;
                bossDirection = 1;
            } else if (bossCenterX >= maximumCenterX) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `bossCenterX >= maximumCenterX` 是否成立。
                bossCenterX = maximumCenterX;
                bossDirection = -1;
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
            draggingHealth = false;
            stopGame();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.SUCCESS);
            LevelCompletionDelay.run(LevelSixFrame.this::completeLevel);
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
            stopGame();
            repaint();
            AppAudio.playEffect(AppAudio.Effect.DEATH);
            SwingUtilities.invokeLater(LevelSixFrame.this::failLevel);
        }

        /**
         * 功能：计算武器基线。
         * 实现方式：根据面板高度返回武器底部绘制位置。
         */
        private int weaponBaseline() {
            return getHeight() - 38;
        }

        /**
         * 功能：计算武器碰撞区域。
         * 实现方式：根据武器坐标和尺寸返回矩形碰撞框。
         */
        private Rectangle2D weaponBounds() {
            return new Rectangle2D.Double(weaponX - 30, weaponBaseline() - 48, 60, 56);
        }

        /**
         * 功能：计算 Boss 碰撞区域。
         * 实现方式：根据 Boss 中心位置、宽度和高度返回矩形区域。
         */
        private Rectangle2D bossBounds() {
            ensureBossPosition();
            int width = bossWidth();
            int height = BOSS_HEIGHT;
            double y = 88 + Math.sin(bossFloatPhase) * 14;
            return new Rectangle2D.Double(bossCenterX - width / 2.0, y, width, height);
        }

        /**
         * 功能：计算 Boss 宽度。
         * 实现方式：根据窗口宽度限制 Boss 图像的最大和最小宽度。
         */
        private int bossWidth() {
            return Math.min(300, getWidth() / 3);
        }

        /**
         * 功能：确保 Boss 初始位置。
         * 实现方式：在面板尺寸有效时设置 Boss 的初始中心坐标。
         */
        private void ensureBossPosition() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `Double.isNaN(bossCenterX) && getWidth() > 0` 成立后进入代码块。
            if (Double.isNaN(bossCenterX) && getWidth() > 0) {
                bossCenterX = getWidth() / 2.0;
            }
        }

        /**
         * 功能：计算血条区域。
         * 实现方式：根据窗口宽度和固定尺寸返回血条矩形。
         */
        private Rectangle2D healthBarBounds() {
            return new Rectangle2D.Double(getWidth() - 92, 104, 42, 410);
        }

        /**
         * 功能：计算扩展血条交互区域。
         * 实现方式：在原血条区域外扩一定距离，方便鼠标拖动命中。
         */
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
            paintBoss(g);
            paintHealthBar(g);
            paintWeapon(g);
            paintPlayerBullets(g);
            paintBossBullets(g);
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
            paintStaticHealthBar(g);
            paintHint(g);
            g.dispose();
        }

        /**
         * 功能：绘制 Boss。
         * 实现方式：根据当前 Boss 区域绘制缓存后的 Boss 图像。
         */
        private void paintBoss(Graphics2D g) {
            Rectangle2D bounds = bossBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            g.drawImage(bossSprite(width), x, y, null);
        }

        /**
         * 功能：生成 Boss 精灵图。
         * 实现方式：按目标宽度绘制并缓存 Boss 线稿图像。
         */
        private BufferedImage bossSprite(int width) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `bossSprite != null && bossSpriteWidth == width` 成立后进入代码块。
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

        /**
         * 功能：绘制静态血条外框。
         * 实现方式：绘制血条边框和分段线。
         */
        private void paintStaticHealthBar(Graphics2D g) {
            Rectangle2D bounds = healthBarBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            int height = (int) bounds.getHeight();
            int gap = 5;
            int segmentHeight = (height - gap * (HEALTH_SEGMENTS + 1)) / HEALTH_SEGMENTS;

            g.drawRect(x - 8, y - 8, width + 16, height + 16);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < HEALTH_SEGMENTS; index++` 的循环规则逐次执行代码块。
            for (int index = 0; index < HEALTH_SEGMENTS; index++) {
                int segmentY = y + gap + index * (segmentHeight + gap);
                g.drawRect(x + 4, segmentY, width - 8, segmentHeight);
            }
            paintHeart(g, x + width / 2, y + height + 55);
        }

        /**
         * 功能：绘制动态血量。
         * 实现方式：根据 healthRatio 填充血条并显示当前比例。
         */
        private void paintHealthBar(Graphics2D g) {
            Rectangle2D bounds = healthBarBounds();
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            int width = (int) bounds.getWidth();
            int height = (int) bounds.getHeight();
            int gap = 5;
            int segmentHeight = (height - gap * (HEALTH_SEGMENTS + 1)) / HEALTH_SEGMENTS;
            int visibleSegments = (int) Math.ceil(healthRatio * HEALTH_SEGMENTS);
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = HEALTH_SEGMENTS - visibleSegments; in...` 的循环规则逐次执行代码块。
            for (int index = HEALTH_SEGMENTS - visibleSegments; index < HEALTH_SEGMENTS; index++) {
                int segmentY = y + gap + index * (segmentHeight + gap);
                g.fillRect(x + 4, segmentY, width - 8, segmentHeight);
            }
            int handleY = y + (int) Math.round((1 - healthRatio) * height);
            g.setStroke(HEALTH_HANDLE_STROKE);
            g.drawLine(x - 15, handleY, x + width + 15, handleY);
            g.setStroke(NORMAL_STROKE);
        }

        /**
         * 功能：绘制心形图标。
         * 实现方式：用 Path2D 绘制血条旁的心形装饰。
         */
        private void paintHeart(Graphics2D g, int centerX, int centerY) {
            g.fillOval(centerX - 25, centerY - 18, 28, 28);
            g.fillOval(centerX - 3, centerY - 18, 28, 28);
            int[] xPoints = {centerX - 25, centerX + 25, centerX};
            int[] yPoints = {centerY - 2, centerY - 2, centerY + 30};
            g.fillPolygon(xPoints, yPoints, 3);
        }

        /**
         * 功能：绘制玩家武器。
         * 实现方式：根据 weaponX 和基线位置绘制炮台或武器形状。
         */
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

        /**
         * 功能：绘制玩家子弹。
         * 实现方式：遍历玩家子弹列表绘制圆形子弹。
         */
        private void paintPlayerBullets(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `PlayerBullet bullet : playerBullets` 的循环规则逐次执行代码块。
            for (PlayerBullet bullet : playerBullets) {
                g.fillOval(bullet.x - 4, (int) Math.round(bullet.y) - 9, 8, 16);
            }
        }

        /**
         * 功能：绘制 Boss 子弹。
         * 实现方式：遍历 Boss 子弹列表绘制圆形弹幕。
         */
        private void paintBossBullets(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `BossBullet bullet : bossBullets` 的循环规则逐次执行代码块。
            for (BossBullet bullet : bossBullets) {
                g.drawOval((int) bullet.x - 7, (int) bullet.y - 7, 14, 14);
            }
        }

        /**
         * 功能：绘制操作提示。
         * 实现方式：在面板底部显示当前关卡的按键或鼠标操作说明。
         */
        private void paintHint(Graphics2D g) {
            g.setFont(HINT_FONT);
            g.drawString("A / D 左右移动    鼠标左键单发射击", 30, getHeight() - 16);
        }
    }

    /**
     * 功能：第六关玩家子弹对象。
     * 实现方式：保存子弹坐标并提供矩形碰撞区域。
     */
    private static final class PlayerBullet {
        private final int x;
        private double y;

        /**
         * 功能：执行 PlayerBullet 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        PlayerBullet(int x, int y) {
            this.x = x;
            this.y = y;
        }

        /**
         * 功能：计算对象碰撞区域。
         * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
         */
        Rectangle2D bounds() {
            return new Rectangle2D.Double(x - 4, y - 9, 8, 16);
        }
    }

    /**
     * 功能：第六关 Boss 子弹对象。
     * 实现方式：保存子弹坐标和速度向量，并提供矩形碰撞区域。
     */
    private static final class BossBullet {
        private double x;
        private double y;
        private final double velocityX;
        private final double velocityY;

        /**
         * 功能：执行 BossBullet 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        BossBullet(double x, double y, double velocityX, double velocityY) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
        }

        /**
         * 功能：计算对象碰撞区域。
         * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
         */
        Rectangle2D bounds() {
            return new Rectangle2D.Double(x - 7, y - 7, 14, 14);
        }
    }
}
