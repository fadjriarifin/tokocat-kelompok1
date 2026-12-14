package com.tokocat.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Mengelola koneksi JDBC dari aplikasi Java Swing ke database MySQL db_toko_cat.
 */
public class KoneksiDB {
    private static final String URL = resolveUrl();
    private static final String USER = envOr("DB_USER", "root");
    private static final String PASS = envOr("DB_PASS", "");
    private static Connection conn;

    private static String envOr(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static String resolveUrl() {
        String directUrl = System.getenv("DB_URL");
        if (directUrl != null && !directUrl.isBlank()) {
            return directUrl.trim();
        }
        String host = envOr("DB_HOST", "localhost");
        String port = envOr("DB_PORT", "3306");
        String dbName = envOr("DB_NAME", "db_toko_cat");
        boolean useSsl = "true".equalsIgnoreCase(envOr("DB_SSL", "false"));
        String sslParams = useSsl ? "useSSL=true&sslMode=REQUIRED" : "useSSL=false";
        return "jdbc:mysql://" + host + ":" + port + "/" + dbName + "?"
                + sslParams + "&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta&characterEncoding=UTF-8";
    }

    public static Connection getConnection() throws SQLException {
        if (conn == null || conn.isClosed()) {
            conn = DriverManager.getConnection(URL, USER, PASS);
        }
        return conn;
    }

    public static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
