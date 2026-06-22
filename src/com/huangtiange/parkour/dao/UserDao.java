package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.huangtiange.parkour.model.User;
import com.huangtiange.parkour.util.PasswordUtil;

/**
 * 功能：用户数据访问类。
 * 实现方式：通过 PreparedStatement 完成登录、注册、用户名校验和初始进度写入。
 */
public class UserDao {
    /**
     * 功能：执行登录逻辑。
     * 实现方式：校验数据库状态，调用 UserDao 查询用户并根据结果切换到关卡选择页。
     */
    public User login(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password_hash, password_salt FROM users WHERE username = ?";
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizeUsername(username));
            // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
            try (ResultSet resultSet = statement.executeQuery()) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `!resultSet.next()` 成立后进入代码块。
                if (!resultSet.next()) {
                    return null;
                }
                if (!PasswordUtil.matches(
                        password,
                        resultSet.getString("password_salt"),
                        resultSet.getString("password_hash")
                )) {
                    return null;
                }
                return new User(resultSet.getLong("id"), resultSet.getString("username"));
            }
        }
    }

    /**
     * 功能：执行注册逻辑。
     * 实现方式：校验输入、生成密码哈希，并用事务同时写入用户表和初始进度表。
     */
    public User register(String username, String password) throws SQLException {
        String normalizedUsername = normalizeUsername(username);
        validatePassword(password);
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash(password, salt);

        String insertUserSql = "INSERT INTO users (username, password_hash, password_salt) VALUES (?, ?, ?)";
        String insertProgressSql =
                "INSERT INTO level_progress (user_id, unlocked_level, completed_level) VALUES (?, 1, 0)";

        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
            try (PreparedStatement userStatement =
                         connection.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                userStatement.setString(1, normalizedUsername);
                userStatement.setString(2, hash);
                userStatement.setString(3, salt);
                userStatement.executeUpdate();

                // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
                try (ResultSet keys = userStatement.getGeneratedKeys()) {
                    // 功能：根据条件选择是否执行该分支；实现方式：判断 `!keys.next()` 成立后进入代码块。
                    if (!keys.next()) {
                        throw new SQLException("用户创建失败：没有返回用户编号。");
                    }
                    long userId = keys.getLong(1);
                    // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
                    try (PreparedStatement progressStatement = connection.prepareStatement(insertProgressSql)) {
                        progressStatement.setLong(1, userId);
                        progressStatement.executeUpdate();
                    }
                    connection.commit();
                    return new User(userId, normalizedUsername);
                }
            } catch (SQLException exception) {
                // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException exception` 后执行错误提示、回滚或兜底处理。
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * 功能：规范并校验用户名。
     * 实现方式：去除首尾空格，并用正则限制汉字、字母、数字和下划线长度。
     */
    private String normalizeUsername(String username) {
        String normalized = username == null ? "" : username.trim();
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `!normalized.matches("[A-Za-z0-9_\\u4e00-\\u9fa5]{...` 成立后进入代码块。
        if (!normalized.matches("[A-Za-z0-9_\\u4e00-\\u9fa5]{3,20}")) {
            throw new IllegalArgumentException("用户名需为 3 至 20 个汉字、字母、数字或下划线。");
        }
        return normalized;
    }

    /**
     * 功能：校验密码长度。
     * 实现方式：检查密码是否为空以及长度是否在 6 到 32 位之间。
     */
    private void validatePassword(String password) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `password == null || password.length() < 6 || pass...` 成立后进入代码块。
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new IllegalArgumentException("密码长度需为 6 至 32 位。");
        }
    }
}
