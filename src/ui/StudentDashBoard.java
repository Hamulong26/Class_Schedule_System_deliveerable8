package ui;

import dao.ActivityLogDao;
import dao.DatabaseConnection;
import model.ScheduleItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class StudentDashBoard {
    private static final ActivityLogDao logDao = new ActivityLogDao();

    public static void showMenu(Scanner scanner, int userId, String username) {
        String displayUser = (username == null || username.isEmpty()) ? "student" : username;

        while (true) {
            System.out.println("\n==================================================");
            System.out.println("                 STUDENT DASHBOARD                ");
            System.out.println("==================================================");
            System.out.println("Logged in as: " + displayUser + " (ID: " + userId + " | Role: STUDENT)");
            System.out.println("1. View Class Schedule");
            System.out.println("2. Search Schedule by Section or Day");
            System.out.println("3. View Enrolled Subjects Summary & Units");
            System.out.println("4. Logout");
            System.out.print("Enter choice: ");

            int choice = readInt(scanner);

            switch (choice) {
                case 1:
                    List<ScheduleItem> all = loadAllSchedules();
                    displayScheduleTable(all, "CLASS SCHEDULE (ALL AVAILABLE CLASSES)");
                    logActionSafe(userId, "VIEW_STUDENT_SCHEDULE",
                            "Student " + displayUser + " viewed class schedule.");
                    break;
                case 2:
                    System.out.print("Enter Section (e.g., BSIT-2C, IT2G) or Day (e.g., MW, TTH) [or blank for all]: ");
                    String filter = scanner.nextLine().trim();
                    List<ScheduleItem> filtered = filterSchedules(filter);
                    displayScheduleTable(filtered, "FILTERED SCHEDULE (" + (filter.isEmpty() ? "ALL" : filter.toUpperCase()) + ")");
                    break;
                case 3:
                    viewSummary(loadAllSchedules(), displayUser);
                    break;
                case 4:
                    logActionSafe(userId, "USER_LOGOUT",
                            "Student " + displayUser + " (ID: " + userId + ") logged out.");
                    System.out.println("-> Logging out of Student Dashboard...");
                    return;
                default:
                    System.out.println("-> Invalid choice. Please enter 1 to 4.");
                    break;
            }
        }
    }

    private static List<ScheduleItem> loadAllSchedules() {
        List<ScheduleItem> list = new ArrayList<>();
        ensureSchedulesTableExists();

        String sql = """
            SELECT schedule_id, subject_code, subject_title, section, day, start_time, end_time, room, units
            FROM schedules
            ORDER BY schedule_id ASC
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(new ScheduleItem(
                        rs.getInt("schedule_id"),
                        rs.getString("subject_code"),
                        rs.getString("subject_title"),
                        rs.getString("section"),
                        rs.getString("room"),
                        rs.getString("day"),
                        rs.getString("start_time"),
                        rs.getString("end_time"),
                        rs.getInt("units")
                ));
            }
        } catch (SQLException e) {
            System.out.println("-> Note: Unable to load student schedules (" + e.getMessage() + ")");
        }

        return list;
    }

    private static List<ScheduleItem> filterSchedules(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return loadAllSchedules();
        }
        String kw = "%" + keyword.trim().toLowerCase() + "%";
        List<ScheduleItem> list = new ArrayList<>();
        ensureSchedulesTableExists();

        String sql = """
            SELECT schedule_id, subject_code, subject_title, section, day, start_time, end_time, room, units
            FROM schedules
            WHERE LOWER(section) LIKE ? OR LOWER(day) LIKE ? OR LOWER(subject_code) LIKE ?
            ORDER BY schedule_id ASC
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, kw);
            pstmt.setString(2, kw);
            pstmt.setString(3, kw);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new ScheduleItem(
                            rs.getInt("schedule_id"),
                            rs.getString("subject_code"),
                            rs.getString("subject_title"),
                            rs.getString("section"),
                            rs.getString("room"),
                            rs.getString("day"),
                            rs.getString("start_time"),
                            rs.getString("end_time"),
                            rs.getInt("units")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("-> Note: Unable to filter schedules (" + e.getMessage() + ")");
        }

        return list;
    }

    private static void displayScheduleTable(List<ScheduleItem> schedules, String title) {
        System.out.println("\n------------------------------------------------------------------------------------------");
        System.out.println("                              " + title + "                              ");
        System.out.println("------------------------------------------------------------------------------------------");

        if (schedules == null || schedules.isEmpty()) {
            System.out.println("No class schedules found.");
            return;
        }

        System.out.printf("%-10s | %-28s | %-10s | %-8s | %-17s | %-10s%n",
                "CODE", "SUBJECT TITLE", "SECTION", "DAY", "TIME SLOT", "ROOM");
        System.out.println("------------------------------------------------------------------------------------------");

        int totalUnits = 0;
        for (ScheduleItem item : schedules) {
            String timeSlot = formatTimeSlot(item.getStartTime(), item.getEndTime());
            System.out.printf("%-10s | %-28s | %-10s | %-8s | %-17s | %-10s%n",
                    truncate(item.getSubjectCode(), 10),
                    truncate(item.getSubjectTitle(), 28),
                    truncate(item.getSection(), 10),
                    truncate(item.getDay(), 8),
                    truncate(timeSlot, 17),
                    truncate(item.getRoom(), 10));
            totalUnits += item.getUnits();
        }

        System.out.println("------------------------------------------------------------------------------------------");
        System.out.println("Total subjects listed: " + schedules.size() + " | Total units: " + totalUnits);
    }

    private static void viewSummary(List<ScheduleItem> schedules, String username) {
        int totalUnits = 0;
        for (ScheduleItem item : schedules) {
            totalUnits += item.getUnits();
        }
        System.out.println("\n--------------------------------------------------");
        System.out.println("STUDENT SCHEDULE SUMMARY (" + username + ")");
        System.out.println("--------------------------------------------------");
        System.out.println("Total Subjects Available : " + schedules.size());
        System.out.println("Total Units              : " + totalUnits);
        System.out.println("--------------------------------------------------");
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

    private static String formatTimeSlot(String start, String end) {
        String s = (start == null) ? "" : start.trim();
        String e = (end == null) ? "" : end.trim();
        if (s.isEmpty() && e.isEmpty()) return "TBA";
        if (e.isEmpty()) return s;
        if (s.isEmpty()) return e;
        return s + " - " + e;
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