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

    private AppTheme() {
    }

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

    public static void applyBackground(Component component) {
        if (component instanceof JComponent) {
            ((JComponent) component).setOpaque(true);
            ((JComponent) component).setBackground(PAPER);
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                applyBackground(child);
            }
        }
    }
}
