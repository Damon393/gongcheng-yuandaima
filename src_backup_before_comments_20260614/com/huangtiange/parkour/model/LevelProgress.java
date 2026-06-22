package com.huangtiange.parkour.model;

public class LevelProgress {
    public static final int MAX_LEVEL = 6;

    private final int unlockedLevel;
    private final int completedLevel;

    public LevelProgress(int unlockedLevel, int completedLevel) {
        this.completedLevel = Math.max(0, Math.min(MAX_LEVEL, completedLevel));
        this.unlockedLevel = Math.max(
                1,
                Math.min(MAX_LEVEL, Math.max(unlockedLevel, this.completedLevel + 1))
        );
    }

    public int getUnlockedLevel() {
        return unlockedLevel;
    }

    public int getCompletedLevel() {
        return completedLevel;
    }
}
