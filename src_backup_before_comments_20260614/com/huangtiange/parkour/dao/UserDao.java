package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.huangtiange.parkour.model.User;
import com.huangtiange.parkour.util.PasswordUtil;

public class UserDao {
    public User login(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password_hash, password_salt FROM users WHERE username = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalizeUsername(username));
            try (ResultSet resultSet = statement.executeQuery()) {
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

    public User register(String username, String password) throws SQLException {
        String normalizedUsername = normalizeUsername(username);
        validatePassword(password);
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash(password, salt);

        String insertUserSql = "INSERT INTO users (username, password_hash, password_salt) VALUES (?, ?, ?)";
        String insertProgressSql =
                "INSERT INTO level_progress (user_id, unlocked_level, completed_level) VALUES (?, 1, 0)";

        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement userStatement =
                         connection.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                userStatement.setString(1, normalizedUsername);
                userStatement.setString(2, hash);
                userStatement.setString(3, salt);
                userStatement.executeUpdate();

                try (ResultSet keys = userStatement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("用户创建失败：没有返回用户编号。");
                    }
                    long userId = keys.getLong(1);
                    try (PreparedStatement progressStatement = connection.prepareStatement(insertProgressSql)) {
                        progressStatement.setLong(1, userId);
                        progressStatement.executeUpdate();
                    }
                    connection.commit();
                    return new User(userId, normalizedUsername);
                }
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private String normalizeUsername(String username) {
        String normalized = username == null ? "" : username.trim();
        if (!normalized.matches("[A-Za-z0-9_\\u4e00-\\u9fa5]{3,20}")) {
            throw new IllegalArgumentException("用户名需为 3 至 20 个汉字、字母、数字或下划线。");
        }
        return normalized;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new IllegalArgumentException("密码长度需为 6 至 32 位。");
        }
    }
}
