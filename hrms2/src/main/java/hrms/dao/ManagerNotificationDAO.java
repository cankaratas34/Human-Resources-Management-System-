package hrms.dao;

import hrms.db.DbInit;
import hrms.domain.Employee;
import hrms.domain.LeaveRequest;
import hrms.domain.ManagerNotification;
import hrms.singleton.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ManagerNotificationDAO {

    private final AppLogger logger = AppLogger.getInstance();
    private final EmployeeDAO empDAO = new EmployeeDAO();
    private final LeaveRequestDAO leaveDAO = new LeaveRequestDAO();

    // Bildirim olustur
    public void createNotification(ManagerNotification notification) throws SQLException {
        String sql = "INSERT INTO manager_notifications "
                   + "(manager_id, leave_request_id, notification_type, is_read) "
                   + "VALUES (?,?,?,?)";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setLong(1, notification.getManager().getId());
        ps.setLong(2, notification.getLeaveRequest().getId());
        ps.setString(3, notification.getNotificationType());
        ps.setBoolean(4, notification.isRead());
        ps.executeUpdate();
        ResultSet rs = ps.getGeneratedKeys();
        if (rs.next()) notification.setId(rs.getLong(1));
        rs.close(); ps.close();
    }

    // Belirli bir yonetici icin okunmamis bildirimleri getir
    public List<ManagerNotification> getUnreadByManager(Long managerId) throws SQLException {
        String sql = "SELECT * FROM manager_notifications "
                   + "WHERE manager_id = ? AND is_read = 0 "
                   + "ORDER BY created_at DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, managerId);
        ResultSet rs = ps.executeQuery();
        List<ManagerNotification> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    // Belirli bir yonetici icin tum bildirimleri getir
    public List<ManagerNotification> getAllByManager(Long managerId) throws SQLException {
        String sql = "SELECT * FROM manager_notifications "
                   + "WHERE manager_id = ? "
                   + "ORDER BY created_at DESC";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, managerId);
        ResultSet rs = ps.executeQuery();
        List<ManagerNotification> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        rs.close(); ps.close();
        return list;
    }

    // Belirli bir yonetici icin okunmamis bildirim sayisini getir
    public int getUnreadCount(Long managerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM manager_notifications "
                   + "WHERE manager_id = ? AND is_read = 0";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, managerId);
        ResultSet rs = ps.executeQuery();
        int count = rs.next() ? rs.getInt(1) : 0;
        rs.close(); ps.close();
        return count;
    }

    // Bildirimi okundu olarak isaretle
    public void markAsRead(Long notificationId) throws SQLException {
        String sql = "UPDATE manager_notifications SET is_read = 1 WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, notificationId);
        ps.executeUpdate();
        ps.close();
    }

    // Yoneticiye ait tum bildirimleri okundu olarak isaretle
    public void markAllAsRead(Long managerId) throws SQLException {
        String sql = "UPDATE manager_notifications SET is_read = 1 WHERE manager_id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, managerId);
        ps.executeUpdate();
        ps.close();
    }

    // ID ile bildirimi getir
    public ManagerNotification findById(Long id) throws SQLException {
        String sql = "SELECT * FROM manager_notifications WHERE id = ?";
        Connection conn = DbInit.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setLong(1, id);
        ResultSet rs = ps.executeQuery();
        ManagerNotification notification = rs.next() ? mapRow(rs) : null;
        rs.close(); ps.close();
        return notification;
    }

    private ManagerNotification mapRow(ResultSet rs) throws SQLException {
        ManagerNotification notif = new ManagerNotification();
        notif.setId(rs.getLong("id"));
        notif.setManager(empDAO.findById(rs.getLong("manager_id")));
        notif.setLeaveRequest(leaveDAO.findById(rs.getLong("leave_request_id")));
        notif.setNotificationType(rs.getString("notification_type"));
        notif.setRead(rs.getBoolean("is_read"));
        notif.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return notif;
    }
}

