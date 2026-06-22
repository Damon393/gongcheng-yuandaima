package com.huangtiange.parkour.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.huangtiange.parkour.dao.UserDao;

/**
 * 功能：注册弹窗。
 * 实现方式：收集用户名和密码，校验两次密码一致后调用 UserDao 注册。
 */
public class RegisterDialog extends JDialog {
    private final UserDao userDao = new UserDao();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();
    private String registeredUsername;

    /**
     * 功能：执行 RegisterDialog 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public RegisterDialog(Window owner) {
        super(owner, "注册用户", Dialog.ModalityType.APPLICATION_MODAL);
        initialize();
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    private void initialize() {
        setSize(new Dimension(430, 345));
        setResizable(false);
        setLocationRelativeTo(getOwner());
        getContentPane().setBackground(AppTheme.PAPER);
        getContentPane().setLayout(new BorderLayout(12, 12));

        JLabel title = new JLabel("创建跑酷档案");
        title.setFont(AppTheme.HEADING_FONT);
        title.setBorder(BorderFactory.createEmptyBorder(24, 26, 0, 26));
        getContentPane().add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.PAPER);
        form.setBorder(BorderFactory.createEmptyBorder(8, 26, 0, 26));
        addRow(form, 0, "用户名", usernameField);
        addRow(form, 1, "密码", passwordField);
        addRow(form, 2, "确认密码", confirmPasswordField);

        GridBagConstraints noteConstraints = new GridBagConstraints();
        noteConstraints.gridx = 0;
        noteConstraints.gridy = 3;
        noteConstraints.gridwidth = 2;
        noteConstraints.anchor = GridBagConstraints.WEST;
        noteConstraints.insets = new Insets(12, 0, 0, 0);
        JLabel noteLabel = new JLabel("用户名 3 至 20 位，密码 6 至 32 位。");
        noteLabel.setForeground(AppTheme.MUTED);
        form.add(noteLabel, noteConstraints);
        getContentPane().add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel();
        footer.setBackground(AppTheme.PAPER);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 10, 18, 10));
        JButton registerButton = AppTheme.createButton("确认注册");
        registerButton.addActionListener(event -> register());
        JButton cancelButton = AppTheme.createButton("取消");
        cancelButton.addActionListener(event -> dispose());
        footer.add(registerButton);
        footer.add(cancelButton);
        getContentPane().add(footer, BorderLayout.SOUTH);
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
        labelConstraints.insets = new Insets(8, 0, 8, 18);
        form.add(new JLabel(labelText), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.insets = new Insets(8, 0, 8, 0);
        field.setColumns(20);
        form.add(field, fieldConstraints);
    }

    /**
     * 功能：执行注册逻辑。
     * 实现方式：校验输入、生成密码哈希，并用事务同时写入用户表和初始进度表。
     */
    private void register() {
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `!password.equals(confirmPassword)` 成立后进入代码块。
        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, "两次输入的密码不一致。", "注册失败", JOptionPane.WARNING_MESSAGE);
            return;
        }
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            registeredUsername = userDao.register(usernameField.getText(), password).getUsername();
            JOptionPane.showMessageDialog(this, "注册成功，请使用新账号登录。", "注册成功", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (IllegalArgumentException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `IllegalArgumentException exception` 后执行错误提示、回滚或兜底处理。
            JOptionPane.showMessageDialog(this, exception.getMessage(), "注册失败", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException exception` 后执行错误提示、回滚或兜底处理。
            String message = exception.getErrorCode() == 1062
                    ? "用户名已经存在，请更换用户名。"
                    : "数据库操作失败：" + exception.getMessage();
            JOptionPane.showMessageDialog(this, message, "注册失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 功能：获取注册成功的用户名。
     * 实现方式：返回弹窗中保存的 registeredUsername，供登录页回填。
     */
    public String getRegisteredUsername() {
        return registeredUsername;
    }
}
