package com.group03.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads runtime settings from src/test/resources/config.properties.
 * Any property can be overridden at runtime via Maven -D flags (e.g. -Dbase.url=http://localhost:8080).
 */
public final class ConfigManager {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = ConfigManager.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new IllegalStateException("config.properties not found on test classpath");
            }
            PROPERTIES.load(is);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load config.properties", e);
        }
    }

    private ConfigManager() {
    }

    public static String get(String key) {
        String sysValue = System.getProperty(key);
        if (sysValue != null && !sysValue.isBlank()) {
            return sysValue.trim();
        }
        String propValue = PROPERTIES.getProperty(key);
        return propValue != null ? propValue.trim() : "";
    }

    public static String baseUrl() {
        String url = get("base.url");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static String adminUser() {
        return get("admin.user");
    }

    public static String adminPass() {
        return get("admin.pass");
    }

    public static String clientUser() {
        return get("client.user");
    }

    public static String clientPass() {
        return get("client.pass");
    }

    public static String browserChannel() {
        return get("browser.channel");
    }

    public static boolean isHeadless() {
        return Boolean.parseBoolean(get("headless"));
    }
}
