package com.huangtiange.parkour.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * 功能：数据库连接配置对象。
 * 实现方式：读取、保存并校验 MySQL 连接参数，同时生成 JDBC 连接字符串。
 */
public class DatabaseConfig {
    private static final Path CONFIG_PATH = resolveConfigPath();

    private String host = "127.0.0.1";
    private int port = 3306;
    private String database = "parkour_game";
    private String username = "root";
    private String password = "";
    private boolean storedPassword;

    /**
     * 功能：确定数据库配置文件路径。
     * 实现方式：优先查找工作目录配置，再尝试应用所在目录，最后回退到默认路径。
     */
    private static Path resolveConfigPath() {
        Path workingDirectoryPath = Paths.get("config", "db.properties");
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `Files.exists(workingDirectoryPath)` 成立后进入代码块。
        if (Files.exists(workingDirectoryPath)) {
            return workingDirectoryPath;
        }

        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try {
            Path codeLocation = Paths.get(
                    DatabaseConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI()
            );
            Path applicationDirectory = Files.isDirectory(codeLocation) ? null : codeLocation.getParent();
            // 功能：根据条件选择是否执行该分支；实现方式：判断 `applicationDirectory != null` 成立后进入代码块。
            if (applicationDirectory != null) {
                Path bundledPath = applicationDirectory.resolve("config").resolve("db.properties");
                // 功能：根据条件选择是否执行该分支；实现方式：判断 `Files.exists(bundledPath) || Files.exists(applica...` 成立后进入代码块。
                if (Files.exists(bundledPath) || Files.exists(applicationDirectory.resolve("小游戏.cfg"))) {
                    return bundledPath;
                }
            }
        } catch (Exception ignored) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `Exception ignored` 后执行错误提示、回滚或兜底处理。
            // Keep the ordinary Eclipse working-directory behavior as a fallback.
        }
        return workingDirectoryPath;
    }

    /**
     * 功能：加载配置或资源。
     * 实现方式：先读取 classpath 或本地文件，失败时使用默认值或返回空结果。
     */
    public static DatabaseConfig load() {
        DatabaseConfig config = new DatabaseConfig();
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `!Files.exists(CONFIG_PATH)` 成立后进入代码块。
        if (!Files.exists(CONFIG_PATH)) {
            return config;
        }

        Properties properties = new Properties();
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
            properties.load(input);
            config.host = properties.getProperty("host", config.host).trim();
            config.port = Integer.parseInt(properties.getProperty("port", String.valueOf(config.port)).trim());
            config.database = properties.getProperty("database", config.database).trim();
            config.username = properties.getProperty("username", config.username).trim();
            config.password = properties.getProperty("password", "");
            config.storedPassword = !config.password.isEmpty();
        } catch (IOException | NumberFormatException exception) {
            // 功能：捕获并处理异常情况；实现方式：匹配 `IOException | NumberFormatException exception` 后执行错误提示、回滚或兜底处理。
            System.err.println("数据库配置读取失败，将使用默认参数: " + exception.getMessage());
        }

        String environmentPassword = System.getenv("PARKOUR_DB_PASSWORD");
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `environmentPassword != null && !environmentPasswo...` 成立后进入代码块。
        if (environmentPassword != null && !environmentPassword.isEmpty()) {
            config.password = environmentPassword;
        }
        return config;
    }

    /**
     * 功能：保存当前配置。
     * 实现方式：把字段写入 Properties，并根据用户选择决定是否保存密码。
     */
    public void save(boolean includePassword) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("host", host);
        properties.setProperty("port", String.valueOf(port));
        properties.setProperty("database", database);
        properties.setProperty("username", username);
        properties.setProperty("password", includePassword ? password : "");

        Files.createDirectories(CONFIG_PATH.getParent());
        // 功能：执行可能失败的资源或数据库/文件操作；实现方式：用 try 代码块包裹风险逻辑，交给 catch 或自动关闭机制处理异常。
        try (OutputStream output = Files.newOutputStream(CONFIG_PATH)) {
            properties.store(output, "Mini Game MySQL connection settings");
        }
        storedPassword = includePassword && !password.isEmpty();
    }

    /**
     * 功能：生成服务器级 JDBC 地址。
     * 实现方式：拼接主机、端口和 MySQL 参数，用于创建数据库前的连接。
     */
    public String buildServerUrl() {
        return "jdbc:mysql://" + host + ":" + port
                + "/?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8";
    }

    /**
     * 功能：生成数据库级 JDBC 地址。
     * 实现方式：拼接主机、端口、数据库名和连接参数，用于业务 SQL 操作。
     */
    public String buildDatabaseUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8";
    }

    /**
     * 功能：校验数据库配置。
     * 实现方式：检查地址、端口、数据库名和用户名是否合法，不合法时抛出异常。
     */
    public void validate() {
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `host == null || host.trim().isEmpty()` 成立后进入代码块。
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("数据库地址不能为空。");
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `port < 1 || port > 65535` 成立后进入代码块。
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("数据库端口不正确。");
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `database == null || !database.matches("[A-Za-z0-9...` 成立后进入代码块。
        if (database == null || !database.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("数据库名称只能包含字母、数字和下划线。");
        }
        // 功能：根据条件选择是否执行该分支；实现方式：判断 `username == null || username.trim().isEmpty()` 成立后进入代码块。
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("数据库用户名不能为空。");
        }
    }

    /**
     * 功能：获取Host值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public String getHost() {
        return host;
    }

    /**
     * 功能：设置Host值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public void setHost(String host) {
        this.host = host;
    }

    /**
     * 功能：获取Port值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public int getPort() {
        return port;
    }

    /**
     * 功能：设置Port值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public void setPort(int port) {
        this.port = port;
    }

    /**
     * 功能：获取Database值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public String getDatabase() {
        return database;
    }

    /**
     * 功能：设置Database值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public void setDatabase(String database) {
        this.database = database;
    }

    /**
     * 功能：获取Username值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public String getUsername() {
        return username;
    }

    /**
     * 功能：设置Username值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * 功能：获取Password值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public String getPassword() {
        return password;
    }

    /**
     * 功能：设置Password值。
     * 实现方式：把传入参数保存到对象字段，并在需要时同步相关状态。
     */
    public void setPassword(String password) {
        this.password = password == null ? "" : password;
    }

    /**
     * 功能：判断hasStoredPassword对应状态。
     * 实现方式：根据对象字段、坐标或集合内容返回布尔结果。
     */
    public boolean hasStoredPassword() {
        return storedPassword;
    }
}
