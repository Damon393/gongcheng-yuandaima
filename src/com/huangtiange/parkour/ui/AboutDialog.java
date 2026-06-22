package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * 功能：关于信息弹窗。
 * 实现方式：使用 JDialog 展示课程设计、作者和技术栈说明。
 */
public class AboutDialog extends JDialog {
    /**
     * 功能：执行 AboutDialog 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public AboutDialog(Window owner) {
        super(owner, "关于小游戏", Dialog.ModalityType.APPLICATION_MODAL);
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setSize(new Dimension(420, 360));
        setResizable(false);
        setLocationRelativeTo(getOwner());
        getContentPane().setBackground(AppTheme.PAPER);
        getContentPane().setLayout(new BorderLayout(18, 18));

        JLabel title = new JLabel("小游戏  MINI GAME", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setBorder(BorderFactory.createEmptyBorder(24, 10, 0, 10));
        getContentPane().add(title, BorderLayout.NORTH);

        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 0, 8));
        infoPanel.setBackground(AppTheme.PAPER);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
                AppTheme.LINE_BORDER,
                BorderFactory.createEmptyBorder(18, 24, 18, 24)
        ));
        infoPanel.add(new JLabel("软件版本：1.0.0"));
        infoPanel.add(new JLabel("软件类型：横向线条风格跑酷游戏"));
        infoPanel.add(new JLabel("班级：24级计算机3班"));
        infoPanel.add(new JLabel("学号：244090309"));
        infoPanel.add(new JLabel("姓名：黄天戈"));

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(AppTheme.PAPER);
        center.setBorder(BorderFactory.createEmptyBorder(0, 28, 0, 28));
        center.add(infoPanel, BorderLayout.CENTER);
        getContentPane().add(center, BorderLayout.CENTER);

        JButton closeButton = AppTheme.createButton("关闭");
        closeButton.addActionListener(event -> dispose());
        JPanel footer = new JPanel();
        footer.setBackground(AppTheme.PAPER);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 10, 20, 10));
        footer.add(closeButton);
        getContentPane().add(footer, BorderLayout.SOUTH);
    }
}
