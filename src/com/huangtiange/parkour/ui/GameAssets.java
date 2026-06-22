package com.huangtiange.parkour.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/**
 * 功能：游戏图片资源工具类。
 * 实现方式：统一加载、裁剪、缩放和绘制角色、旗帜、插画等图片资源。
 */
public final class GameAssets {
    private static final int DEFAULT_CHARACTER_HEIGHT = 92;
    private static final long WALKING_FRAME_DURATION_MILLISECONDS = 120;
    private static final BufferedImage WALKING_CHARACTER = load("player_walk.png");
    private static final BufferedImage[] WALKING_FRAMES = loadWalkingFrames("player_walk_sheet.jpg");
    private static final BufferedImage JUMPING_CHARACTER = load("player_jump.png");
    private static final BufferedImage DEAD_CHARACTER = loadTrimmed("player_dead.jpg");
    private static final BufferedImage FLAG = load("flag.png");
    private static final BufferedImage LOGIN_ILLUSTRATION = load("login_illustration.png");
    private static final Map<BufferedImage, Map<Long, BufferedImage>> SCALED_IMAGE_CACHE = new IdentityHashMap<>();

    /**
     * 功能：执行 GameAssets 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private GameAssets() {
    }

    /**
     * 功能：绘制玩家角色。
     * 实现方式：根据跳跃和行走状态选择图片或帧动画，并按高度缩放绘制。
     */
    public static void drawCharacter(Graphics2D graphics, int centerX, int baselineY, boolean jumping) {
        drawCharacter(graphics, centerX, baselineY, jumping, false, DEFAULT_CHARACTER_HEIGHT);
    }

