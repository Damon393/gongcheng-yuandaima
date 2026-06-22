package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.IOException;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.huangtiange.parkour.config.DatabaseConfig;
import com.huangtiange.parkour.dao.DatabaseManager;

/**
 * 功能：数据库设置弹窗。
 * 实现方式：收集连接参数，测试 MySQL 连接并保存本地配置。
 */
public class DatabaseSettingsDialog extends JDialog {
    private final DatabaseConfig config;
    private final JTextField hostField = new JTextField();
    private final JTextField portField = new JTextField();
    private final JTextField databaseField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JCheckBox rememberPasswordBox = new JCheckBox("在本机配置文件中保存密码");
    private final JLabel statusLabel = new JLabel("填写后点击“测试并保存”。");
    private boolean connected;

    /**
     * 功能：执行 DatabaseSettingsDialog 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public DatabaseSettingsDialog(Window owner) {
        super(owner, "数据库设置", Dialog.ModalityType.APPLICATION_MODAL);
        config = DatabaseManager.getConfig();
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setSize(new Dimension(500, 430));
        setResizable(false);
        setLocationRelativeTo(getOwner());
        getContentPane().setBackground(AppTheme.PAPER);
        getContentPane().setLayout(new BorderLayout(12, 12));

        JLabel title = new JLabel("MySQL 连接设置");
        title.setFont(AppTheme.HEADING_FONT);
        title.setBorder(BorderFactory.createEmptyBorder(22, 26, 4, 26));
        getContentPane().add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.PAPER);
        form.setBorder(BorderFactory.createEmptyBorder(4, 26, 4, 26));
        addRow(form, 0, "地址", hostField);
        addRow(form, 1, "端口", portField);
        addRow(form, 2, "数据库", databaseField);
        addRow(form, 3, "用户名", usernameField);
        addRow(form, 4, "密码", passwordField);

        GridBagConstraints checkConstraints = new GridBagConstraints();
        checkConstraints.gridx = 1;
        checkConstraints.gridy = 5;
        checkConstraints.anchor = GridBagConstraints.WEST;
        checkConstraints.insets = new Insets(10, 0, 4, 0);
        rememberPasswordBox.setBackground(AppTheme.PAPER);
        form.add(rememberPasswordBox, checkConstraints);

        GridBagConstraints statusConstraints = new GridBagConstraints();
        statusConstraints.gridx = 0;
        statusConstraints.gridy = 6;
        statusConstraints.gridwidth = 2;
        statusConstraints.weightx = 1;
        statusConstraints.fill = GridBagConstraints.HORIZONTAL;
        statusConstraints.insets = new Insets(12, 0, 0, 0);
        statusLabel.setForeground(AppTheme.MUTED);
        form.add(statusLabel, statusConstraints);
        getContentPane().add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setBackground(AppTheme.PAPER);
        footer.setBorder(BorderFactory.createEmptyBorder(2, 10, 18, 10));
        JButton saveButton = AppTheme.createButton("测试并保存");
        saveButton.addActionListener(event -> connectAndSave());
        JButton cancelButton = AppTheme.createButton("关闭");
        cancelButton.addActionListener(event -> dispose());
        footer.add(saveButton);
        footer.add(cancelButton);
        getContentPane().add(footer, BorderLayout.SOUTH);

        hostField.setText(config.getHost());
        portField.setText(String.valueOf(config.getPort()));
        databaseField.setText(config.getDatabase());
        usernameField.setText(config.getUsername());
        passwordField.setText(config.getPassword());
        rememberPasswordBox.setSelected(config.hasStoredPassword());
    }

    /**
     * 功能：添加表单行。
     * 实现方式：用 GridBagLayout 把标签和输入框按行加入表单。
     */
    private void addRow(JPanel form, int row, String labelText, JTextField field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(7, 0, 7, 18);
        form.add(new JLabel(labelText), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(7, 0, 7, 0);
        field.setColumns(22);
        form.add(field, fieldConstraints);
    }

    /**
     * 功能：测试并保存数据库连接。
     * 实现方式：读取表单字段、初始化数据库、保存配置，并在界面上反馈连接结果。
     */
    private void connectAndSave() {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            config.setHost(hostField.getText().trim());
            config.setPort(Integer.parseInt(portField.getText().trim()));
            config.setDatabase(databaseField.getText().trim());
            config.setUsername(usernameField.getText().trim());
            config.setPassword(new String(passwordField.getPassword()));
            DatabaseManager.initialize(config);
            config.save(rememberPasswordBox.isSelected());
            connected = true;
            statusLabel.setForeground(AppTheme.SUCCESS);
            statusLabel.setText("连接成功，数据库和数据表已经就绪。");
            JOptionPane.showMessageDialog(this, "MySQL 连接成功。", "数据库设置", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `NumberFormatException exception` 后执行错误提示、回滚或兜底处理。
            showFailure("端口必须填写数字。");
        } catch (IllegalArgumentException | SQLException | IOException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `IllegalArgumentException | SQLException | IOExcep...` 后执行错误提示、回滚或兜底处理。
            showFailure(exception.getMessage());
        }
    }

    /**
     * 功能：显示数据库连接失败状态。
     * 实现方式：把状态标签改为错误颜色并显示失败原因。
     */
    private void showFailure(String message) {
        connected = false;
        statusLabel.setForeground(AppTheme.ERROR);
        statusLabel.setText("连接失败：" + message);
    }

    /**
     * 功能：判断isConnected对应状态。
     * 实现方式：根据对象字段、坐标或集合内容返回布尔结果。
     */
    public boolean isConnected() {
        return connected;
    }
}
