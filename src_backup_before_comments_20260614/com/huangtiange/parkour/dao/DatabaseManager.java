package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import com.huangtiange.parkour.config.DatabaseConfig;

public final class DatabaseManager {
    private static DatabaseConfig config = DatabaseConfig.load();
    private static boolean initialized;

    private DatabaseManager() {
    }

    public static synchronized void initialize(DatabaseConfig newConfig) throws SQLException {
        newConfig.validate();
        loadDriver();

        try (Connection connection = DriverManager.getConnection(
                newConfig.buildServerUrl(),
                newConfig.getUsername(),
                newConfig.getPassword()
        ); Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE DATABASE IF NOT EXISTS `" + newConfig.getDatabase() + "` "
                            + "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
            );
        }

        config = newConfig;
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                            + "id BIGINT PRIMARY KEY AUTO_INCREMENT,"
                            + "username VARCHAR(32) NOT NULL UNIQUE,"
                            + "password_hash VARCHAR(128) NOT NULL,"
                            + "password_salt VARCHAR(64) NOT NULL,"
                            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                            + ")"
            );
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS level_progress ("
                            + "user_id BIGINT PRIMARY KEY,"
                            + "unlocked_level INT NOT NULL DEFAULT 1,"
                            + "completed_level INT NOT NULL DEFAULT 0,"
                            + "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP "
                            + "ON UPDATE CURRENT_TIMESTAMP,"
                            + "CONSTRAINT fk_level_progress_user "
                            + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                            + ")"
            );
        }
        initialized = true;
    }

    public static synchronized boolean tryInitialize() {
        try {
            initialize(config);
            return true;
        } catch (SQLException | IllegalArgumentException exception) {
            initialized = false;
            return false;
        }
    }

    public static Connection getConnection() throws SQLException {
        loadDriver();
        return DriverManager.getConnection(
                config.buildDatabaseUrl(),
                config.getUsername(),
                config.getPassword()
        );
    }

    public static DatabaseConfig getConfig() {
        return config;
    }

    public static boolean isInitialized() {
        return initialized;
    }

    private static void loadDriver() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("未找到 MySQL JDBC 驱动，请检查 lib 目录。", exception);
        }
    }
}
