package dao;

import model.ScheduleItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDao {

    private static final String CREATE_TABLE_SQL = """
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

    public boolean assignSchedule(int teacherId, String subjectCode, String subjectTitle,
                                  String section, String day, String startTime,
                                  String endTime, String room, int units) {
        String insertSql = """
            INSERT INTO schedules (
                teacher_id, subject_code, subject_title, section, day, start_time, end_time, room, units
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(CREATE_TABLE_SQL);

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setInt(1, teacherId);
                pstmt.setString(2, subjectCode);
                pstmt.setString(3, subjectTitle);
                pstmt.setString(4, section);
                pstmt.setString(5, day);
                pstmt.setString(6, startTime);
                pstmt.setString(7, endTime);
                pstmt.setString(8, room);
                pstmt.setInt(9, units);
                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            System.out.println("-> Error assigning schedule: " + e.getMessage());
            return false;
        }
    }

    public List<ScheduleItem> getSchedulesByUserId(int userId) {
        List<ScheduleItem> list = new ArrayList<>();

        String selectSql = """
            SELECT
                schedule_id,
                subject_code,
                subject_title,
                section,
                day,
                start_time,
                end_time,
                room,
                units
            FROM schedules
            WHERE teacher_id = ?
            ORDER BY schedule_id ASC
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(CREATE_TABLE_SQL);
            seedSampleSchedulesIfEmpty(conn, userId);

            try (PreparedStatement pstmt = conn.prepareStatement(selectSql)) {
                pstmt.setInt(1, userId);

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
            }
        } catch (SQLException e) {
            System.out.println("-> Note: Unable to load schedules (" + e.getMessage() + ")");
        }

        return list;
    }

    private void seedSampleSchedulesIfEmpty(Connection conn, int userId) throws SQLException {
        String countSql = "SELECT COUNT(*) AS total FROM schedules WHERE teacher_id = ?";
        try (PreparedStatement countStmt = conn.prepareStatement(countSql)) {
            countStmt.setInt(1, userId);
            try (ResultSet rs = countStmt.executeQuery()) {
                if (rs.next() && rs.getInt("total") > 0) {
                    return;
                }
            }
        }

        String insertSql = """
            INSERT INTO schedules (
                teacher_id, subject_code, subject_title, section, day, start_time, end_time, room, units
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        Object[][] rows = {
                {userId, "PF201", "Object-Oriented Programming", "IT2G", "MW", "08:30 AM", "10:00 AM", "LAB 3A", 3},
                {userId, "CC204", "Data Structures & Algorithms", "BSIT-2C", "TTH", "10:30 AM", "12:00 PM", "LAB 2C", 3},
                {userId, "IM202", "Database Management Systems", "BSIT-2C", "MW", "01:30 PM", "03:00 PM", "CL 102", 3},
                {userId, "OS201", "Operating Systems", "IT2G", "F", "09:00 AM", "12:00 PM", "RM 401", 3}
        };

        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
            for (Object[] row : rows) {
                insertStmt.setInt(1, (Integer) row[0]);
                insertStmt.setString(2, (String) row[1]);
                insertStmt.setString(3, (String) row[2]);
                insertStmt.setString(4, (String) row[3]);
                insertStmt.setString(5, (String) row[4]);
                insertStmt.setString(6, (String) row[5]);
                insertStmt.setString(7, (String) row[6]);
                insertStmt.setString(8, (String) row[7]);
                insertStmt.setInt(9, (Integer) row[8]);
                insertStmt.addBatch();
            }
            insertStmt.executeBatch();
        }
    }
}