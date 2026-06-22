package com.huangtiange.parkour.ui;

import javax.swing.Timer;

/**
 * 功能：通关延迟执行工具。
 * 实现方式：用一次性 Swing Timer 延迟弹出通关逻辑，让成功动画/音效先出现。
 */
final class LevelCompletionDelay {
    private static final int DELAY_MILLISECONDS = 450;

    /**
     * 功能：执行 LevelCompletionDelay 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private LevelCompletionDelay() {
    }

    /**
     * 功能：延迟执行回调。
     * 实现方式：创建一次性 Swing Timer，到时间后执行传入的 Runnable。
     */
    static void run(Runnable action) {
        Timer timer = new Timer(DELAY_MILLISECONDS, event -> action.run());
        timer.setRepeats(false);
        timer.start();
    }
}
