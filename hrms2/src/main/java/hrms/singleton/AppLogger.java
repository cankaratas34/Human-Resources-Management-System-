package hrms.singleton;

import hrms.db.DbInit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * AppLogger.java  —  Singleton Pattern
 * package: hrms.singleton
 * Week 4: Singleton Pattern
 * Maps to: audit_logs table
 *
 * Usage:
 *   AppLogger.getInstance().logCreate(userId, "employees", "Irem added");
 *   AppLogger.getInstance().logLogin(userId);
 */
public class AppLogger {

    private static AppLogger instance;

    private AppLogger() {
        System.out.println("[AppLogger] Initialized (Singleton).");
    }

    public static AppLogger getInstance() {
        if (instance == null) instance = new AppLogger();
        return instance;
    }

    public void log(Long userId, String actionType, String tableName, String details) {
        // Always print to console
        System.out.println("[LOG " + LocalDateTime.now() + "] "
            + actionType + " | " + tableName + " | " + details);

        // Write to DB
        String sql = "INSERT INTO audit_logs "
                   + "(user_id, action_type, table_name, details, ip_address) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try {
            Connection conn = DbInit.getInstance().getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            if (userId != null) ps.setLong(1, userId);
            else                ps.setNull(1, java.sql.Types.BIGINT);
            ps.setString(2, actionType);
            ps.setString(3, tableName);
            ps.setString(4, details);
            ps.setString(5, "127.0.0.1");
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) {
            System.err.println("[AppLogger] DB write failed: " + e.getMessage());
        }
    }

    public void logCreate (Long uid, String t, String d) { log(uid, "CREATE",  t, d); }
    public void logUpdate (Long uid, String t, String d) { log(uid, "UPDATE",  t, d); }
    public void logDelete (Long uid, String t, String d) { log(uid, "DELETE",  t, d); }
    public void logLogin  (Long uid)                     { log(uid, "LOGIN",   "employees", "User logged in"); }
    public void logLogout (Long uid)                     { log(uid, "LOGOUT",  "employees", "User logged out"); }
    public void logApprove(Long uid, String t, String d) { log(uid, "APPROVE", t, d); }
}
