package com.huangtiange.parkour.app;

import javax.swing.SwingUtilities;

import com.huangtiange.parkour.ui.AppAudio;
import com.huangtiange.parkour.ui.AppTheme;
import com.huangtiange.parkour.ui.LoginFrame;

/**
 * 功能：程序入口类。
 * 实现方式：在 Swing 事件派发线程中安装主题、启动背景音乐并显示登录窗口。
 */
public class Main {
    /**
     * 功能：程序启动入口。
     * 实现方式：把界面创建放入 SwingUtilities.invokeLater，确保 Swing 组件在事件派发线程中初始化。
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.install();
            AppAudio.startBackgroundMusic();
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
