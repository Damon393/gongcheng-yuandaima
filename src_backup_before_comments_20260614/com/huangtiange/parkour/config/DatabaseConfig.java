package com.huangtiange.parkour.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class DatabaseConfig {
    private static final Path CONFIG_PATH = resolveConfigPath();

    private String host = "127.0.0.1";
    private int port = 3306;
    private String database = "parkour_game";
    private String username = "root";
    private String password = "";
    private boolean storedPassword;

    private static Path resolveConfigPath() {
        Path workingDirectoryPath = Paths.get("config", "db.properties");
        if (Files.exists(workingDirectoryPath)) {
            return workingDirectoryPath;
        }

        try {
            Path codeLocation = Paths.get(
                    DatabaseConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI()
            );
            Path applicationDirectory = Files.isDirectory(codeLocation) ? null : codeLocation.getParent();
            if (applicationDirectory != null) {
                Path bundledPath = applicationDirectory.resolve("config").resolve("db.properties");
                if (Files.exists(bundledPath) || Files.exists(applicationDirectory.resolve("小游戏.cfg"))) {
                    return bundledPath;
                }
            }
        } catch (Exception ignored) {
            // Keep the ordinary Eclipse working-directory behavior as a fallback.
        }
        return workingDirectoryPath;
    }

    public static DatabaseConfig load() {
        DatabaseConfig config = new DatabaseConfig();
        if (!Files.exists(CONFIG_PATH)) {
            return config;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
            properties.load(input);
            config.host = properties.getProperty("host", config.host).trim();
            config.port = Integer.parseInt(properties.getProperty("port", String.valueOf(config.port)).trim());
            config.database = properties.getProperty("database", config.database).trim();
            config.username = properties.getProperty("username", config.username).trim();
            config.password = properties.getProperty("password", "");
            config.storedPassword = !config.password.isEmpty();
        } catch (IOException | NumberFormatException exception) {
            System.err.println("数据库配置读取失败，将使用默认参数: " + exception.getMessage());
        }

        String environmentPassword = System.getenv("PARKOUR_DB_PASSWORD");
        if (environmentPassword != null && !environmentPassword.isEmpty()) {
            config.password = environmentPassword;
        }
        return config;
    }

    public void save(boolean includePassword) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("host", host);
        properties.setProperty("port", String.valueOf(port));
        properties.setProperty("database", database);
        properties.setProperty("username", username);
        properties.setProperty("password", includePassword ? password : "");

        Files.createDirectories(CONFIG_PATH.getParent());
        try (OutputStream output = Files.newOutputStream(CONFIG_PATH)) {
            properties.store(output, "Mini Game MySQL connection settings");
        }
        storedPassword = includePassword && !password.isEmpty();
    }

    public String buildServerUrl() {
        return "jdbc:mysql://" + host + ":" + port
                + "/?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8";
    }

    public String buildDatabaseUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8";
    }

    public void validate() {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("数据库地址不能为空。");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("数据库端口不正确。");
        }
        if (database == null || !database.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("数据库名称只能包含字母、数字和下划线。");
        }
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("数据库用户名不能为空。");
        }
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password == null ? "" : password;
    }

    public boolean hasStoredPassword() {
        return storedPassword;
    }
}
