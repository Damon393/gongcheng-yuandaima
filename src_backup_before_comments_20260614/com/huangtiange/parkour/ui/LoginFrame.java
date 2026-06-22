package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import com.huangtiange.parkour.dao.DatabaseManager;
import com.huangtiange.parkour.dao.UserDao;
import com.huangtiange.parkour.model.User;

public class LoginFrame extends JFrame {
    private final UserDao userDao = new UserDao();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel databaseStatusLabel = new JLabel();
    private final JButton loginButton = AppTheme.createButton("登录并进入");
    private final JButton registerButton = AppTheme.createButton("注册账号");

    public LoginFrame() {
        initialize();
        refreshDatabaseStatus(DatabaseManager.tryInitialize());
    }

    private void initialize() {
        setTitle("小游戏 - 登录");
        setSize(new Dimension(1240, 620));
        setMinimumSize(new Dimension(1100, 560));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setJMenuBar(createMenuBar());
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(AppTheme.PAPER);

        JPanel sceneHolder = new JPanel(new BorderLayout());
        sceneHolder.setBackground(AppTheme.PAPER);
        sceneHolder.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        sceneHolder.add(new LoginIllustrationPanel(), BorderLayout.CENTER);
        getContentPane().add(sceneHolder, BorderLayout.CENTER);

        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setPreferredSize(new Dimension(380, 0));
        loginPanel.setBackground(AppTheme.PANEL);
        loginPanel.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, AppTheme.INK));
        getContentPane().add(loginPanel, BorderLayout.EAST);

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(8, 36, 8, 36);

        JLabel title = new JLabel("小游戏");
        title.setFont(AppTheme.TITLE_FONT);
        loginPanel.add(title, constraints);

        constraints.gridy++;
        JLabel subtitle = new JLabel("MINI GAME / USER LOGIN");
        subtitle.setForeground(AppTheme.MUTED);
        loginPanel.add(subtitle, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(34, 36, 8, 36);
        loginPanel.add(new JLabel("用户名"), constraints);

        constraints.gridy++;
        constraints.insets = new Insets(0, 36, 12, 36);
        usernameField.setColumns(20);
        usernameField.setPreferredSize(new Dimension(240, 34));
        loginPanel.add(usernameField, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(8, 36, 8, 36);
        loginPanel.add(new JLabel("密码"), constraints);

        constraints.gridy++;
        constraints.insets = new Insets(0, 36, 18, 36);
        passwordField.setPreferredSize(new Dimension(240, 34));
        loginPanel.add(passwordField, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(4, 36, 8, 36);
        loginButton.addActionListener(event -> login());
        loginPanel.add(loginButton, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(4, 36, 8, 36);
        registerButton.addActionListener(event -> openRegisterDialog());
        loginPanel.add(registerButton, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(22, 36, 0, 36);
        databaseStatusLabel.setFont(AppTheme.SMALL_FONT);
        loginPanel.add(databaseStatusLabel, constraints);

        constraints.gridy++;
        constraints.insets = new Insets(8, 36, 0, 36);
        JButton databaseButton = AppTheme.createButton("数据库设置");
        databaseButton.addActionListener(event -> openDatabaseSettings());
        loginPanel.add(databaseButton, constraints);

        getRootPane().setDefaultButton(loginButton);
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu systemMenu = new JMenu("系统");
        JMenuItem databaseItem = new JMenuItem("数据库设置");
        databaseItem.addActionListener(event -> openDatabaseSettings());
        JMenuItem exitItem = new JMenuItem("退出");
        exitItem.addActionListener(event -> System.exit(0));
        systemMenu.add(databaseItem);
        systemMenu.addSeparator();
        systemMenu.add(exitItem);

        JMenu helpMenu = new JMenu("帮助");
        JMenuItem aboutItem = new JMenuItem("关于");
        aboutItem.addActionListener(event -> new AboutDialog(this).setVisible(true));
        helpMenu.add(aboutItem);

        menuBar.add(systemMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    private void login() {
        if (!DatabaseManager.isInitialized()) {
            JOptionPane.showMessageDialog(
                    this,
                    "数据库尚未连接，请先打开“数据库设置”。",
                    "无法登录",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        try {
            User user = userDao.login(usernameField.getText(), new String(passwordField.getPassword()));
            if (user == null) {
                JOptionPane.showMessageDialog(this, "用户名或密码错误。", "登录失败", JOptionPane.WARNING_MESSAGE);
                return;
            }
            HomeFrame homeFrame = new HomeFrame(user);
            homeFrame.setVisible(true);
            dispose();
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "登录失败", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "数据库操作失败：" + exception.getMessage(), "登录失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterDialog() {
        if (!DatabaseManager.isInitialized()) {
            JOptionPane.showMessageDialog(
                    this,
                    "数据库尚未连接，请先打开“数据库设置”。",
                    "无法注册",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        RegisterDialog dialog = new RegisterDialog(this);
        dialog.setVisible(true);
        if (dialog.getRegisteredUsername() != null) {
            usernameField.setText(dialog.getRegisteredUsername());
            passwordField.requestFocusInWindow();
        }
    }

    private void openDatabaseSettings() {
        DatabaseSettingsDialog dialog = new DatabaseSettingsDialog(this);
        dialog.setVisible(true);
        refreshDatabaseStatus(DatabaseManager.isInitialized());
    }

    private void refreshDatabaseStatus(boolean connected) {
        loginButton.setEnabled(connected);
        registerButton.setEnabled(connected);
        databaseStatusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        databaseStatusLabel.setForeground(connected ? AppTheme.SUCCESS : AppTheme.ERROR);
        databaseStatusLabel.setText(connected ? "● MySQL 已连接" : "○ MySQL 未连接，请先启动服务并配置");
    }
}
