package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String HOST     = "localhost";
    private static final String PORT     = "3306";
    private static final String DATABASE = "taskflow_db";
    private static final String USER     = "root";
    private static final String PASSWORD = "Mfk@2006"; // ← change this

    private static final String URL =
        "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
        + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
        + "&useUnicode=true&characterEncoding=UTF-8";

    private static Connection instance;

    public static Connection get() throws SQLException {
        if (instance == null || instance.isClosed()) {
            ensureDatabaseExists();
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                throw new SQLException("MySQL driver not found. Add mysql-connector-j to pom.xml", e);
            }
            instance = DriverManager.getConnection(URL, USER, PASSWORD);
        }
        return instance;
    }

    private static void ensureDatabaseExists() throws SQLException {
        String baseUrl = "jdbc:mysql://" + HOST + ":" + PORT
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver not found.", e);
        }
        try (Connection c = DriverManager.getConnection(baseUrl, USER, PASSWORD);
             Statement  s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DATABASE
                + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
    }

    public static void close() {
        if (instance != null) {
            try { instance.close(); } catch (SQLException ignored) {}
            instance = null;
        }
    }
}
