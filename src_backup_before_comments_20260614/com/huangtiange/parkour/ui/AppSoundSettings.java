package com.huangtiange.parkour.ui;

public final class AppSoundSettings {
    private static boolean muted;

    private AppSoundSettings() {
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void setMuted(boolean muted) {
        AppSoundSettings.muted = muted;
        AppAudio.applyMuted(muted);
    }

    public static void toggleMuted() {
        setMuted(!muted);
    }
}
