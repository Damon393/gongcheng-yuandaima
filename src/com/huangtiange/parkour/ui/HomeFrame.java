package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.huangtiange.parkour.dao.ProgressDao;
import com.huangtiange.parkour.model.LevelProgress;
import com.huangtiange.parkour.model.User;

/**
 * 功能：关卡选择主窗口。
 * 实现方式：读取用户进度、展示关卡卡片、处理翻页和打开具体关卡。
 */
public class HomeFrame extends JFrame {
    private static final int LEVELS_PER_PAGE = 3;
    private static final int COMING_SOON_PAGE = 2;

    private final User user;
    private final ProgressDao progressDao = new ProgressDao();
    private final LevelCardPanel[] levelCards = new LevelCardPanel[LevelProgress.MAX_LEVEL];
    private final JLabel progressLabel = new JLabel();
    private final JLabel pageLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel comingSoonLabel = new JLabel("敬请期待", SwingConstants.CENTER);
    private final JPanel cardsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 0));
    private final JButton previousPageButton = AppTheme.createButton("<");
    private final JButton nextPageButton = AppTheme.createButton(">");
    private int currentPage;

    /**
     * 功能：执行 HomeFrame 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public HomeFrame(User user) {
        this.user = user;
        initialize();
        refreshProgress();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setTitle("小游戏 - 关卡选择");
        setSize(new Dimension(1080, 760));
        setMinimumSize(new Dimension(960, 680));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setJMenuBar(createMenuBar());
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(AppTheme.PAPER);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.PAPER);
        header.setBorder(BorderFactory.createEmptyBorder(28, 44, 10, 44));
        JLabel title = new JLabel("小游戏  /  选择关卡");
        title.setFont(AppTheme.TITLE_FONT);
        header.add(title, BorderLayout.WEST);
        JLabel userLabel = new JLabel("当前用户：" + user.getUsername(), SwingConstants.RIGHT);
        userLabel.setForeground(AppTheme.MUTED);
        header.add(userLabel, BorderLayout.EAST);
        getContentPane().add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setBackground(AppTheme.PAPER);
        center.setBorder(BorderFactory.createEmptyBorder(34, 44, 30, 44));

        cardsPanel.setBackground(AppTheme.PAPER);
        comingSoonLabel.setFont(new Font("SansSerif", Font.BOLD, 54));
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < levelCards.length; index++` 的循环规则逐次执行代码块。
        for (int index = 0; index < levelCards.length; index++) {
            final int level = index + 1;
            levelCards[index] = new LevelCardPanel(level, () -> openLevel(level));
        }

        JPanel cardsHolder = new JPanel(new GridBagLayout());
        cardsHolder.setBackground(AppTheme.PAPER);
        cardsHolder.add(cardsPanel);

        JPanel pageArea = new JPanel(new BorderLayout(18, 0));
        pageArea.setBackground(AppTheme.PAPER);
        previousPageButton.setFont(new Font("SansSerif", Font.BOLD, 28));
        previousPageButton.addActionListener(event -> showPage(currentPage - 1));
        nextPageButton.setFont(new Font("SansSerif", Font.BOLD, 28));
        nextPageButton.addActionListener(event -> showPage(currentPage + 1));
        pageArea.add(previousPageButton, BorderLayout.WEST);
        pageArea.add(cardsHolder, BorderLayout.CENTER);
        pageArea.add(nextPageButton, BorderLayout.EAST);
        center.add(pageArea, BorderLayout.CENTER);

        JPanel progressPanel = new JPanel(new BorderLayout());
        progressPanel.setBackground(AppTheme.PAPER);
        progressLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        pageLabel.setForeground(AppTheme.MUTED);
        progressPanel.add(progressLabel, BorderLayout.WEST);
        progressPanel.add(pageLabel, BorderLayout.EAST);
        center.add(progressPanel, BorderLayout.SOUTH);
        getContentPane().add(center, BorderLayout.CENTER);
        showPage(0);
    }

    /**
     * 功能：创建菜单栏。
     * 实现方式：组装菜单项并绑定刷新、静音、退出、关于等事件。
     */
    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu gameMenu = new JMenu("游戏");
        JCheckBoxMenuItem muteItem = new JCheckBoxMenuItem("静音", AppSoundSettings.isMuted());
        muteItem.addActionListener(event -> AppSoundSettings.setMuted(muteItem.isSelected()));
        JMenuItem refreshItem = new JMenuItem("刷新关卡状态");
        refreshItem.addActionListener(event -> refreshProgress());
        JMenuItem logoutItem = new JMenuItem("退出登录");
        logoutItem.addActionListener(event -> logout());
        JMenuItem exitItem = new JMenuItem("退出软件");
        exitItem.addActionListener(event -> System.exit(0));
        gameMenu.add(muteItem);
        gameMenu.addSeparator();
        gameMenu.add(refreshItem);
        gameMenu.addSeparator();
        gameMenu.add(logoutItem);
        gameMenu.add(exitItem);

        JMenu helpMenu = new JMenu("帮助");
        JMenuItem aboutItem = new JMenuItem("关于");
        aboutItem.addActionListener(event -> new AboutDialog(this).setVisible(true));
        helpMenu.add(aboutItem);

        menuBar.add(gameMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    /**
     * 功能：刷新关卡进度显示。
     * 实现方式：从 ProgressDao 读取进度并更新每个关卡卡片状态。
     */
    private void refreshProgress() {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            LevelProgress progress = progressDao.findByUserId(user.getId());
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `LevelCardPanel levelCard : levelCards` 的循环规则逐次执行代码块。
            for (LevelCardPanel levelCard : levelCards) {
                levelCard.updateState(progress.getUnlockedLevel(), progress.getCompletedLevel());
            }
            progressLabel.setText(
                    "进度：已完成 " + progress.getCompletedLevel() + " / " + LevelProgress.MAX_LEVEL
                            + "    |    当前已解锁至关卡 " + progress.getUnlockedLevel()
            );
        } catch (SQLException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException exception` 后执行错误提示、回滚或兜底处理。
            JOptionPane.showMessageDialog(this, "无法读取关卡进度：" + exception.getMessage(), "数据库错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 功能：打开指定关卡。
     * 实现方式：根据关卡编号创建对应 JFrame，并传入返回关卡选择页的回调。
     */
    private void openLevel(int level) {
        setVisible(false);
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `level == 2` 成立后进入代码块。
            if (level == 2) {
                new LevelTwoFrame(user, this::returnFromLevel).setVisible(true);
            } else if (level == 3) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `level == 3` 是否成立。
                new LevelThreeFrame(user, this::returnFromLevel).setVisible(true);
            } else if (level == 4) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `level == 4` 是否成立。
                new LevelFourFrame(user, this::returnFromLevel).setVisible(true);
            } else if (level == 5) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `level == 5` 是否成立。
                new LevelFiveFrame(user, this::returnFromLevel).setVisible(true);
            } else if (level == 6) {
                // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `level == 6` 是否成立。
                new LevelSixFrame(user, this::returnFromLevel).setVisible(true);
            } else {
                // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
                new GamePlaceholderFrame(user, level, this::returnFromLevel).setVisible(true);
            }
        } catch (RuntimeException | LinkageError exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `RuntimeException | LinkageError exception` 后执行错误提示、回滚或兜底处理。
            setVisible(true);
            toFront();
            JOptionPane.showMessageDialog(
                    this,
                    "无法打开第 " + level + " 关：" + exception.getMessage()
                            + "\n请在 Eclipse 中刷新工程后重新运行。",
                    "关卡加载失败",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * 功能：切换关卡选择页。
     * 实现方式：修改 currentPage，重新添加当前页卡片并调用 revalidate/repaint 刷新。
     */
    private void showPage(int page) {
        int maximumPage = COMING_SOON_PAGE;
        currentPage = Math.max(0, Math.min(maximumPage, page));
        cardsPanel.removeAll();
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `currentPage == COMING_SOON_PAGE` 成立后进入代码块。
        if (currentPage == COMING_SOON_PAGE) {
            cardsPanel.add(comingSoonLabel);
            pageLabel.setText("后续关卡");
        } else {
            // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
            int firstLevelIndex = currentPage * LEVELS_PER_PAGE;
            for (int index = firstLevelIndex;
                 index < Math.min(firstLevelIndex + LEVELS_PER_PAGE, levelCards.length);
                 index++) {
                cardsPanel.add(levelCards[index]);
            }
            int startLevel = firstLevelIndex + 1;
            int endLevel = Math.min(firstLevelIndex + LEVELS_PER_PAGE, levelCards.length);
            pageLabel.setText("关卡 " + startLevel + " - " + endLevel);
        }
        previousPageButton.setVisible(currentPage > 0);
        nextPageButton.setVisible(currentPage < maximumPage);
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    /**
     * 功能：从关卡返回选择页。
     * 实现方式：刷新进度后重新显示并置顶关卡选择窗口。
     */
    private void returnFromLevel() {
        refreshProgress();
        setVisible(true);
        toFront();
    }

    /**
     * 功能：退出当前账号。
     * 实现方式：重新显示登录窗口并释放当前主页窗口。
     */
    private void logout() {
        new LoginFrame().setVisible(true);
        dispose();
    }
}
