package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * 功能：关卡卡片组件。
 * 实现方式：显示单个关卡状态，并根据解锁/完成情况控制按钮文字和可用状态。
 */
public class LevelCardPanel extends JPanel {
    private final int level;
    private final JLabel statusLabel = new JLabel("", SwingConstants.CENTER);
    private final JButton actionButton = AppTheme.createButton("进入关卡");

    /**
     * 功能：执行 LevelCardPanel 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelCardPanel(int level, Runnable action) {
        this.level = level;
        initialize(action);
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize(Runnable action) {
        setLayout(new BorderLayout(8, 18));
        setBackground(AppTheme.PANEL);
        setPreferredSize(new Dimension(250, 250));
        setMinimumSize(new Dimension(250, 250));
        setMaximumSize(new Dimension(250, 250));
        setBorder(BorderFactory.createCompoundBorder(
                AppTheme.LINE_BORDER,
                BorderFactory.createEmptyBorder(28, 22, 22, 22)
        ));

        JLabel titleLabel = new JLabel("关卡 0" + level, SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 26));
        add(titleLabel, BorderLayout.NORTH);

        add(statusLabel, BorderLayout.CENTER);

        actionButton.addActionListener(event -> action.run());
        add(actionButton, BorderLayout.SOUTH);
    }

    /**
     * 功能：更新关卡卡片状态。
     * 实现方式：根据解锁和完成进度修改按钮可用性、按钮文字和状态文字。
     */
    public void updateState(int unlockedLevel, int completedLevel) {
        boolean unlocked = level <= unlockedLevel;
        boolean completed = level <= completedLevel;
        boolean playable = unlocked || completed;
        actionButton.setEnabled(playable);
        actionButton.setText(completed ? "再次挑战" : (unlocked ? "进入关卡" : "尚未解锁"));
        statusLabel.setForeground(completed ? AppTheme.SUCCESS : AppTheme.MUTED);
        statusLabel.setText(completed ? "✓ 已完成，可重复游玩" : (unlocked ? "○ 可以挑战" : "— LOCKED —"));
    }
}
