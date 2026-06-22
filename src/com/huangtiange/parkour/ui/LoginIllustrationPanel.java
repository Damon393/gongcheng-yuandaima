package com.huangtiange.parkour.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JPanel;

/**
 * 功能：登录插画面板。
 * 实现方式：在登录页绘制资源中的登录插图。
 */
public class LoginIllustrationPanel extends JPanel {
    /**
     * 功能：执行 LoginIllustrationPanel 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LoginIllustrationPanel() {
        setBackground(AppTheme.PAPER);
    }

    @Override
    /**
     * 功能：绘制当前面板。
     * 实现方式：调用 super 清屏后使用 Graphics2D 按当前状态绘制背景、角色和界面元素。
     */
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D graphics2d = (Graphics2D) graphics.create();
        GameAssets.drawLoginIllustration(graphics2d, getWidth(), getHeight());
        graphics2d.dispose();
    }
}
