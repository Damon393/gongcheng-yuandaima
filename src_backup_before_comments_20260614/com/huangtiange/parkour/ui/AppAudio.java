package com.huangtiange.parkour.ui;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

public final class AppAudio {
    public enum Effect {
        JUMP("jump.wav"),
        SHOT("shot.wav"),
        COIN("coin.wav"),
        HIT("hit.wav"),
        DEATH("death.wav"),
        SUCCESS("success.wav");

        private final String filename;

        Effect(String filename) {
            this.filename = filename;
        }
    }

    private static final AudioSample BACKGROUND_MUSIC = loadSample("background.wav");
    private static final Map<Effect, AudioSample> EFFECT_SAMPLES = loadEffectSamples();
    private static Clip backgroundClip;
    private static boolean backgroundRequested;

    private AppAudio() {
    }

    public static void startBackgroundMusic() {
        backgroundRequested = true;
        if (!AppSoundSettings.isMuted()) {
            runAsync("parkour-background-music", AppAudio::startBackgroundMusicInternal);
        }
    }

    public static void applyMuted(boolean muted) {
        if (muted) {
            stopBackgroundMusic();
        } else if (backgroundRequested) {
            startBackgroundMusic();
        }
    }

    public static void playEffect(Effect effect) {
        if (effect == null || AppSoundSettings.isMuted()) {
            return;
        }
        AudioSample sample = EFFECT_SAMPLES.get(effect);
        if (sample != null) {
            runAsync("parkour-effect-" + effect.name().toLowerCase(), () -> playSample(sample));
        }
    }

    private static synchronized void startBackgroundMusicInternal() {
        if (AppSoundSettings.isMuted() || BACKGROUND_MUSIC == null) {
            return;
        }
        if (backgroundClip != null && backgroundClip.isRunning()) {
            return;
        }
        closeBackgroundClip();
        try {
            backgroundClip = createClip(BACKGROUND_MUSIC, -16.0f);
            backgroundClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (LineUnavailableException | IllegalArgumentException ignored) {
            closeBackgroundClip();
        }
    }

    private static synchronized void stopBackgroundMusic() {
        closeBackgroundClip();
    }

    private static void closeBackgroundClip() {
        if (backgroundClip == null) {
            return;
        }
        backgroundClip.stop();
        backgroundClip.close();
        backgroundClip = null;
    }

    private static void playSample(AudioSample sample) {
        try {
            Clip clip = createClip(sample, -5.0f);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (LineUnavailableException | IllegalArgumentException ignored) {
        }
    }

    private static Clip createClip(AudioSample sample, float decibels) throws LineUnavailableException {
        Clip clip = AudioSystem.getClip();
        clip.open(sample.format, sample.data, 0, sample.data.length);
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels)));
        }
        return clip;
    }

    private static Map<Effect, AudioSample> loadEffectSamples() {
        Map<Effect, AudioSample> samples = new EnumMap<>(Effect.class);
        for (Effect effect : Effect.values()) {
            AudioSample sample = loadSample(effect.filename);
            if (sample != null) {
                samples.put(effect, sample);
            }
        }
        return samples;
    }

    private static AudioSample loadSample(String filename) {
        try (AudioInputStream stream = openAudioStream(filename);
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (stream == null) {
                return null;
            }
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) >= 0) {
                output.write(buffer, 0, count);
            }
            return new AudioSample(stream.getFormat(), output.toByteArray());
        } catch (IOException | UnsupportedAudioFileException exception) {
            System.err.println("音频资源加载失败: " + filename + " (" + exception.getMessage() + ")");
            return null;
        }
    }

    private static AudioInputStream openAudioStream(String filename)
            throws IOException, UnsupportedAudioFileException {
        File file = new File(new File("assets", "audio"), filename);
        if (file.isFile()) {
            return AudioSystem.getAudioInputStream(file);
        }
        InputStream resource = AppAudio.class.getResourceAsStream("/assets/audio/" + filename);
        if (resource != null) {
            return AudioSystem.getAudioInputStream(new BufferedInputStream(resource));
        }
        return null;
    }

    private static void runAsync(String name, Runnable task) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    private static final class AudioSample {
        private final AudioFormat format;
        private final byte[] data;

        AudioSample(AudioFormat format, byte[] data) {
            this.format = format;
            this.data = data;
        }
    }
}
