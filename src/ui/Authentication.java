package ui;

import dao.ActivityLogDao;
import dao.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

public class Authentication {
    private static final ActivityLogDao logDao = new ActivityLogDao();
    private static int lastUserId = 0;
    private static String lastUsername = "";
    private static String lastRole = "";

    private record AuthenticatedUser(int userId, String username, String role) {
    }

    public static void login(Scanner scanner) {
        ensureUsersTableExists();
        seedDefaultUsersIfEmpty();

        while (true) {
            System.out.println("\n--- System Authentication ---");
            System.out.print("Enter User ID: ");
            int userId = readPositiveInt(scanner);

            System.out.print("Enter Username: ");
            String username = scanner.nextLine().trim();

            if (!isValidUsernameFormat(username)) {
                System.out.println("-> Invalid username! Username must contain letters and cannot be blank or numbers only.");
                continue;
            }

            AuthenticatedUser authUser = authenticateUser(userId, username);
            if (authUser == null) {
                System.out.println("-> Invalid User ID or Username (or account is not ACTIVE)! Please try again.");
                continue;
            }

            lastUserId = authUser.userId();
            lastUsername = authUser.username();
            lastRole = authUser.role();

            try {
                logDao.logAction(
                        authUser.userId(),
                        "USER_LOGIN",
                        "User " + authUser.username() + " (ID: " + authUser.userId() + ", Role: " + authUser.role() + ") logged in."
                );
            } catch (Exception ignored) {
            }

            System.out.println("Login successful! (Role: " + authUser.role() + ")");
            return;
        }
    }

    private static boolean isValidUsernameFormat(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        if (username.matches("\\d+")) {
            return false;
        }
        return username.matches(".*[a-zA-Z].*");
    }

    private static AuthenticatedUser authenticateUser(int userId, String username) {
        String idCol = getUserIdColumnName();
        String sql = "SELECT " + idCol + " AS uid, username, role " +
                "FROM users " +
                "WHERE " + idCol + " = ? " +
                "AND LOWER(TRIM(username)) = LOWER(TRIM(?)) " +
                "AND UPPER(COALESCE(status, 'ACTIVE')) = 'ACTIVE' " +
                "LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, username);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int dbId = rs.getInt("uid");
                    String dbUsername = rs.getString("username").trim();
                    String dbRole = rs.getString("role");
                    String normalizedRole = (dbRole == null || dbRole.isBlank())
                            ? "STUDENT"
                            : dbRole.trim().toUpperCase();
                    return new AuthenticatedUser(dbId, dbUsername, normalizedRole);
                }
            }
        } catch (SQLException e) {
            System.out.println("-> Authentication error: " + e.getMessage());
        }

        return null;
    }

    private static String getUserIdColumnName() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(users)")) {
            while (rs.next()) {
                String col = rs.getString("name");
                if ("user_id".equalsIgnoreCase(col)) {
                    return "user_id";
                }
                if ("id".equalsIgnoreCase(col)) {
                    return "id";
                }
            }
        } catch (SQLException ignored) {
        }
        return "id";
    }

    private static void seedDefaultUsersIfEmpty() {
        String idCol = getUserIdColumnName();
        String countSql = "SELECT COUNT(*) AS cnt FROM users";
        String insertSql = "INSERT OR IGNORE INTO users (" + idCol + ", username, role, status) " +
                "VALUES (?, ?, ?, 'ACTIVE')";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {

            if (rs.next() && rs.getInt("cnt") == 0) {
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    addSeedUser(pstmt, 1, "admin", "ADMIN");
                    addSeedUser(pstmt, 2, "student", "STUDENT");
                    addSeedUser(pstmt, 3, "teacher", "TEACHER");
                }
            }
        } catch (SQLException ignored) {
        }
    }

    private static void addSeedUser(PreparedStatement pstmt, int id, String username, String role)
            throws SQLException {
        pstmt.setInt(1, id);
        pstmt.setString(2, username);
        pstmt.setString(3, role);
        pstmt.executeUpdate();
    }

    private static void ensureUsersTableExists() {
        String sql = """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                role TEXT NOT NULL DEFAULT 'STUDENT',
                status TEXT NOT NULL DEFAULT 'ACTIVE'
            )
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException ignored) {
        }
    }

    private static int readPositiveInt(Scanner scanner) {
        while (true) {
            String input = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(input);
                if (val > 0) {
                    return val;
                }
                System.out.print("-> User ID must be greater than 0. Enter User ID: ");
            } catch (NumberFormatException e) {
                System.out.print("-> Please enter a valid numeric User ID: ");
            }
        }
    }

    public static int getLastUserId() {
        return lastUserId;
    }

    public static String getLastUsername() {
        return lastUsername;
    }

    public static String getLastRole() {
        return lastRole;
    }
}