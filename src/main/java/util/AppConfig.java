package util;

import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {
    private AppConfig() {
    }

    public static String get(String name) {
        String env = System.getenv(name);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = AppConfig.class.getClassLoader();
        }
        try (InputStream input = loader.getResourceAsStream("config.properties")) {
            if (input != null) {
                Properties prop = new Properties();
                prop.load(input);
                String value = prop.getProperty(name);
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}