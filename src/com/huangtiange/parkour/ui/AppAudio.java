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

/**
 * 功能：音频播放工具类。
 * 实现方式：集中加载背景音乐和音效，并用后台线程异步播放，避免阻塞界面。
 */
public final class AppAudio {
    /**
     * 功能：音效枚举。
     * 实现方式：把跳跃、射击、命中、死亡等音效名称和资源文件名绑定。
     */
    public enum Effect {
        JUMP("jump.wav"),
        SHOT("shot.wav"),
        COIN("coin.wav"),
        HIT("hit.wav"),
        DEATH("death.wav"),
        SUCCESS("success.wav");

        private final String filename;

        /**
         * 功能：执行 Effect 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        Effect(String filename) {
            this.filename = filename;
        }
    }

    private static final AudioSample BACKGROUND_MUSIC = loadSample("background.wav");
    private static final Map<Effect, AudioSample> EFFECT_SAMPLES = loadEffectSamples();
    private static Clip backgroundClip;
    private static boolean backgroundRequested;

    /**
     * 功能：执行 AppAudio 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private AppAudio() {
    }

    /**
     * 功能：启动背景音乐。
     * 实现方式：记录播放请求并在未静音时异步创建循环播放的 Clip。
     */
    public static void startBackgroundMusic() {
        backgroundRequested = true;
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `!AppSoundSettings.isMuted()` 成立后进入代码块。
        if (!AppSoundSettings.isMuted()) {
            runAsync("parkour-background-music", AppAudio::startBackgroundMusicInternal);
        }
    }

    /**
     * 功能：应用静音状态。
     * 实现方式：静音时关闭背景音乐，取消静音时按需重新启动背景音乐。
     */
    public static void applyMuted(boolean muted) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `muted` 成立后进入代码块。
        if (muted) {
            stopBackgroundMusic();
        } else if (backgroundRequested) {
            // 功能：处理上一条件不满足后的补充分支；实现方式：继续判断 `backgroundRequested` 是否成立。
            startBackgroundMusic();
        }
    }

