package com.yantu.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Properties;

public final class AppConfig {
    public static final String CONFIG_PROPERTY = "yantu.config";
    private static final String CLASSPATH_CONFIG = "application.properties";

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = new Properties();
        this.properties.putAll(properties);
    }

    public static AppConfig load() {
        String externalConfig = System.getProperty(CONFIG_PROPERTY);
        if (externalConfig != null && !externalConfig.isBlank()) {
            return loadFromFile(Path.of(externalConfig));
        }
        return loadFromClasspath(CLASSPATH_CONFIG);
    }

    public static AppConfig from(Properties properties) {
        return new AppConfig(Objects.requireNonNull(properties, "properties"));
    }

    public String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required config: " + key);
        }
        return value.trim();
    }

    public String get(String key, String defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    public int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : Integer.parseInt(value.trim());
    }

    public long getLong(String key, long defaultValue) {
        String value = properties.getProperty(key);
        return value == null || value.isBlank() ? defaultValue : Long.parseLong(value.trim());
    }

    public ZoneId getZoneId() {
        return ZoneId.of(get("app.timezone", "Asia/Shanghai"));
    }

    private static AppConfig loadFromFile(Path path) {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load config file: " + path, e);
        }
        return new AppConfig(properties);
    }

    private static AppConfig loadFromClasspath(String resourceName) {
        Properties properties = new Properties();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (InputStream input = loader.getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new IllegalStateException("Missing classpath config: " + resourceName);
            }
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to load classpath config: " + resourceName, e);
        }
        return new AppConfig(properties);
    }
}
