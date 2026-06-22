package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

/**
 * 功能：线稿场景面板。
 * 实现方式：根据登录页、主页或关卡场景绘制简化线稿背景。
 */
public class LineArtScenePanel extends JPanel {
    /**
     * 功能：线稿场景类型枚举。
     * 实现方式：区分登录页、主页和游戏页三种绘制场景。
     */
    public enum Scene {
        LOGIN,
        HOME,
        GAME
    }

    private final Scene scene;
    private final int level;

    /**
     * 功能：执行 LineArtScenePanel 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LineArtScenePanel(Scene scene) {
        this(scene, 1);
    }

    /**
     * 功能：执行 LineArtScenePanel 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LineArtScenePanel(Scene scene, int level) {
        this.scene = scene;
        this.level = level;
        setBackground(AppTheme.PAPER);
        setPreferredSize(new Dimension(520, 270));
    }

    @Override
    /**
     * 功能：绘制当前面板。
     * 实现方式：调用 super 清屏后使用 Graphics2D 按当前状态绘制背景、角色和界面元素。
     */
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(AppTheme.INK);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // 功能：根据条件选择是否执行该分支；实现方式：判断 `scene == Scene.LOGIN` 成立后进入代码块。
        if (scene == Scene.LOGIN) {
            paintLoginScene(g);
        } else if (scene == Scene.HOME) {
            // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `scene == Scene.HOME` 是否成立。
            paintHomeScene(g);
        } else {
            // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
            paintGameScene(g);
        }
        g.dispose();
    }

    /**
     * 功能：绘制登录页线稿场景。
     * 实现方式：用简单线条画跑酷人物、平台和装饰元素。
     */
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

    /**
     * 功能：绘制主页线稿场景。
     * 实现方式：绘制关卡卡片和跑酷元素作为关卡选择背景。
     */
    private void paintHomeScene(Graphics2D g) {
        int ground = getHeight() - 42;
        g.drawLine(18, ground, getWidth() - 18, ground);
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int x = 30; x < getWidth() - 30; x += 56` 的循环规则逐次执行代码块。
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

    /**
     * 功能：绘制游戏页线稿场景。
     * 实现方式：根据关卡编号绘制不同的简化游戏场景。
     */
    private void paintGameScene(Graphics2D g) {
        int ground = getHeight() - 52;
        g.drawLine(16, ground, getWidth() - 16, ground);
        drawRunner(g, 82, ground - 2, 1.05);
        drawFlag(g, getWidth() - 58, ground);

        // 功能：根据条件选择是否执行该分支；实现方式：判断 `level == 1` 成立后进入代码块。
        if (level == 1) {
            drawPlatform(g, 190, ground - 52, 86);
            drawPlatform(g, 330, ground - 88, 90);
            drawCoin(g, 229, ground - 78);
            drawCoin(g, 370, ground - 114);
        } else if (level == 2) {
            // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `level == 2` 是否成立。
            drawSpike(g, 190, ground);
            drawSpike(g, 224, ground);
            drawPlatform(g, 285, ground - 82, 96);
            drawCoin(g, 329, ground - 108);
        } else {
            // 功能：处理前面条件均不满足的情况；实现方式：通过 else 分支执行兜底逻辑。
            drawSpike(g, 170, ground);
            drawPlatform(g, 225, ground - 65, 74);
            drawSpike(g, 340, ground);
            drawPlatform(g, 395, ground - 115, 78);
            drawCoin(g, 429, ground - 141);
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString("LEVEL " + level + " / LINE-STAGE PREVIEW", 20, 32);
    }

    /**
     * 功能：绘制线稿跑者。
     * 实现方式：用圆和线条按比例画人物动作。
     */
    private void drawRunner(Graphics2D g, int x, int baseline, double scale) {
        GameAssets.drawCharacter(g, x, baseline, false, (int) Math.round(72 * scale));
    }

    /**
     * 功能：绘制线稿平台。
     * 实现方式：用矩形和线条画平台块。
     */
    private void drawPlatform(Graphics2D g, int x, int y, int width) {
        g.drawRect(x, y, width, 13);
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int lineX = x + 12; lineX < x + width; lineX += 16` 的循环规则逐次执行代码块。
        for (int lineX = x + 12; lineX < x + width; lineX += 16) {
            g.drawLine(lineX, y, lineX, y + 13);
        }
    }

    /**
     * 功能：绘制终点旗帜。
     * 实现方式：按指定高度缩放旗帜图片，缺失时绘制线条旗帜。
     */
    private void drawFlag(Graphics2D g, int x, int baseline) {
        GameAssets.drawFlag(g, x, baseline, 88);
    }

    /**
     * 功能：绘制线稿尖刺。
     * 实现方式：用三角形多边形画陷阱尖刺。
     */
    private void drawSpike(Graphics2D g, int x, int baseline) {
        g.drawLine(x, baseline, x + 14, baseline - 22);
        g.drawLine(x + 14, baseline - 22, x + 28, baseline);
    }

    /**
     * 功能：绘制线稿金币。
     * 实现方式：用圆形和内部线条画金币。
     */
    private void drawCoin(Graphics2D g, int x, int y) {
        Color old = g.getColor();
        g.setColor(AppTheme.INK);
        g.drawOval(x, y, 18, 18);
        g.drawOval(x + 5, y + 4, 8, 10);
        g.setColor(old);
    }
}
