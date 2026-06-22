package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import com.huangtiange.parkour.config.DatabaseConfig;

/**
 * 功能：数据库连接和初始化管理类。
 * 实现方式：加载 MySQL 驱动、创建数据库和数据表，并向 DAO 提供连接。
 */
public final class DatabaseManager {
    private static DatabaseConfig config = DatabaseConfig.load();
    private static boolean initialized;

    /**
     * 功能：执行 DatabaseManager 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private DatabaseManager() {
    }

    /**
     * 功能：初始化窗口、面板或数据库。
     * 实现方式：创建组件/数据结构并绑定事件，或创建数据库和数据表。
     */
    public static synchronized void initialize(DatabaseConfig newConfig) throws SQLException {
        newConfig.validate();
        loadDriver();

        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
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
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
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

    /**
     * 功能：尝试初始化数据库。
     * 实现方式：捕获初始化异常并返回布尔值，让登录页根据结果调整状态。
     */
    public static synchronized boolean tryInitialize() {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            initialize(config);
            return true;
        } catch (SQLException | IllegalArgumentException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `SQLException | IllegalArgumentException exception` 后执行错误提示、回滚或兜底处理。
            initialized = false;
            return false;
        }
    }

    /**
     * 功能：获取数据库连接。
     * 实现方式：加载 JDBC 驱动后通过 DriverManager 按当前配置建立连接。
     */
    public static Connection getConnection() throws SQLException {
        loadDriver();
        return DriverManager.getConnection(
                config.buildDatabaseUrl(),
                config.getUsername(),
                config.getPassword()
        );
    }

    /**
     * 功能：获取Config值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public static DatabaseConfig getConfig() {
        return config;
    }

    /**
     * 功能：判断isInitialized对应状态。
     * 实现方式：根据对象字段、坐标或集合内容返回布尔结果。
     */
    public static boolean isInitialized() {
        return initialized;
    }

    /**
     * 功能：加载 MySQL JDBC 驱动。
     * 实现方式：调用 Class.forName 检查驱动是否存在，缺失时转换为 SQLException。
     */
    private static void loadDriver() throws SQLException {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `ClassNotFoundException exception` 后执行错误提示、回滚或兜底处理。
            throw new SQLException("未找到 MySQL JDBC 驱动，请检查 lib 目录。", exception);
        }
    }
}
