package com.huangtiange.parkour.ui;

/**
 * 功能：全局静音状态工具类。
 * 实现方式：保存静音开关并在状态变化时通知音频模块。
 */
public final class AppSoundSettings {
    private static boolean muted;

    /**
     * 功能：执行 AppSoundSettings 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private AppSoundSettings() {
    }

    /**
     * 功能：返回静音状态。
     * 实现方式：读取 AppSoundSettings 中保存的全局静音布尔值。
     */
    public static boolean isMuted() {
        return muted;
    }

    /**
     * 功能：设置Muted值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public static void setMuted(boolean muted) {
        AppSoundSettings.muted = muted;
        AppAudio.applyMuted(muted);
    }

    /**
     * 功能：切换静音状态。
     * 实现方式：把当前静音布尔值取反并同步通知音频模块。
     */
    public static void toggleMuted() {
        setMuted(!muted);
    }
}