    /**
     * 功能：播放音效。
     * 实现方式：根据音效枚举取出缓存样本，并在线程中异步播放。
     */
    public static void playEffect(Effect effect) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `effect == null || AppSoundSettings.isMuted()` 成立后进入代码块。
        if (effect == null || AppSoundSettings.isMuted()) {
            return;
        }
        AudioSample sample = EFFECT_SAMPLES.get(effect);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `sample != null` 成立后进入代码块。
        if (sample != null) {
            runAsync("parkour-effect-" + effect.name().toLowerCase(), () -> playSample(sample));
        }
    }

    /**
     * 功能：执行背景音乐实际播放。
     * 实现方式：同步创建 Clip，设置音量后循环播放，避免重复打开多个背景音乐。
     */
    private static synchronized void startBackgroundMusicInternal() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `AppSoundSettings.isMuted() || BACKGROUND_MUSIC ==...` 成立后进入代码块。
        if (AppSoundSettings.isMuted() || BACKGROUND_MUSIC == null) {
            return;
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `backgroundClip != null && backgroundClip.isRunning()` 成立后进入代码块。
        if (backgroundClip != null && backgroundClip.isRunning()) {
            return;
        }
        closeBackgroundClip();
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            backgroundClip = createClip(BACKGROUND_MUSIC, -16.0f);
            backgroundClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (LineUnavailableException | IllegalArgumentException ignored) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `LineUnavailableException | IllegalArgumentExcepti...` 后执行错误提示、回滚或兜底处理。
            closeBackgroundClip();
        }
    }

    /**
     * 功能：停止背景音乐。
     * 实现方式：关闭当前背景音乐 Clip 并释放音频资源。
     */
    private static synchronized void stopBackgroundMusic() {
        closeBackgroundClip();
    }

    /**
     * 功能：关闭背景音乐 Clip。
     * 实现方式：停止、关闭并清空背景音乐对象。
     */
    private static void closeBackgroundClip() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `backgroundClip == null` 成立后进入代码块。
        if (backgroundClip == null) {
            return;
        }
        backgroundClip.stop();
        backgroundClip.close();
        backgroundClip = null;
    }

    /**
     * 功能：播放单个音频样本。
     * 实现方式：创建 Clip，播放结束后通过 LineListener 自动关闭。
     */
    private static void playSample(AudioSample sample) {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            Clip clip = createClip(sample, -5.0f);
            clip.addLineListener(event -> {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `event.getType() == LineEvent.Type.STOP` 成立后进入代码块。
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (LineUnavailableException | IllegalArgumentException ignored) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `LineUnavailableException | IllegalArgumentExcepti...` 后执行错误提示、回滚或兜底处理。
        }
    }

    /**
     * 功能：创建音频 Clip。
     * 实现方式：把音频格式和字节数据写入 Clip，并按支持情况调整音量。
     */
    private static Clip createClip(AudioSample sample, float decibels) throws LineUnavailableException {
        Clip clip = AudioSystem.getClip();
        clip.open(sample.format, sample.data, 0, sample.data.length);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `clip.isControlSupported(FloatControl.Type.MASTER_...` 成立后进入代码块。
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels)));
        }
        return clip;
    }

    /**
     * 功能：加载所有音效样本。
     * 实现方式：遍历音效枚举并把可用音频资源放入 EnumMap 缓存。
     */
    private static Map<Effect, AudioSample> loadEffectSamples() {
        Map<Effect, AudioSample> samples = new EnumMap<>(Effect.class);
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `Effect effect : Effect.values()` 的循环规则逐次执行代码块。
        for (Effect effect : Effect.values()) {
            AudioSample sample = loadSample(effect.filename);
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `sample != null` 成立后进入代码块。
            if (sample != null) {
                samples.put(effect, sample);
            }
        }
        return samples;
    }

    /**
     * 功能：读取音频样本。
     * 实现方式：打开音频流并把数据读入字节数组，失败时返回 null。
     */
    private static AudioSample loadSample(String filename) {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (AudioInputStream stream = openAudioStream(filename);
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `stream == null` 成立后进入代码块。
            if (stream == null) {
                return null;
            }
            byte[] buffer = new byte[4096];
            int count;
            // 功能：在条件满足期间重复执行逻辑；实现方式：每轮判断 `(count = stream.read(buffer)) >= 0` 后继续或退出循环。
            while ((count = stream.read(buffer)) >= 0) {
                output.write(buffer, 0, count);
            }
            return new AudioSample(stream.getFormat(), output.toByteArray());
        } catch (IOException | UnsupportedAudioFileException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `IOException | UnsupportedAudioFileException excep...` 后执行错误提示、回滚或兜底处理。
            System.err.println("音频资源加载失败: " + filename + " (" + exception.getMessage() + ")");
            return null;
        }
    }

    /**
     * 功能：打开音频资源流。
     * 实现方式：先查找本地 assets/audio 文件，再回退到 classpath 资源。
     */
    private static AudioInputStream openAudioStream(String filename)
            throws IOException, UnsupportedAudioFileException {
        File file = new File(new File("assets", "audio"), filename);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `file.isFile()` 成立后进入代码块。
        if (file.isFile()) {
            return AudioSystem.getAudioInputStream(file);
        }
        InputStream resource = AppAudio.class.getResourceAsStream("/assets/audio/" + filename);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `resource != null` 成立后进入代码块。
        if (resource != null) {
            return AudioSystem.getAudioInputStream(new BufferedInputStream(resource));
        }
        return null;
    }

    /**
     * 功能：异步执行音频任务。
     * 实现方式：创建 daemon Thread 执行 Runnable，避免音频操作阻塞 Swing 界面。
     */
    private static void runAsync(String name, Runnable task) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * 功能：音频样本数据对象。
     * 实现方式：保存音频格式和字节数据，便于重复创建 Clip 播放。
     */
    private static final class AudioSample {
        private final AudioFormat format;
        private final byte[] data;

        /**
         * 功能：执行 AudioSample 相关逻辑。
         * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
         */
        AudioSample(AudioFormat format, byte[] data) {
            this.format = format;
            this.data = data;
        }
    }
}
