package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class UserDao {
    private final ActivityLogDao logDao = new ActivityLogDao();

    public boolean approveUser(int adminId, int targetUserId) {
        String sql = "UPDATE users SET status = 'ACTIVE' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, targetUserId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                // Mandatory log for Deliverable 5 & 8
                logDao.logAction(adminId, "USER_APPROVED", "Admin " + adminId + " approved account for User ID " + targetUserId);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Error approving user: " + e.getMessage());
        }
        return false;
    }

    public boolean updateUserRoleAndStatus(int adminId, int targetUserId, String newRole) {
        String sql = "UPDATE users SET role = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, newRole);
            pstmt.setInt(2, targetUserId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                // Mandatory log for Deliverable 7 & 8
                logDao.logAction(adminId, "USER_UPDATED", "Admin " + adminId + " changed role of User " + targetUserId + " to " + newRole);
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Error updating user role: " + e.getMessage());
        }
        return false;
    }
}