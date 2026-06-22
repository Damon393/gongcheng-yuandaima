package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

public class LineArtScenePanel extends JPanel {
    public enum Scene {
        LOGIN,
        HOME,
        GAME
    }

    private final Scene scene;
    private final int level;

    public LineArtScenePanel(Scene scene) {
        this(scene, 1);
    }

    public LineArtScenePanel(Scene scene, int level) {
        this.scene = scene;
        this.level = level;
        setBackground(AppTheme.PAPER);
        setPreferredSize(new Dimension(520, 270));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(AppTheme.INK);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (scene == Scene.LOGIN) {
            paintLoginScene(g);
        } else if (scene == Scene.HOME) {
            paintHomeScene(g);
        } else {
            paintGameScene(g);
        }
        g.dispose();
    }

    private void paintLoginScene(Graphics2D g) {
        int ground = getHeight() - 55;
        g.drawLine(20, ground, getWidth() - 20, ground);
        drawPlatform(g, 38, ground - 62, 95);
        drawPlatform(g, 190, ground - 100, 110);
        drawPlatform(g, 365, ground - 145, 112);
        drawRunner(g, 118, ground - 4, 1.0);
        drawFlag(g, getWidth() - 56, ground - 145);

        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.drawString("MINI GAME", 26, 34);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("RUN / JUMP / UNLOCK", 26, 54);
    }

    private void paintHomeScene(Graphics2D g) {
        int ground = getHeight() - 42;
        g.drawLine(18, ground, getWidth() - 18, ground);
        for (int x = 30; x < getWidth() - 30; x += 56) {
            g.drawLine(x, ground, x + 18, ground - 20);
            g.drawLine(x + 18, ground - 20, x + 38, ground);
        }
        drawRunner(g, getWidth() / 2 - 42, ground - 2, 1.25);
        drawFlag(g, getWidth() - 72, ground);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("THREE CHECKPOINTS AHEAD", 26, 38);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.drawString("每次通关，都会在数据库中留下新的进度。", 26, 60);
    }

    private void paintGameScene(Graphics2D g) {
        int ground = getHeight() - 52;
        g.drawLine(16, ground, getWidth() - 16, ground);
        drawRunner(g, 82, ground - 2, 1.05);
        drawFlag(g, getWidth() - 58, ground);

        if (level == 1) {
            drawPlatform(g, 190, ground - 52, 86);
            drawPlatform(g, 330, ground - 88, 90);
            drawCoin(g, 229, ground - 78);
            drawCoin(g, 370, ground - 114);
        } else if (level == 2) {
            drawSpike(g, 190, ground);
            drawSpike(g, 224, ground);
            drawPlatform(g, 285, ground - 82, 96);
            drawCoin(g, 329, ground - 108);
        } else {
            drawSpike(g, 170, ground);
            drawPlatform(g, 225, ground - 65, 74);
            drawSpike(g, 340, ground);
            drawPlatform(g, 395, ground - 115, 78);
            drawCoin(g, 429, ground - 141);
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("LEVEL " + level + " / LINE-STAGE PREVIEW", 20, 32);
    }

    private void drawRunner(Graphics2D g, int x, int baseline, double scale) {
        GameAssets.drawCharacter(g, x, baseline, false, (int) Math.round(72 * scale));
    }

    private void drawPlatform(Graphics2D g, int x, int y, int width) {
        g.drawRect(x, y, width, 13);
        for (int lineX = x + 12; lineX < x + width; lineX += 16) {
            g.drawLine(lineX, y, lineX, y + 13);
        }
    }

    private void drawFlag(Graphics2D g, int x, int baseline) {
        GameAssets.drawFlag(g, x, baseline, 88);
    }

    private void drawSpike(Graphics2D g, int x, int baseline) {
        g.drawLine(x, baseline, x + 14, baseline - 22);
        g.drawLine(x + 14, baseline - 22, x + 28, baseline);
    }

    private void drawCoin(Graphics2D g, int x, int y) {
        Color old = g.getColor();
        g.setColor(AppTheme.INK);
        g.drawOval(x, y, 18, 18);
        g.drawOval(x + 5, y + 4, 8, 10);
        g.setColor(old);
    }
}
