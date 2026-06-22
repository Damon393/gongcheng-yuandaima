package com.huangtiange.parkour.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.border.Border;

/**
 * 功能：全局界面主题工具类。
 * 实现方式：统一颜色、字体、边框和按钮样式，保持界面风格一致。
 */
public final class AppTheme {
    public static final Color INK = new Color(24, 24, 24);
    public static final Color PAPER = new Color(250, 250, 248);
    public static final Color PANEL = Color.WHITE;
    public static final Color MUTED = new Color(105, 105, 105);
    public static final Color SOFT = new Color(235, 235, 231);
    public static final Color SUCCESS = new Color(22, 112, 67);
    public static final Color ERROR = new Color(155, 42, 42);

    public static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 30);
    public static final Font HEADING_FONT = new Font("SansSerif", Font.BOLD, 18);
    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font SMALL_FONT = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font BUTTON_FONT = new Font("SansSerif", Font.BOLD, 14);
    public static final Border LINE_BORDER = BorderFactory.createLineBorder(INK, 1);

    /**
     * 功能：执行 AppTheme 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private AppTheme() {
    }

    /**
     * 功能：安装全局界面风格。
     * 实现方式：通过 UIManager 设置字体、按钮、面板和弹窗的默认样式。
     */
    public static void install() {
        UIManager.put("Label.font", BODY_FONT);
        UIManager.put("Button.font", BUTTON_FONT);
        UIManager.put("TextField.font", BODY_FONT);
        UIManager.put("PasswordField.font", BODY_FONT);
        UIManager.put("Menu.font", BODY_FONT);
        UIManager.put("MenuItem.font", BODY_FONT);
        UIManager.put("OptionPane.messageFont", BODY_FONT);
        UIManager.put("Panel.background", PAPER);
        UIManager.put("Button.background", PANEL);
        UIManager.put("Button.foreground", INK);
    }

    /**
     * 功能：创建统一样式按钮。
     * 实现方式：设置字体、边框、背景和焦点效果，减少界面样式重复代码。
     */
    public static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(PANEL);
        button.setForeground(INK);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                LINE_BORDER,
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * 功能：递归应用背景色。
     * 实现方式：遍历容器子组件并设置统一背景，保持窗口视觉一致。
     */
    public static void applyBackground(Component component) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `component instanceof JComponent` 成立后进入代码块。
        if (component instanceof JComponent) {
            ((JComponent) component).setOpaque(true);
            ((JComponent) component).setBackground(PAPER);
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `component instanceof Container` 成立后进入代码块。
        if (component instanceof Container) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Component child : ((Container) component).getComp...` 的循环规则逐次执行代码块。
            for (Component child : ((Container) component).getComponents()) {
                applyBackground(child);
            }
        }
    }
}