    /**
     * 功能：绘制玩家角色。
     * 实现方式：根据跳跃和行走状态选择图片或帧动画，并按高度缩放绘制。
     */
    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            boolean walking
    ) {
        drawCharacter(graphics, centerX, baselineY, jumping, walking, DEFAULT_CHARACTER_HEIGHT);
    }

    /**
     * 功能：绘制玩家角色。
     * 实现方式：根据跳跃和行走状态选择图片或帧动画，并按高度缩放绘制。
     */
    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            int height
    ) {
        drawCharacter(graphics, centerX, baselineY, jumping, false, height);
    }

    /**
     * 功能：绘制玩家角色。
     * 实现方式：根据跳跃和行走状态选择图片或帧动画，并按高度缩放绘制。
     */
    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            boolean walking,
            int height
    ) {
        BufferedImage image = jumping ? JUMPING_CHARACTER : walkingCharacter(walking);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `image == null` 成立后进入代码块。
        if (image == null) {
            drawFallbackCharacter(graphics, centerX, baselineY, height);
            return;
        }
        int width = Math.max(1, Math.round(height * image.getWidth() / (float) image.getHeight()));
        graphics.drawImage(getScaledImage(image, width, height), centerX - width / 2, baselineY - height, null);
    }

    /**
     * 功能：选择行走帧图片。
     * 实现方式：根据当前时间和帧间隔在行走精灵图帧之间切换。
     */
    private static BufferedImage walkingCharacter(boolean walking) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `!walking || WALKING_FRAMES.length == 0` 成立后进入代码块。
        if (!walking || WALKING_FRAMES.length == 0) {
            return WALKING_CHARACTER;
        }
        long animationFrame = System.currentTimeMillis() / WALKING_FRAME_DURATION_MILLISECONDS;
        return WALKING_FRAMES[(int) (animationFrame % WALKING_FRAMES.length)];
    }

    /**
     * 功能：绘制死亡角色。
     * 实现方式：优先使用死亡图片，缺失时用简单线条兜底绘制。
     */
    public static void drawDeadCharacter(Graphics2D graphics, int centerX, int baselineY, int height) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `DEAD_CHARACTER == null` 成立后进入代码块。
        if (DEAD_CHARACTER == null) {
            graphics.drawOval(centerX - height, baselineY - height / 2, height, height / 2);
            graphics.drawLine(centerX - height / 2, baselineY - height / 4, centerX + height, baselineY);
            return;
        }
        int width = Math.max(1, Math.round(height * DEAD_CHARACTER.getWidth() / (float) DEAD_CHARACTER.getHeight()));
        graphics.drawImage(
                getScaledImage(DEAD_CHARACTER, width, height),
                centerX - width / 2,
                baselineY - height,
                null
        );
    }

    /**
     * 功能：绘制终点旗帜。
     * 实现方式：按指定高度缩放旗帜图片，缺失时绘制线条旗帜。
     */
    public static void drawFlag(Graphics2D graphics, int poleX, int baselineY, int height) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `FLAG == null` 成立后进入代码块。
        if (FLAG == null) {
            drawFallbackFlag(graphics, poleX, baselineY, height);
            return;
        }
        int width = Math.max(1, Math.round(height * FLAG.getWidth() / (float) FLAG.getHeight()));
        int poleOffset = Math.max(4, width / 14);
        graphics.drawImage(getScaledImage(FLAG, width, height), poleX - poleOffset, baselineY - height, null);
    }

    /**
     * 功能：绘制登录插画。
     * 实现方式：按面板可用区域等比例缩放登录插图并居中显示。
     */
    public static void drawLoginIllustration(Graphics2D graphics, int areaWidth, int areaHeight) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `LOGIN_ILLUSTRATION == null || areaWidth <= 0 || a...` 成立后进入代码块。
        if (LOGIN_ILLUSTRATION == null || areaWidth <= 0 || areaHeight <= 0) {
            return;
        }
        double scale = Math.min(
                areaWidth / (double) LOGIN_ILLUSTRATION.getWidth(),
                areaHeight / (double) LOGIN_ILLUSTRATION.getHeight()
        );
        int width = Math.max(1, (int) Math.round(LOGIN_ILLUSTRATION.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(LOGIN_ILLUSTRATION.getHeight() * scale));
        int x = (areaWidth - width) / 2;
        int y = (areaHeight - height) / 2;
        graphics.drawImage(getScaledImage(LOGIN_ILLUSTRATION, width, height), x, y, null);
    }

    /**
     * 功能：获取缩放图片。
     * 实现方式：按宽高作为缓存键复用缩放结果，避免每帧重复缩放。
     */
    private static BufferedImage getScaledImage(BufferedImage source, int width, int height) {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `source == null || width <= 0 || height <= 0` 成立后进入代码块。
        if (source == null || width <= 0 || height <= 0) {
            return source;
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `source.getWidth() == width && source.getHeight() ...` 成立后进入代码块。
        if (source.getWidth() == width && source.getHeight() == height) {
            return source;
        }
        long sizeKey = ((long) width << 32) ^ (height & 0xffffffffL);
        Map<Long, BufferedImage> cachedSizes = SCALED_IMAGE_CACHE.computeIfAbsent(
                source,
                ignored -> new HashMap<>()
        );
        BufferedImage cached = cachedSizes.get(sizeKey);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `cached != null` 成立后进入代码块。
        if (cached != null) {
            return cached;
        }
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D scaledGraphics = scaled.createGraphics();
        scaledGraphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );
        scaledGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        scaledGraphics.drawImage(source, 0, 0, width, height, null);
        scaledGraphics.dispose();
        cachedSizes.put(sizeKey, scaled);
        return scaled;
    }

    /**
     * 功能：加载配置或资源。
     * 实现方式：先读取 classpath 或本地文件，失败时使用默认值或返回空结果。
     */
    private static BufferedImage load(String filename) {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (InputStream stream = GameAssets.class.getResourceAsStream("/assets/" + filename)) {
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `stream != null` 成立后进入代码块。
            if (stream != null) {
                return ImageIO.read(stream);
            }
        } catch (IOException ignored) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `IOException ignored` 后执行错误提示、回滚或兜底处理。
        }

        File file = new File("assets", filename);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `file.isFile()` 成立后进入代码块。
        if (file.isFile()) {
            // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
            try {
                return ImageIO.read(file);
            } catch (IOException ignored) {
                // 功能：捕获并处理异常情况；实现方式：匹配 `IOException ignored` 后执行错误提示、回滚或兜底处理。
            }
        }
        return null;
    }

    /**
     * 功能：加载行走动画帧。
     * 实现方式：把精灵图横向切成多帧，并裁掉浅色背景。
     */
    private static BufferedImage[] loadWalkingFrames(String filename) {
        BufferedImage spriteSheet = load(filename);
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `spriteSheet == null` 成立后进入代码块。
        if (spriteSheet == null) {
            return new BufferedImage[0];
        }
        BufferedImage[] frames = new BufferedImage[4];
        int frameWidth = spriteSheet.getWidth() / frames.length;
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int index = 0; index < frames.length; index++` 的循环规则逐次执行代码块。
        for (int index = 0; index < frames.length; index++) {
            int x = index * frameWidth;
            int width = index == frames.length - 1 ? spriteSheet.getWidth() - x : frameWidth;
            frames[index] = trimLightBackground(spriteSheet.getSubimage(x, 0, width, spriteSheet.getHeight()));
        }
        return frames;
    }

    /**
     * 功能：加载并裁剪图片。
     * 实现方式：读取图片后把浅色背景转为透明区域。
     */
    private static BufferedImage loadTrimmed(String filename) {
        BufferedImage image = load(filename);
        return image == null ? null : trimLightBackground(image);
    }

    /**
     * 功能：裁剪浅色背景。
     * 实现方式：遍历像素计算非浅色区域边界，并生成透明背景的新图片。
     */
    private static BufferedImage trimLightBackground(BufferedImage source) {
        int minimumX = source.getWidth();
        int minimumY = source.getHeight();
        int maximumX = -1;
        int maximumY = -1;
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int y = 0; y < source.getHeight(); y++` 的循环规则逐次执行代码块。
        for (int y = 0; y < source.getHeight(); y++) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int x = 0; x < source.getWidth(); x++` 的循环规则逐次执行代码块。
            for (int x = 0; x < source.getWidth(); x++) {
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `isLightBackground(source.getRGB(x, y))` 成立后进入代码块。
                if (isLightBackground(source.getRGB(x, y))) {
                    continue;
                }
                minimumX = Math.min(minimumX, x);
                minimumY = Math.min(minimumY, y);
                maximumX = Math.max(maximumX, x);
                maximumY = Math.max(maximumY, y);
            }
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `maximumX < minimumX || maximumY < minimumY` 成立后进入代码块。
        if (maximumX < minimumX || maximumY < minimumY) {
            return source;
        }
        BufferedImage frame = new BufferedImage(
                maximumX - minimumX + 1,
                maximumY - minimumY + 1,
                BufferedImage.TYPE_INT_ARGB
        );
        // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int y = minimumY; y <= maximumY; y++` 的循环规则逐次执行代码块。
        for (int y = minimumY; y <= maximumY; y++) {
            // 功能：循环处理一组数据或固定次数任务；实现方式：按照 `int x = minimumX; x <= maximumX; x++` 的循环规则逐次执行代码块。
            for (int x = minimumX; x <= maximumX; x++) {
                int pixel = source.getRGB(x, y);
                frame.setRGB(x - minimumX, y - minimumY, isLightBackground(pixel) ? 0x00000000 : pixel);
            }
        }
        return frame;
    }

    /**
     * 功能：判断像素是否为浅色背景。
     * 实现方式：拆分 RGB 通道并按阈值判断是否接近白色。
     */
    private static boolean isLightBackground(int pixel) {
        Color color = new Color(pixel, true);
        return color.getRed() >= 242 && color.getGreen() >= 242 && color.getBlue() >= 242;
    }

    /**
     * 功能：绘制角色兜底图形。
     * 实现方式：在图片缺失时用简单线条和圆形表示人物。
     */
    private static void drawFallbackCharacter(Graphics2D graphics, int centerX, int baselineY, int height) {
        double scale = height / 82.0;
        int headSize = (int) Math.round(22 * scale);
        int headY = baselineY - height;
        graphics.drawOval(centerX - headSize / 2, headY, headSize, headSize);
        graphics.drawLine(centerX, baselineY - (int) Math.round(60 * scale), centerX,
                baselineY - (int) Math.round(26 * scale));
        graphics.drawLine(centerX, baselineY - (int) Math.round(51 * scale),
                centerX - (int) Math.round(20 * scale), baselineY - (int) Math.round(38 * scale));
        graphics.drawLine(centerX, baselineY - (int) Math.round(51 * scale),
                centerX + (int) Math.round(20 * scale), baselineY - (int) Math.round(40 * scale));
        graphics.drawLine(centerX, baselineY - (int) Math.round(26 * scale),
                centerX - (int) Math.round(18 * scale), baselineY);
        graphics.drawLine(centerX, baselineY - (int) Math.round(26 * scale),
                centerX + (int) Math.round(18 * scale), baselineY);
    }

    /**
     * 功能：绘制旗帜兜底图形。
     * 实现方式：在图片缺失时用线段和多边形表示终点旗帜。
     */
    private static void drawFallbackFlag(Graphics2D graphics, int poleX, int baselineY, int height) {
        int flagWidth = Math.max(34, height / 2);
        int flagTop = baselineY - height;
        graphics.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.drawLine(poleX, baselineY, poleX, flagTop);
        int[] flagX = {poleX, poleX + flagWidth, poleX};
        int[] flagY = {flagTop, flagTop + height / 5, flagTop + height * 2 / 5};
        graphics.drawPolygon(flagX, flagY, 3);
    }
}
