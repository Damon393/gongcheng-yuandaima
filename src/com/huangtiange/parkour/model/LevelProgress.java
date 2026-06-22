package com.huangtiange.parkour.model;

/**
 * 功能：关卡进度模型。
 * 实现方式：保存已解锁关卡和已完成关卡，并在构造时限制取值范围。
 */
public class LevelProgress {
    public static final int MAX_LEVEL = 6;

    private final int unlockedLevel;
    private final int completedLevel;

    /**
     * 功能：执行 LevelProgress 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public LevelProgress(int unlockedLevel, int completedLevel) {
        this.completedLevel = Math.max(0, Math.min(MAX_LEVEL, completedLevel));
        this.unlockedLevel = Math.max(
                1,
                Math.min(MAX_LEVEL, Math.max(unlockedLevel, this.completedLevel + 1))
        );
    }

    /**
     * 功能：获取UnlockedLevel值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public int getUnlockedLevel() {
        return unlockedLevel;
    }

    /**
     * 功能：获取CompletedLevel值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public int getCompletedLevel() {
        return completedLevel;
    }
}
