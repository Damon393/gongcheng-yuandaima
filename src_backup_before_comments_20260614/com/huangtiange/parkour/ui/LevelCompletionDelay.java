package com.huangtiange.parkour.ui;

import javax.swing.Timer;

final class LevelCompletionDelay {
    private static final int DELAY_MILLISECONDS = 450;

    private LevelCompletionDelay() {
    }

    static void run(Runnable action) {
        Timer timer = new Timer(DELAY_MILLISECONDS, event -> action.run());
        timer.setRepeats(false);
        timer.start();
    }
}
