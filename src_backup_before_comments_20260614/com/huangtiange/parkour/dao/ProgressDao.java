package com.huangtiange.parkour.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.huangtiange.parkour.model.LevelProgress;

public class ProgressDao {
    public LevelProgress findByUserId(long userId) throws SQLException {
        String sql = "SELECT unlocked_level, completed_level FROM level_progress WHERE user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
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

    public void completeLevel(long userId, int level) throws SQLException {
        if (level < 1 || level > LevelProgress.MAX_LEVEL) {
            throw new IllegalArgumentException("关卡编号不正确。");
        }
        int nextUnlockedLevel = Math.min(LevelProgress.MAX_LEVEL, level + 1);
        String sql =
                "UPDATE level_progress "
                        + "SET completed_level = GREATEST(completed_level, ?), "
                        + "unlocked_level = GREATEST(unlocked_level, ?) "
                        + "WHERE user_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, level);
            statement.setInt(2, nextUnlockedLevel);
            statement.setLong(3, userId);
            statement.executeUpdate();
        }
    }
}
