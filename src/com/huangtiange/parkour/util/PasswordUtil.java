package com.huangtiange.parkour.util;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 功能：密码安全工具类。
 * 实现方式：生成随机盐并使用 PBKDF2WithHmacSHA256 计算/校验密码哈希。
 */
public final class PasswordUtil {
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 功能：执行 PasswordUtil 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    private PasswordUtil() {
    }

    /**
     * 功能：生成密码盐值。
     * 实现方式：使用 SecureRandom 生成随机字节并转成 Base64 字符串。
     */
    public static String newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * 功能：计算密码哈希。
     * 实现方式：用 PBKDF2WithHmacSHA256、盐值和固定迭代次数生成 Base64 哈希。
     */
    public static String hash(String password, String salt) {
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    Base64.getDecoder().decode(salt),
                    ITERATIONS,
                    KEY_LENGTH
            );
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `NoSuchAlgorithmException | InvalidKeySpecExceptio...` 后执行错误提示、回滚或兜底处理。
            throw new IllegalStateException("密码加密失败。", exception);
        }
    }

    /**
     * 功能：校验密码是否匹配。
     * 实现方式：重新计算输入密码的哈希并与数据库保存的哈希比较。
     */
    public static boolean matches(String password, String salt, String expectedHash) {
        return hash(password, salt).equals(expectedHash);
    }
}
