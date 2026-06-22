package com.huangtiange.parkour.app;

import javax.swing.SwingUtilities;

import com.huangtiange.parkour.ui.AppAudio;
import com.huangtiange.parkour.ui.AppTheme;
import com.huangtiange.parkour.ui.LoginFrame;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AppTheme.install();
            AppAudio.startBackgroundMusic();
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}
