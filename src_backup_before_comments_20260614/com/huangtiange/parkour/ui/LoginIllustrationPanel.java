package com.huangtiange.parkour.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JPanel;

public class LoginIllustrationPanel extends JPanel {
    public LoginIllustrationPanel() {
        setBackground(AppTheme.PAPER);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D graphics2d = (Graphics2D) graphics.create();
        GameAssets.drawLoginIllustration(graphics2d, getWidth(), getHeight());
        graphics2d.dispose();
    }
}
