package dao;

import java.sql.Connection;
import java.sql.Statement;

public class DatabaseInitializer {
    public static void initialize() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // 1. Siguroha nga naay users table
            String createUsersTable = "CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT NOT NULL UNIQUE, " +
                    "role TEXT NOT NULL DEFAULT 'STUDENT', " +
                    "status TEXT NOT NULL DEFAULT 'ACTIVE')";
            stmt.execute(createUsersTable);

            // 2. Siguroha nga naay activity_logs table (Foreign Key constraint sa users)
            String createLogsTable = "CREATE TABLE IF NOT EXISTS activity_logs (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "user_id INTEGER, " +
                    "action_type TEXT NOT NULL, " +
                    "description TEXT NOT NULL, " +
                    "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)";
            stmt.execute(createLogsTable);

            // 3. I-insert ang default users nga 'ACTIVE' ang status
            stmt.execute("INSERT OR IGNORE INTO users (id, username, role, status) VALUES (1, 'admin', 'ADMIN', 'ACTIVE');");
            stmt.execute("INSERT OR IGNORE INTO users (id, username, role, status) VALUES (2, 'student', 'STUDENT', 'ACTIVE');");
            stmt.execute("INSERT OR IGNORE INTO users (id, username, role, status) VALUES (3, 'teacher', 'TEACHER', 'ACTIVE');");

            // 4. Siguroha nga 'ACTIVE' ang status sa existing default accounts
            stmt.execute("UPDATE users SET status = 'ACTIVE' WHERE id IN (1, 2, 3) AND UPPER(status) = 'APPROVED';");

            System.out.println("-> Database tables initialized successfully.");

        } catch (Exception e) {
            System.out.println("Error initializing database: " + e.getMessage());
        }
    }
}