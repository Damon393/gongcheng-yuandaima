package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.huangtiange.parkour.model.LevelProgress;

/**
 * 功能：关卡进度数据访问类。
 * 实现方式：通过 JDBC 查询和更新用户已完成、已解锁关卡。
 */
public class ProgressDao {
    /**
     * 功能：查询用户关卡进度。
     * 实现方式：用 PreparedStatement 根据 user_id 查询已解锁和已完成关卡。
     */
    public LevelProgress findByUserId(long userId) throws SQLException {
        String sql = "SELECT unlocked_level, completed_level FROM level_progress WHERE user_id = ?";
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
            try (ResultSet resultSet = statement.executeQuery()) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `resultSet.next()` 成立后进入代码块。
                if (resultSet.next()) {
                    return new LevelProgress(
                            resultSet.getInt("unlocked_level"),
                            resultSet.getInt("completed_level")
                    );
                }
            }
        }
        return new LevelProgress(1, 0);
    }

    /**
     * 功能：保存通关进度。
     * 实现方式：用 GREATEST 更新完成关卡和解锁关卡，避免重复挑战旧关卡导致进度倒退。
     */
    public void completeLevel(long userId, int level) throws SQLException {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `level < 1 || level > LevelProgress.MAX_LEVEL` 成立后进入代码块。
        if (level < 1 || level > LevelProgress.MAX_LEVEL) {
            throw new IllegalArgumentException("关卡编号不正确。");
        }
        int nextUnlockedLevel = Math.min(LevelProgress.MAX_LEVEL, level + 1);
        String sql =
                "UPDATE level_progress "
                        + "SET completed_level = GREATEST(completed_level, ?), "
                        + "unlocked_level = GREATEST(unlocked_level, ?) "
                        + "WHERE user_id = ?";
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, level);
            statement.setInt(2, nextUnlockedLevel);
            statement.setLong(3, userId);
            statement.executeUpdate();
        }
    }
}
