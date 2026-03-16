package hrms.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DbInit.java  —  Singleton DB Connection
 * package: hrms.db
 *
 * Week 4: Singleton Pattern
 * All DAOs call DbInit.getConnection() — same connection every time.
 *
 * HOW TO SET UP:
 *   1. Open MySQL Workbench
 *   2. Create schema:  CREATE DATABASE hrms_db CHARACTER SET utf8mb4;
 *   3. Run hrms_schema.sql to create all tables
 *   4. Update PASSWORD below to match your MySQL root password
 */
public class DbInit {

    private static final String URL      = "jdbc:mysql://localhost:3306/hrms_db"
                                         + "?useSSL=false"
                                         + "&serverTimezone=UTC"
                                         + "&allowPublicKeyRetrieval=true"
                                         + "&useUnicode=true"
                                         + "&characterEncoding=UTF-8";
    private static final String USER     = "root";
    private static final String PASSWORD = "your_password_here"; // <-- change this

    // Singleton instance
    private static DbInit    instance;
    private        Connection connection;

    private DbInit() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            this.connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("[DbInit] Connected to hrms_db successfully.");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                "[DbInit] MySQL Driver not found! Add mysql-connector-j to pom.xml", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                "[DbInit] Cannot connect to DB. Check URL / username / password.\n"
                + "URL: " + URL, e);
        }
    }

    public static DbInit getInstance() {
        if (instance == null) {
            instance = new DbInit();
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("[DbInit] Reconnected to hrms_db.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("[DbInit] Reconnection failed.", e);
        }
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DbInit] Connection closed.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
