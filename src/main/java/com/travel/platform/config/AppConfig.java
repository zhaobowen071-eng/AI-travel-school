package com.travel.platform.config;

/**
 * Application configuration reader.
 * Reads all configuration from environment variables with sensible defaults.
 * No hardcoded secrets.
 *
 * <p>Required env vars: DEEPSEEK_API_KEY</p>
 */
public final class AppConfig {

    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;
    private static final String DEEPSEEK_API_KEY;
    private static final String DEEPSEEK_BASE_URL;
    private static final String DEEPSEEK_MODEL;
    private static final int DEEPSEEK_MAX_TOKENS;
    private static final double DEEPSEEK_TEMPERATURE;
    private static final int DEEPSEEK_CONNECT_TIMEOUT;
    private static final int DEEPSEEK_READ_TIMEOUT;
    private static final int DEEPSEEK_MAX_RETRIES;

    static {
        DB_URL = getEnv("DB_URL",
                "jdbc:mysql://localhost:3306/travel_platform"
                        + "?useSSL=false&allowPublicKeyRetrieval=true"
                        + "&serverTimezone=Asia/Shanghai&characterEncoding=utf8mb4");
        DB_USER = getEnv("DB_USER", "root");
        DB_PASSWORD = getEnv("DB_PASSWORD", "");
        DEEPSEEK_API_KEY = getEnv("DEEPSEEK_API_KEY", null);
        DEEPSEEK_BASE_URL = getEnv("DEEPSEEK_BASE_URL", "https://api.deepseek.com");
        DEEPSEEK_MODEL = getEnv("DEEPSEEK_MODEL", "deepseek-chat");
        DEEPSEEK_MAX_TOKENS = getEnvInt("DEEPSEEK_MAX_TOKENS", 4096);
        DEEPSEEK_TEMPERATURE = getEnvDouble("DEEPSEEK_TEMPERATURE", 0.6);
        DEEPSEEK_CONNECT_TIMEOUT = getEnvInt("DEEPSEEK_CONNECT_TIMEOUT", 10000);
        DEEPSEEK_READ_TIMEOUT = getEnvInt("DEEPSEEK_READ_TIMEOUT", 60000);
        DEEPSEEK_MAX_RETRIES = getEnvInt("DEEPSEEK_MAX_RETRIES", 3);

        // Validate required configs at startup
        if (DEEPSEEK_API_KEY == null || DEEPSEEK_API_KEY.isEmpty()) {
            System.err.println("[WARN] DEEPSEEK_API_KEY is not set. AI trip generation will fail.");
        }
    }

    // Private constructor: utility class
    private AppConfig() {
    }

    // ---------- Database Config ----------

    public static String getDbUrl() {
        return DB_URL;
    }

    public static String getDbUser() {
        return DB_USER;
    }

    public static String getDbPassword() {
        return DB_PASSWORD;
    }

    // ---------- DeepSeek API Config ----------

    public static String getDeepseekApiKey() {
        return DEEPSEEK_API_KEY;
    }

    public static String getDeepseekBaseUrl() {
        return DEEPSEEK_BASE_URL;
    }

    public static String getDeepseekModel() {
        return DEEPSEEK_MODEL;
    }

    public static int getDeepseekMaxTokens() {
        return DEEPSEEK_MAX_TOKENS;
    }

    public static double getDeepseekTemperature() {
        return DEEPSEEK_TEMPERATURE;
    }

    public static int getDeepseekConnectTimeout() {
        return DEEPSEEK_CONNECT_TIMEOUT;
    }

    public static int getDeepseekReadTimeout() {
        return DEEPSEEK_READ_TIMEOUT;
    }

    public static int getDeepseekMaxRetries() {
        return DEEPSEEK_MAX_RETRIES;
    }

    // ---------- Helper Methods ----------

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        if (value == null && System.getProperty(key) != null) {
            return System.getProperty(key);
        }
        return defaultValue;
    }

    private static int getEnvInt(String key, int defaultValue) {
        String value = getEnv(key, null);
        if (value != null && !value.isEmpty()) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                System.err.println("[WARN] Invalid integer for " + key + ": " + value
                        + ", using default " + defaultValue);
            }
        }
        return defaultValue;
    }

    private static double getEnvDouble(String key, double defaultValue) {
        String value = getEnv(key, null);
        if (value != null && !value.isEmpty()) {
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                System.err.println("[WARN] Invalid double for " + key + ": " + value
                        + ", using default " + defaultValue);
            }
        }
        return defaultValue;
    }
}
