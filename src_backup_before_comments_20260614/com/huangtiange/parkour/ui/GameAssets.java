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

    private GameAssets() {
    }

    public static void drawCharacter(Graphics2D graphics, int centerX, int baselineY, boolean jumping) {
        drawCharacter(graphics, centerX, baselineY, jumping, false, DEFAULT_CHARACTER_HEIGHT);
    }

    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            boolean walking
    ) {
        drawCharacter(graphics, centerX, baselineY, jumping, walking, DEFAULT_CHARACTER_HEIGHT);
    }

    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            int height
    ) {
        drawCharacter(graphics, centerX, baselineY, jumping, false, height);
    }

    public static void drawCharacter(
            Graphics2D graphics,
            int centerX,
            int baselineY,
            boolean jumping,
            boolean walking,
            int height
    ) {
        BufferedImage image = jumping ? JUMPING_CHARACTER : walkingCharacter(walking);
        if (image == null) {
            drawFallbackCharacter(graphics, centerX, baselineY, height);
            return;
        }
        int width = Math.max(1, Math.round(height * image.getWidth() / (float) image.getHeight()));
        graphics.drawImage(getScaledImage(image, width, height), centerX - width / 2, baselineY - height, null);
    }

    private static BufferedImage walkingCharacter(boolean walking) {
        if (!walking || WALKING_FRAMES.length == 0) {
            return WALKING_CHARACTER;
        }
        long animationFrame = System.currentTimeMillis() / WALKING_FRAME_DURATION_MILLISECONDS;
        return WALKING_FRAMES[(int) (animationFrame % WALKING_FRAMES.length)];
    }

    public static void drawDeadCharacter(Graphics2D graphics, int centerX, int baselineY, int height) {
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

    public static void drawFlag(Graphics2D graphics, int poleX, int baselineY, int height) {
        if (FLAG == null) {
            drawFallbackFlag(graphics, poleX, baselineY, height);
            return;
        }
        int width = Math.max(1, Math.round(height * FLAG.getWidth() / (float) FLAG.getHeight()));
        int poleOffset = Math.max(4, width / 14);
        graphics.drawImage(getScaledImage(FLAG, width, height), poleX - poleOffset, baselineY - height, null);
    }

    public static void drawLoginIllustration(Graphics2D graphics, int areaWidth, int areaHeight) {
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

    private static BufferedImage getScaledImage(BufferedImage source, int width, int height) {
        if (source == null || width <= 0 || height <= 0) {
            return source;
        }
        if (source.getWidth() == width && source.getHeight() == height) {
            return source;
        }
        long sizeKey = ((long) width << 32) ^ (height & 0xffffffffL);
        Map<Long, BufferedImage> cachedSizes = SCALED_IMAGE_CACHE.computeIfAbsent(
                source,
                ignored -> new HashMap<>()
        );
        BufferedImage cached = cachedSizes.get(sizeKey);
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

    private static BufferedImage load(String filename) {
        try (InputStream stream = GameAssets.class.getResourceAsStream("/assets/" + filename)) {
            if (stream != null) {
                return ImageIO.read(stream);
            }
        } catch (IOException ignored) {
        }

        File file = new File("assets", filename);
        if (file.isFile()) {
            try {
                return ImageIO.read(file);
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private static BufferedImage[] loadWalkingFrames(String filename) {
        BufferedImage spriteSheet = load(filename);
        if (spriteSheet == null) {
            return new BufferedImage[0];
        }
        BufferedImage[] frames = new BufferedImage[4];
        int frameWidth = spriteSheet.getWidth() / frames.length;
        for (int index = 0; index < frames.length; index++) {
            int x = index * frameWidth;
            int width = index == frames.length - 1 ? spriteSheet.getWidth() - x : frameWidth;
            frames[index] = trimLightBackground(spriteSheet.getSubimage(x, 0, width, spriteSheet.getHeight()));
        }
        return frames;
    }

    private static BufferedImage loadTrimmed(String filename) {
        BufferedImage image = load(filename);
        return image == null ? null : trimLightBackground(image);
    }

    private static BufferedImage trimLightBackground(BufferedImage source) {
        int minimumX = source.getWidth();
        int minimumY = source.getHeight();
        int maximumX = -1;
        int maximumY = -1;
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                if (isLightBackground(source.getRGB(x, y))) {
                    continue;
                }
                minimumX = Math.min(minimumX, x);
                minimumY = Math.min(minimumY, y);
                maximumX = Math.max(maximumX, x);
                maximumY = Math.max(maximumY, y);
            }
        }
        if (maximumX < minimumX || maximumY < minimumY) {
            return source;
        }
        BufferedImage frame = new BufferedImage(
                maximumX - minimumX + 1,
                maximumY - minimumY + 1,
                BufferedImage.TYPE_INT_ARGB
        );
        for (int y = minimumY; y <= maximumY; y++) {
            for (int x = minimumX; x <= maximumX; x++) {
                int pixel = source.getRGB(x, y);
                frame.setRGB(x - minimumX, y - minimumY, isLightBackground(pixel) ? 0x00000000 : pixel);
            }
        }
        return frame;
    }

    private static boolean isLightBackground(int pixel) {
        Color color = new Color(pixel, true);
        return color.getRed() >= 242 && color.getGreen() >= 242 && color.getBlue() >= 242;
    }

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
