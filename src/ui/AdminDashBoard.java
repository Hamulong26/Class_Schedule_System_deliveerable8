package ui;

import dao.ActivityLogDao;
import dao.DatabaseConnection;
import dao.ScheduleDao;
import dao.UserDao;
import model.ActivityLog;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class AdminDashBoard {
    private static final ActivityLogDao logDao = new ActivityLogDao();
    private static final ScheduleDao scheduleDao = new ScheduleDao();
    private static final UserDao userDao = new UserDao();

    public static void showAdminMenu(Scanner scanner) {
        ensureUsersTableExists();
        ensureSchedulesTableExists();

        while (true) {
            System.out.println("\n==================================================");
            System.out.println("                 ADMIN DASHBOARD                  ");
            System.out.println("==================================================");
            System.out.println("--- User Management ---");
            System.out.println("1. View All Users");
            System.out.println("2. Add New User");
            System.out.println("3. Update User");
            System.out.println("4. Delete User");
            System.out.println("--- Schedule Management ---");
            System.out.println("5. Assign Schedule to Teacher");
            System.out.println("6. View All Schedules");
            System.out.println("7. Delete Schedule");
            System.out.println("--- System Monitoring ---");
            System.out.println("8. View All System Logs");
            System.out.println("9. Filter Logs by User ID");
            System.out.println("0. Exit / Back");
            System.out.print("Enter choice: ");

            int choice = readInt(scanner);

            switch (choice) {
                case 1:
                    viewAllUsers();
                    break;
                case 2:
                    addNewUser(scanner);
                    break;
                case 3:
                    updateUser(scanner);
                    break;
                case 4:
                    deleteUser(scanner);
                    break;
                case 5:
                    assignScheduleToTeacher(scanner);
                    break;
                case 6:
                    viewAllSchedules();
                    break;
                case 7:
                    deleteSchedule(scanner);
                    break;
                case 8:
                    displayLogs(logDao.getAllLogs(), "ALL SYSTEM LOGS");
                    break;
                case 9:
                    System.out.print("Enter User ID to filter: ");
                    int filterUserId = readInt(scanner);
                    displayLogs(logDao.getLogsByUserId(filterUserId), "SYSTEM LOGS FOR USER ID: " + filterUserId);
                    break;
                case 0:
                    System.out.println("-> Exiting Admin Dashboard...");
                    return;
                default:
                    System.out.println("-> Invalid choice. Please enter 0 to 9.");
                    break;
            }
        }
    }

    // Gipasagdan nga public static para compatible sa daang calls sa Main.java
    public static void viewAuditLogsMenu(Scanner scanner) {
        showAdminMenu(scanner);
    }

    public static void viewAllUsers() {
        ensureUsersTableExists();

        System.out.println("\n------------------------------------------------------------------------------------------");
        System.out.println("                                    REGISTERED SYSTEM USERS                               ");
        System.out.println("------------------------------------------------------------------------------------------");

        String sql = "SELECT * FROM users ORDER BY rowid ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            Set<String> cols = getColumnNames(rs);
            boolean hasRows = false;

            System.out.printf("%-8s | %-20s | %-15s | %-12s%n",
                    "USER ID", "USERNAME", "ROLE", "STATUS");
            System.out.println("------------------------------------------------------------------------------------------");

            while (rs.next()) {
                hasRows = true;
                int id = getIntCol(rs, cols, "user_id", "id");
                String username = getStringCol(rs, cols, "username", "user_name", "name");
                String role = getStringCol(rs, cols, "role", "user_role");
                String status = getStringCol(rs, cols, "status", "account_status");
                if (status.isEmpty()) status = "ACTIVE";

                System.out.printf("%-8d | %-20s | %-15s | %-12s%n",
                        id,
                        truncate(username, 20),
                        truncate(role, 15),
                        truncate(status, 12));
            }

            if (!hasRows) {
                System.out.println("No users found in the database.");
            }
            System.out.println("------------------------------------------------------------------------------------------");
        } catch (SQLException e) {
            System.out.println("-> Error loading users: " + e.getMessage());
        }
    }

    public static void addNewUser(Scanner scanner) {
        ensureUsersTableExists();

        System.out.println("\n==================================================");
        System.out.println("                   ADD NEW USER                   ");
        System.out.println("==================================================");

        System.out.print("Enter User ID (e.g., 4): ");
        int userId = readInt(scanner);

        System.out.print("Enter Username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Enter Password: ");
        String password = scanner.nextLine().trim();

        System.out.print("Enter Role (ADMIN / TEACHER / STAFF): ");
        String role = scanner.nextLine().trim().toUpperCase();
        if (role.isEmpty()) role = "TEACHER";

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "users");
            String idCol = cols.contains("user_id") ? "user_id" : (cols.contains("id") ? "id" : null);

            List<String> targetCols = new ArrayList<>();
            List<Object> params = new ArrayList<>();

            if (idCol != null) {
                targetCols.add(idCol);
                params.add(userId);
            }
            if (cols.contains("username")) {
                targetCols.add("username");
                params.add(username);
            }
            if (cols.contains("password")) {
                targetCols.add("password");
                params.add(password);
            }
            if (cols.contains("role")) {
                targetCols.add("role");
                params.add(role);
            }
            if (cols.contains("status")) {
                targetCols.add("status");
                params.add("ACTIVE");
            }

            if (targetCols.isEmpty()) {
                System.out.println("-> Unable to map columns for users table.");
                return;
            }

            StringBuilder sbCols = new StringBuilder();
            StringBuilder sbPlaceholders = new StringBuilder();
            for (int i = 0; i < targetCols.size(); i++) {
                if (i > 0) {
                    sbCols.append(", ");
                    sbPlaceholders.append(", ");
                }
                sbCols.append(targetCols.get(i));
                sbPlaceholders.append("?");
            }

            String insertSql = "INSERT INTO users (" + sbCols + ") VALUES (" + sbPlaceholders + ")";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                for (int i = 0; i < params.size(); i++) {
                    Object p = params.get(i);
                    if (p instanceof Integer) {
                        pstmt.setInt(i + 1, (Integer) p);
                    } else {
                        pstmt.setString(i + 1, String.valueOf(p));
                    }
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("-> User '" + username + "' (ID: " + userId + ", Role: " + role + ") added successfully!");
                    logActionSafe(1, "ADD_USER",
                            "Admin added user '" + username + "' (ID: " + userId + ", Role: " + role + ").");
                }
            }
        } catch (SQLException e) {
            System.out.println("-> Failed to add user: " + e.getMessage());
        }
    }

    public static void updateUser(Scanner scanner) {
        ensureUsersTableExists();

        System.out.println("\n==================================================");
        System.out.println("                    UPDATE USER                   ");
        System.out.println("==================================================");

        System.out.print("Enter User ID to update: ");
        int targetUserId = readInt(scanner);

        System.out.print("Enter New Username (leave blank to keep current): ");
        String newUsername = scanner.nextLine().trim();

        System.out.print("Enter New Role (ADMIN / TEACHER / STAFF, leave blank to keep current): ");
        String newRole = scanner.nextLine().trim().toUpperCase();

        System.out.print("Enter New Password (leave blank to keep current): ");
        String newPassword = scanner.nextLine().trim();

        System.out.print("Enter New Status (ACTIVE / INACTIVE, leave blank to keep current): ");
        String newStatus = scanner.nextLine().trim().toUpperCase();

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "users");
            String idCol = cols.contains("user_id") ? "user_id" : (cols.contains("id") ? "id" : null);

            if (idCol == null) {
                System.out.println("-> User ID column not found.");
                return;
            }

            List<String> updates = new ArrayList<>();
            List<Object> params = new ArrayList<>();

            if (!newUsername.isEmpty() && cols.contains("username")) {
                updates.add("username = ?");
                params.add(newUsername);
            }
            if (!newRole.isEmpty() && cols.contains("role")) {
                updates.add("role = ?");
                params.add(newRole);
            }
            if (!newPassword.isEmpty() && cols.contains("password")) {
                updates.add("password = ?");
                params.add(newPassword);
            }
            if (!newStatus.isEmpty() && cols.contains("status")) {
                updates.add("status = ?");
                params.add(newStatus);
            }

            if (updates.isEmpty()) {
                System.out.println("-> No changes specified. User was not updated.");
                return;
            }

            String sql = "UPDATE users SET " + String.join(", ", updates) + " WHERE " + idCol + " = ?";
            params.add(targetUserId);

            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.size(); i++) {
                    Object p = params.get(i);
                    if (p instanceof Integer) {
                        pstmt.setInt(i + 1, (Integer) p);
                    } else {
                        pstmt.setString(i + 1, String.valueOf(p));
                    }
                }
                int updated = pstmt.executeUpdate();
                if (updated > 0) {
                    System.out.println("-> User ID " + targetUserId + " updated successfully!");
                    logActionSafe(1, "UPDATE_USER",
                            "Admin updated details for User ID " + targetUserId + ".");
                } else {
                    System.out.println("-> No user found with ID " + targetUserId + ".");
                }
            }
        } catch (SQLException e) {
            System.out.println("-> Failed to update user: " + e.getMessage());
        }
    }

    public static void deleteUser(Scanner scanner) {
        ensureUsersTableExists();

        System.out.println("\n==================================================");
        System.out.println("                    DELETE USER                   ");
        System.out.println("==================================================");

        System.out.print("Enter User ID to delete: ");
        int targetUserId = readInt(scanner);

        if (targetUserId == 1) {
            System.out.println("-> Primary admin account (ID: 1) cannot be deleted.");
            return;
        }

        System.out.print("Are you sure you want to delete User ID " + targetUserId + "? (Y/N): ");
        String confirm = scanner.nextLine().trim();
        if (!"Y".equalsIgnoreCase(confirm) && !"YES".equalsIgnoreCase(confirm)) {
            System.out.println("-> User deletion cancelled.");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "users");
            String idCol = cols.contains("user_id") ? "user_id" : (cols.contains("id") ? "id" : null);

            if (idCol == null) {
                System.out.println("-> User ID column not found.");
                return;
            }

            String sql = "DELETE FROM users WHERE " + idCol + " = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, targetUserId);
                int deleted = pstmt.executeUpdate();
                if (deleted > 0) {
                    System.out.println("-> User ID " + targetUserId + " deleted successfully!");
                    logActionSafe(1, "DELETE_USER",
                            "Admin deleted User ID " + targetUserId + ".");
                } else {
                    System.out.println("-> No user found with ID " + targetUserId + ".");
                }
            }
        } catch (SQLException e) {
            System.out.println("-> Failed to delete user: " + e.getMessage());
        }
    }

    public static void assignScheduleToTeacher(Scanner scanner) {
        System.out.println("\n==================================================");
        System.out.println("             ASSIGN SCHEDULE TO TEACHER           ");
        System.out.println("==================================================");

        System.out.print("Enter Teacher User ID: ");
        int teacherId = readInt(scanner);

        System.out.print("Enter Subject Code (e.g., IT210): ");
        String subjectCode = scanner.nextLine().trim();

        System.out.print("Enter Subject Title: ");
        String subjectTitle = scanner.nextLine().trim();

        System.out.print("Enter Section (e.g., BSIT-2C): ");
        String section = scanner.nextLine().trim();

        System.out.print("Enter Day (e.g., MW, TTH, F): ");
        String day = scanner.nextLine().trim();

        System.out.print("Enter Start Time (e.g., 08:00 AM): ");
        String startTime = scanner.nextLine().trim();

        System.out.print("Enter End Time (e.g., 09:30 AM): ");
        String endTime = scanner.nextLine().trim();

        System.out.print("Enter Room (e.g., LAB 3A): ");
        String room = scanner.nextLine().trim();

        System.out.print("Enter Units (e.g., 3): ");
        int units = readInt(scanner);

        boolean saved = scheduleDao.assignSchedule(
                teacherId, subjectCode, subjectTitle, section, day, startTime, endTime, room, units
        );

        if (saved) {
            System.out.println("-> Schedule successfully assigned to Teacher ID " + teacherId + "!");
            logActionSafe(1, "ASSIGN_SCHEDULE",
                    "Assigned " + subjectCode + " (" + section + ") to Teacher ID " + teacherId + ".");
        } else {
            System.out.println("-> Failed to assign schedule.");
        }
    }

    public static void viewAllSchedules() {
        ensureSchedulesTableExists();

        System.out.println("\n----------------------------------------------------------------------------------------------------");
        System.out.println("                                        ALL CLASS SCHEDULES                                         ");
        System.out.println("----------------------------------------------------------------------------------------------------");

        String sql = "SELECT schedule_id, teacher_id, subject_code, subject_title, section, day, start_time, end_time, room, units " +
                "FROM schedules ORDER BY schedule_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            boolean hasRows = false;
            System.out.printf("%-4s | %-4s | %-8s | %-24s | %-8s | %-5s | %-15s | %-8s | %-5s%n",
                    "ID", "TCH", "CODE", "SUBJECT TITLE", "SECTION", "DAY", "TIME SLOT", "ROOM", "UNITS");
            System.out.println("----------------------------------------------------------------------------------------------------");

            while (rs.next()) {
                hasRows = true;
                String timeSlot = rs.getString("start_time") + " - " + rs.getString("end_time");
                System.out.printf("%-4d | %-4d | %-8s | %-24s | %-8s | %-5s | %-15s | %-8s | %-5d%n",
                        rs.getInt("schedule_id"),
                        rs.getInt("teacher_id"),
                        truncate(rs.getString("subject_code"), 8),
                        truncate(rs.getString("subject_title"), 24),
                        truncate(rs.getString("section"), 8),
                        truncate(rs.getString("day"), 5),
                        truncate(timeSlot, 15),
                        truncate(rs.getString("room"), 8),
                        rs.getInt("units"));
            }

            if (!hasRows) {
                System.out.println("No schedules found in the database.");
            }
            System.out.println("----------------------------------------------------------------------------------------------------");
        } catch (SQLException e) {
            System.out.println("-> Error loading schedules: " + e.getMessage());
        }
    }

    public static void deleteSchedule(Scanner scanner) {
        ensureSchedulesTableExists();

        System.out.println("\n==================================================");
        System.out.println("                  DELETE SCHEDULE                 ");
        System.out.println("==================================================");

        System.out.print("Enter Schedule ID to delete: ");
        int scheduleId = readInt(scanner);

        String sql = "DELETE FROM schedules WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, scheduleId);
            int deleted = pstmt.executeUpdate();
            if (deleted > 0) {
                System.out.println("-> Schedule ID " + scheduleId + " deleted successfully!");
                logActionSafe(1, "DELETE_SCHEDULE",
                        "Admin deleted Schedule ID " + scheduleId + ".");
            } else {
                System.out.println("-> No schedule found with ID " + scheduleId + ".");
            }
        } catch (SQLException e) {
            System.out.println("-> Failed to delete schedule: " + e.getMessage());
        }
    }

    private static void displayLogs(List<ActivityLog> logs, String title) {
        System.out.println("\n------------------------------------------------------------------------------------------");
        System.out.println("                              " + title + "                              ");
        System.out.println("------------------------------------------------------------------------------------------");

        if (logs == null || logs.isEmpty()) {
            System.out.println("No activity logs found.");
            return;
        }

        System.out.printf("%-6s | %-7s | %-15s | %-34s | %-19s%n",
                "LOG ID", "USER ID", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP");
        System.out.println("------------------------------------------------------------------------------------------");

        for (ActivityLog log : logs) {
            int logId = resolveIntField(log, "getLogId", "getId");
            int userId = resolveIntField(log, "getUserId");
            String actionType = resolveStringField(log, "getActionType", "getAction");
            String description = resolveStringField(log, "getDescription", "getDetails");
            String timestamp = resolveStringField(log, "getTimestamp", "getCreatedAt");

            System.out.printf("%-6d | %-7d | %-15s | %-34s | %-19s%n",
                    logId,
                    userId,
                    truncate(actionType, 15),
                    truncate(description, 34),
                    truncate(timestamp, 19));
        }
        System.out.println("------------------------------------------------------------------------------------------");
    }

    private static void ensureUsersTableExists() {
        String sql = """
            CREATE TABLE IF NOT EXISTS users (
                user_id INTEGER PRIMARY KEY,
                username TEXT NOT NULL UNIQUE,
                password TEXT NOT NULL DEFAULT '1234',
                role TEXT NOT NULL DEFAULT 'TEACHER',
                status TEXT NOT NULL DEFAULT 'ACTIVE'
            )
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException ignored) {
        }
    }

    private static void ensureSchedulesTableExists() {
        String sql = """
            CREATE TABLE IF NOT EXISTS schedules (
                schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,
                teacher_id INTEGER NOT NULL,
                subject_code TEXT NOT NULL,
                subject_title TEXT NOT NULL,
                section TEXT NOT NULL,
                day TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                room TEXT NOT NULL,
                units INTEGER NOT NULL DEFAULT 3
            )
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException ignored) {
        }
    }

    private static Set<String> getTableColumns(Connection conn, String tableName) throws SQLException {
        Set<String> columns = new HashSet<>();
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(null, null, tableName, null)) {
            while (rs.next()) {
                columns.add(rs.getString("COLUMN_NAME").toLowerCase());
            }
        }
        return columns;
    }

    private static Set<String> getColumnNames(ResultSet rs) throws SQLException {
        Set<String> names = new HashSet<>();
        int count = rs.getMetaData().getColumnCount();
        for (int i = 1; i <= count; i++) {
            names.add(rs.getMetaData().getColumnName(i).toLowerCase());
        }
        return names;
    }

    private static int getIntCol(ResultSet rs, Set<String> cols, String... candidates) {
        for (String col : candidates) {
            if (cols.contains(col.toLowerCase())) {
                try {
                    return rs.getInt(col);
                } catch (SQLException ignored) {
                }
            }
        }
        return 0;
    }

    private static String getStringCol(ResultSet rs, Set<String> cols, String... candidates) {
        for (String col : candidates) {
            if (cols.contains(col.toLowerCase())) {
                try {
                    String val = rs.getString(col);
                    return val != null ? val : "";
                } catch (SQLException ignored) {
                }
            }
        }
        return "";
    }

    private static int resolveIntField(Object obj, String... methodNames) {
        if (obj == null) return 0;
        for (String name : methodNames) {
            try {
                Object val = obj.getClass().getMethod(name).invoke(obj);
                if (val instanceof Number) return ((Number) val).intValue();
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private static String resolveStringField(Object obj, String... methodNames) {
        if (obj == null) return "";
        for (String name : methodNames) {
            try {
                Object val = obj.getClass().getMethod(name).invoke(obj);
                if (val != null) return val.toString();
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) return "";
        if (text.length() <= maxLen) return text;
        if (maxLen <= 3) return text.substring(0, maxLen);
        return text.substring(0, maxLen - 3) + "...";
    }

    private static int readInt(Scanner scanner) {
        while (!scanner.hasNextInt()) {
            System.out.print("-> Please enter a valid number: ");
            scanner.next();
        }
        int val = scanner.nextInt();
        scanner.nextLine();
        return val;
    }

    private static void logActionSafe(int userId, String action, String description) {
        try {
            logDao.logAction(userId, action, description);
        } catch (Exception ignored) {
        }
    }
}