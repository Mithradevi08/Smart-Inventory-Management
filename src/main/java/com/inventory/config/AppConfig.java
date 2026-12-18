package com.inventory.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Loads database configuration from system properties, environment variables,
 * .env file, or config.properties without ever hardcoding credentials.
 */
public class AppConfig {

    private final String host;
    private final int port;
    private final String databaseName;
    private final String username;
    private final String password;

    public AppConfig() {
        Map<String, String> envFile = loadDotEnv(Paths.get(".env"));
        Properties propsFile = loadProperties(Paths.get("config.properties"));

        this.host = resolve("DB_HOST", "db.host", "localhost", envFile, propsFile);
        this.port = Integer.parseInt(resolve("DB_PORT", "db.port", "3306", envFile, propsFile));
        this.databaseName = resolve("DB_NAME", "db.name", "inventory_management", envFile, propsFile);
        this.username = resolve("DB_USER", "db.user", "root", envFile, propsFile);
        this.password = resolve("DB_PASSWORD", "db.password", "", envFile, propsFile);
    }

    public AppConfig(String host, int port, String databaseName, String username, String password) {
        this.host = host;
        this.port = port;
        this.databaseName = databaseName;
        this.username = username;
        this.password = password == null ? "" : password;
    }

    private String resolve(String envKey, String propKey, String defaultVal,
                           Map<String, String> envFile, Properties propsFile) {
        String sysProp = System.getProperty(envKey);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String dotEnvVal = envFile.get(envKey);
        if (dotEnvVal != null && !dotEnvVal.isBlank()) {
            return dotEnvVal.trim();
        }
        String propVal = propsFile.getProperty(propKey);
        if (propVal != null && !propVal.isBlank()) {
            return propVal.trim();
        }
        return defaultVal;
    }

    private Map<String, String> loadDotEnv(Path path) {
        Map<String, String> map = new HashMap<>();
        if (!Files.exists(path)) {
            return map;
        }
        try {
            for (String rawLine : Files.readAllLines(path)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int idx = line.indexOf('=');
                if (idx > 0) {
                    String key = line.substring(0, idx).trim();
                    String value = line.substring(idx + 1).trim();
                    if ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'"))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    map.put(key, value);
                }
            }
        } catch (IOException ignored) {
            // Handled downstream when database connection is attempted.
        }
        return map;
    }

    private Properties loadProperties(Path path) {
        Properties props = new Properties();
        if (!Files.exists(path)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException ignored) {
            // Handled downstream when database connection is attempted.
        }
        return props;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public boolean hasPasswordConfigured() {
        return password != null && !password.isEmpty();
    }

    public String getServerJdbcUrl() {
        return String.format(
                "jdbc:mysql://%s:%d/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port);
    }

    public String getDatabaseJdbcUrl() {
        return String.format(
                "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port, databaseName);
    }
}
