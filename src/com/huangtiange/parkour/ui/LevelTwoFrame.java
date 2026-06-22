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
 * 功能：第二关射击窗口。
 * 实现方式：组织第二关射击玩法、倒计时、通关失败流程和返回逻辑。
 */
public class LevelTwoFrame extends JFrame {
    private static final int LEVEL = 2;

    private final User user;
    private final Runnable returnCallback;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelTwoGamePanel gamePanel = new LevelTwoGamePanel();
    private boolean returned;

    /**
     * 功能：执行 LevelTwoFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelTwoFrame(User user, Runnable returnCallback) {
        this.user = user;
        this.returnCallback = returnCallback;
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 第2关");
        setSize(new Dimension(1240, 780));
        setMinimumSize(new Dimension(1050, 680));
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

        JLabel levelLabel = new JLabel("第 2 关", SwingConstants.RIGHT);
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
                    "恭喜通关！\n第 3 关已经解锁。",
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
                "时间截止",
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
     * 功能：第二关核心游戏面板。
     * 实现方式：用键盘移动武器、鼠标发射子弹、定时器检测子弹与敌人碰撞。
     */
    private final class LevelTwoGamePanel extends JPanel {
        private static final int START_SECONDS = 8;
        private static final int CLOCK_MAX_HEALTH = 3;
        private static final int ANIMATION_DELAY_MILLISECONDS = 20;
        private static final double FRAME_SCALE = ANIMATION_DELAY_MILLISECONDS / 16.0;
        private static final double WEAPON_SPEED = 7.0;
        private static final double BULLET_SPEED = 13.0;
        private static final int[] ENEMY_COUNTS_FROM_TOP = {9, 7, 5, 3, 1};
        private static final BasicStroke NORMAL_STROKE =
                new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private static final BasicStroke DESTROYED_CLOCK_STROKE = new BasicStroke(4f);
        private static final Font RULE_FONT = new Font("SansSerif", Font.BOLD, 22);
        private static final Font VALUE_FONT = new Font("SansSerif", Font.BOLD, 58);
        private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 20);
        private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 13);
        private static final Font CLOCK_HEALTH_FONT = new Font("SansSerif", Font.PLAIN, 14);

        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Bullet> bullets = new ArrayList<>();
        private final Timer animationTimer;
        private final Timer countdownTimer;
        private final BufferedImage enemySprite = createEnemySprite();

        private double weaponX = 620;
        private int secondsLeft = START_SECONDS;
        private int clockHealth = CLOCK_MAX_HEALTH;
        private boolean moveLeft;
        private boolean moveRight;
        private boolean clockDestroyed;
        private boolean paused;
        private boolean finished;
        private BufferedImage staticLayer;
        private int staticLayerWidth = -1;
        private int staticLayerHeight = -1;

        /**
         * 功能：执行 LevelTwoGamePanel 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        LevelTwoGamePanel() {
            setBackground(AppTheme.PAPER);
            setFocusable(true);
            initializeEnemies();
            installKeyboardControls();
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
            addMouseListener(new MouseAdapter() {
                @Override
                /**
                 * 功能：处理鼠标按下事件。
                 * 实现方式：根据点击位置触发射击、拖动或选择逻辑。
                 */
                public void mousePressed(MouseEvent event) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `SwingUtilities.isLeftMouseButton(event)` 成立后进入代码块。
                    if (SwingUtilities.isLeftMouseButton(event)) {
                        fireSingleBullet();
                    }
                }
            });

            animationTimer = new Timer(ANIMATION_DELAY_MILLISECONDS, event -> updateGame());
            animationTimer.setCoalesce(true);
            animationTimer.setInitialDelay(0);
            countdownTimer = new Timer(1000, event -> updateCountdown());
        }

        /**
         * 功能：开始或继续游戏。
         * 实现方式：清空输入状态，启动 Swing Timer，并请求键盘焦点。
         */
        void startGame() {
            clearMovementState();
            animationTimer.start();
            countdownTimer.start();
            focusGame();
        }

        /**
         * 功能：停止游戏。
         * 实现方式：清空输入状态并停止所有相关 Timer。
         */
        void stopGame() {
            clearMovementState();
            animationTimer.stop();
            countdownTimer.stop();
        }

        /**
         * 功能：重置关卡状态。
         * 实现方式：恢复角色、陷阱、子弹或旗帜等初始状态，并重新启动 Timer。
         */
        void resetGame() {
            enemies.clear();
            bullets.clear();
            secondsLeft = START_SECONDS;
            clockHealth = CLOCK_MAX_HEALTH;
            clockDestroyed = false;
            paused = false;
            finished = false;
            clearMovementState();
            initializeEnemies();
            animationTimer.start();
            countdownTimer.start();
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
                clearMovementState();
            }
        }

        /**
         * 功能：执行 initializeEnemies 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        private void initializeEnemies() {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int row = 0; row < ENEMY_COUNTS_FROM_TOP.length; ...` 的循环规则逐次执行代码块。
            for (int row = 0; row < ENEMY_COUNTS_FROM_TOP.length; row++) {
                int count = ENEMY_COUNTS_FROM_TOP[row];
                // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int column = 0; column < count; column++` 的循环规则逐次执行代码块。
                for (int column = 0; column < count; column++) {
                    enemies.add(new Enemy(column, count, row));
                }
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
         * 功能：发射第二关子弹。
         * 实现方式：在武器位置创建 Bullet 对象并加入子弹列表。
         */
        private void fireSingleBullet() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused || finished` 成立后进入代码块。
            if (paused || finished) {
                return;
            }
            bullets.add(new Bullet((int) Math.round(weaponX), getHeight() - 62));
            AppAudio.playEffect(AppAudio.Effect.SHOT);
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
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveLeft` 成立后进入代码块。
            if (moveLeft) {
                weaponX -= WEAPON_SPEED * FRAME_SCALE;
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `moveRight` 成立后进入代码块。
            if (moveRight) {
                weaponX += WEAPON_SPEED * FRAME_SCALE;
            }
            weaponX = Math.max(24.0, Math.min(getWidth() - 24.0, weaponX));

            updateBullets();
            repaint();
        }

        /**
         * 功能：更新第二关倒计时。
         * 实现方式：每秒减少剩余时间，时间用完且敌人未清空时判定失败。
         */
        private void updateCountdown() {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `paused || finished || clockDestroyed` 成立后进入代码块。
            if (paused || finished || clockDestroyed) {
                return;
            }
            secondsLeft--;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `secondsLeft <= 0 && !enemies.isEmpty()` 成立后进入代码块。
            if (secondsLeft <= 0 && !enemies.isEmpty()) {
                finished = true;
                stopGame();
                SwingUtilities.invokeLater(LevelTwoFrame.this::failLevel);
            }
        }

        /**
         * 功能：更新子弹列表。
         * 实现方式：移动子弹、检测命中敌人或时钟，并移除已消耗子弹。
         */
        private void updateBullets() {
            Iterator<Bullet> bulletIterator = bullets.iterator();
            // 功能：在条件满足期间重复执行逻辑；实现方式：每轮判断 `bulletIterator.hasNext()` 后继续或退出循环。
            while (bulletIterator.hasNext()) {
                Bullet bullet = bulletIterator.next();
                bullet.y -= BULLET_SPEED * FRAME_SCALE;
                boolean consumed = hitEnemy(bullet);
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!consumed` 成立后进入代码块。
                if (!consumed) {
                    consumed = hitClock(bullet);
                }
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `consumed || bullet.y < -12` 成立后进入代码块。
                if (consumed || bullet.y < -12) {
                    bulletIterator.remove();
                }
            }
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `enemies.isEmpty() && !finished` 成立后进入代码块。
            if (enemies.isEmpty() && !finished) {
                finished = true;
                stopGame();
                AppAudio.playEffect(AppAudio.Effect.SUCCESS);
                LevelCompletionDelay.run(LevelTwoFrame.this::completeLevel);
            }
        }

        /**
         * 功能：检测子弹是否击中敌人。
         * 实现方式：遍历敌人列表，用矩形相交判断命中并删除敌人。
         */
        private boolean hitEnemy(Bullet bullet) {
            Iterator<Enemy> enemyIterator = enemies.iterator();
            // 功能：在条件满足期间重复执行逻辑；实现方式：每轮判断 `enemyIterator.hasNext()` 后继续或退出循环。
            while (enemyIterator.hasNext()) {
                Enemy enemy = enemyIterator.next();
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `enemy.bounds(this).intersects(bullet.bounds())` 成立后进入代码块。
                if (enemy.bounds(this).intersects(bullet.bounds())) {
                    enemyIterator.remove();
                    AppAudio.playEffect(AppAudio.Effect.HIT);
                    return true;
                }
            }
            return false;
        }

        /**
         * 功能：检测子弹是否击中闹钟。
         * 实现方式：用子弹和闹钟区域碰撞减少闹钟血量。
         */
        private boolean hitClock(Bullet bullet) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `clockDestroyed || !clockBounds().intersects(bulle...` 成立后进入代码块。
            if (clockDestroyed || !clockBounds().intersects(bullet.bounds())) {
                return false;
            }
            clockHealth--;
            AppAudio.playEffect(AppAudio.Effect.HIT);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `clockHealth <= 0` 成立后进入代码块。
            if (clockHealth <= 0) {
                clockDestroyed = true;
            }
            return true;
        }

        /**
         * 功能：计算闹钟区域。
         * 实现方式：根据面板宽度和固定尺寸返回闹钟碰撞矩形。
         */
        private Rectangle2D clockBounds() {
            int areaWidth = getWidth() / 5;
            double centerX = getWidth() - areaWidth / 2.0;
            return new Rectangle2D.Double(centerX - 52, 160, 104, 118);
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

            int areaWidth = getWidth() / 5;
            int leftDivider = areaWidth;
            int rightDivider = areaWidth * 4;
            paintRuleValues(g, leftDivider);
            paintEnemies(g);
            paintClockValues(g, rightDivider, getWidth());
            paintWeapon(g);
            paintBullets(g);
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
            int areaWidth = getWidth() / 5;
            int leftDivider = areaWidth;
            int rightDivider = areaWidth * 4;
            g.drawLine(leftDivider, 0, leftDivider, getHeight());
            g.drawLine(rightDivider, 0, rightDivider, getHeight());
            int rulesCenterX = leftDivider / 2;
            g.setFont(RULE_FONT);
            drawCentered(g, "在 8 秒内", rulesCenterX, 170);
            drawCentered(g, "干掉所有敌人", rulesCenterX, 207);
            g.setFont(LABEL_FONT);
            drawCentered(g, "剩余敌人数", rulesCenterX, 430);
            int clockCenterX = (rightDivider + getWidth()) / 2;
            paintAlarmClockBase(g, clockCenterX, 215);
            g.setFont(HINT_FONT);
            g.setColor(AppTheme.MUTED);
            drawCentered(g, "A / D 左右移动    鼠标左键单发射击", (leftDivider + rightDivider) / 2, getHeight() - 18);
            g.dispose();
        }

        /**
         * 功能：绘制第二关规则提示。
         * 实现方式：在规则区域绘制需要击败的目标数量等说明。
         */
        private void paintRuleValues(Graphics2D g, int rightBoundary) {
            int centerX = rightBoundary / 2;
            g.setFont(VALUE_FONT);
            drawCentered(g, String.valueOf(enemies.size()), centerX, 380);
        }

        /**
         * 功能：绘制敌人列表。
         * 实现方式：遍历敌人对象并调用其 paint 方法绘制。
         */
        private void paintEnemies(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Enemy enemy : enemies` 的循环规则逐次执行代码块。
            for (Enemy enemy : enemies) {
                enemy.paint(g, this);
            }
        }

        /**
         * 功能：绘制闹钟数值。
         * 实现方式：绘制倒计时和闹钟血量提示。
         */
        private void paintClockValues(Graphics2D g, int leftBoundary, int rightBoundary) {
            int centerX = (leftBoundary + rightBoundary) / 2;
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `clockDestroyed` 成立后进入代码块。
            if (clockDestroyed) {
                paintDestroyedClockMark(g, centerX, 215);
            }
            g.setFont(VALUE_FONT);
            drawCentered(g, String.valueOf(secondsLeft), centerX, 395);
            g.setFont(LABEL_FONT);
            drawCentered(g, clockDestroyed ? "时间已冻结" : "剩余时间", centerX, 440);

            g.setFont(CLOCK_HEALTH_FONT);
           
        }

        /**
         * 功能：绘制闹钟主体。
         * 实现方式：用椭圆、线段和文字绘制闹钟图形。
         */
        private void paintAlarmClockBase(Graphics2D g, int centerX, int centerY) {
            int radius = 50;
            g.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
            g.drawLine(centerX, centerY, centerX, centerY - 30);
            g.drawLine(centerX, centerY, centerX - 25, centerY + 22);
            g.drawLine(centerX - 34, centerY - 43, centerX - 61, centerY - 67);
            g.drawLine(centerX + 34, centerY - 43, centerX + 61, centerY - 67);
            g.drawArc(centerX - 75, centerY - 81, 38, 30, 15, 165);
            g.drawArc(centerX + 37, centerY - 81, 38, 30, 0, 165);
            g.drawLine(centerX - 31, centerY + 42, centerX - 48, centerY + 67);
            g.drawLine(centerX + 31, centerY + 42, centerX + 48, centerY + 67);
        }

        /**
         * 功能：绘制闹钟击毁标记。
         * 实现方式：在闹钟上绘制叉号表示计时停止。
         */
        private void paintDestroyedClockMark(Graphics2D g, int centerX, int centerY) {
            g.setStroke(DESTROYED_CLOCK_STROKE);
            g.drawLine(centerX - 62, centerY - 62, centerX + 62, centerY + 62);
            g.drawLine(centerX + 62, centerY - 62, centerX - 62, centerY + 62);
            g.setStroke(NORMAL_STROKE);
        }

        /**
         * 功能：绘制玩家武器。
         * 实现方式：根据 weaponX 和基线位置绘制炮台或武器形状。
         */
        private void paintWeapon(Graphics2D g) {
            int baseline = getHeight() - 34;
            int centerX = (int) Math.round(weaponX);
            g.drawRect(centerX - 22, baseline - 18, 44, 18);
            g.drawLine(centerX, baseline - 18, centerX, baseline - 42);
            g.drawLine(centerX - 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX + 8, baseline - 34, centerX, baseline - 46);
            g.drawLine(centerX - 22, baseline, centerX - 30, baseline + 8);
            g.drawLine(centerX + 22, baseline, centerX + 30, baseline + 8);
        }

        /**
         * 功能：绘制子弹。
         * 实现方式：遍历子弹列表并绘制每颗子弹。
         */
        private void paintBullets(Graphics2D g) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Bullet bullet : bullets` 的循环规则逐次执行代码块。
            for (Bullet bullet : bullets) {
                g.fillOval(bullet.x - 4, (int) Math.round(bullet.y) - 9, 8, 16);
            }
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
         * 功能：创建敌人图像。
         * 实现方式：用 BufferedImage 和 Graphics2D 预绘制敌人图形用于复用。
         */
        private BufferedImage createEnemySprite() {
            BufferedImage sprite = new BufferedImage(Enemy.SIZE, Enemy.SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sprite.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(AppTheme.INK);
            g.setStroke(NORMAL_STROKE);
            g.drawOval(0, 0, Enemy.SIZE - 1, Enemy.SIZE - 1);
            g.drawLine(8, 11, 13, 16);
            g.drawLine(13, 11, 8, 16);
            g.drawLine(21, 11, 26, 16);
            g.drawLine(26, 11, 21, 16);
            g.drawLine(8, 25, 12, 21);
            g.drawLine(12, 21, 16, 25);
            g.drawLine(16, 25, 20, 21);
            g.drawLine(20, 21, 24, 25);
            g.dispose();
            return sprite;
        }
    }

    /**
     * 功能：第二关敌人对象。
     * 实现方式：保存敌人所在行列，并按面板尺寸计算绘制和碰撞位置。
     */
    private static final class Enemy {
        private static final int SIZE = 34;
        private static final int MAX_ROW_COUNT = 9;
        private final int column;
        private final int rowCount;
        private final int row;

        /**
         * 功能：执行 Enemy 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        Enemy(int column, int rowCount, int row) {
            this.column = column;
            this.rowCount = rowCount;
            this.row = row;
        }

        /**
         * 功能：计算对象碰撞区域。
         * 实现方式：根据对象坐标、尺寸和面板状态返回 Rectangle2D。
         */
        Rectangle2D bounds(LevelTwoGamePanel panel) {
            int areaWidth = panel.getWidth() / 5;
            double center = areaWidth + areaWidth * 3 / 2.0;
            double spacing = Math.min(74, (areaWidth * 3 - SIZE * 2.0) / (MAX_ROW_COUNT - 1));
            double centerX = center + (column - (rowCount - 1) / 2.0) * spacing;
            double centerY = 68 + row * 57;
            return new Rectangle2D.Double(centerX - SIZE / 2.0, centerY - SIZE / 2.0, SIZE, SIZE);
        }

        /**
         * 功能：绘制paint对应的界面元素。
         * 实现方式：使用 Graphics2D 绘制图形、图片或文字。
         */
        void paint(Graphics2D g, LevelTwoGamePanel panel) {
            Rectangle2D bounds = bounds(panel);
            int x = (int) bounds.getX();
            int y = (int) bounds.getY();
            g.drawImage(panel.enemySprite, x, y, null);
        }
    }

    /**
     * 功能：第二关子弹对象。
     * 实现方式：保存子弹坐标并提供矩形碰撞区域。
     */
    private static final class Bullet {
        private final int x;
        private double y;

        /**
         * 功能：执行 Bullet 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        Bullet(int x, int y) {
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
}
