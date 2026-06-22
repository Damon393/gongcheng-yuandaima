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

    public DatabaseSettingsDialog(Window owner) {
        super(owner, "数据库设置", Dialog.ModalityType.APPLICATION_MODAL);
        config = DatabaseManager.getConfig();
        initialize();
    }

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

    private void connectAndSave() {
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
            showFailure("端口必须填写数字。");
        } catch (IllegalArgumentException | SQLException | IOException exception) {
            showFailure(exception.getMessage());
        }
    }

    private void showFailure(String message) {
        connected = false;
        statusLabel.setForeground(AppTheme.ERROR);
        statusLabel.setText("连接失败：" + message);
    }

    public boolean isConnected() {
        return connected;
    }
}
