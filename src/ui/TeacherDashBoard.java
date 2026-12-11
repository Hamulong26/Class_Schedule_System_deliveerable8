package ui;

import dao.ActivityLogDao;
import dao.ScheduleDao;
import model.ScheduleItem;
import model.User;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Scanner;

public class TeacherDashBoard {
    private static final ScheduleDao scheduleDao = new ScheduleDao();
    private static final ActivityLogDao logDao = new ActivityLogDao();

    public static void showMenu(Scanner scanner, User currentUser) {
        int userId = resolveUserId(currentUser);
        String username = resolveUsername(currentUser);

        while (true) {
            System.out.println("\n==================================================");
            System.out.println("                TEACHER DASHBOARD                 ");
            System.out.println("==================================================");
            System.out.println("Logged in as: " + username + " (ID: " + userId + ")");
            System.out.println("1. View Teaching Schedule");
            System.out.println("2. Logout");
            System.out.print("Enter choice: ");

            int choice = readIntInput(scanner);

            switch (choice) {
                case 1:
                    viewTeachingSchedule(userId, username);
                    break;
                case 2:
                    logActionSafe(userId, "USER_LOGOUT",
                            "User " + username + " (ID: " + userId + ") logged out.");
                    System.out.println("-> Logging out of Teacher Dashboard...");
                    return;
                default:
                    System.out.println("-> Invalid choice. Please enter 1 or 2.");
                    break;
            }
        }
    }

    private static void viewTeachingSchedule(int userId, String username) {
        List<ScheduleItem> schedules = scheduleDao.getSchedulesByUserId(userId);

        System.out.println("\n------------------------------------------------------------------------------------------");
        System.out.println("                     ASSIGNED TEACHING SCHEDULE (USER ID: " + userId + ")                     ");
        System.out.println("------------------------------------------------------------------------------------------");

        if (schedules.isEmpty()) {
            System.out.println("No assigned teaching schedules found for this account.");
            logActionSafe(userId, "VIEW_SCHEDULE",
                    "Teacher " + username + " viewed schedule (0 records found).");
            return;
        }

        System.out.printf("%-10s | %-28s | %-10s | %-10s | %-17s | %-10s%n",
                "CODE", "SUBJECT TITLE", "SECTION", "DAY", "TIME SLOT", "ROOM");
        System.out.println("------------------------------------------------------------------------------------------");

        int totalUnits = 0;
        for (ScheduleItem item : schedules) {
            String timeSlot = formatTimeSlot(item.getStartTime(), item.getEndTime());
            System.out.printf("%-10s | %-28s | %-10s | %-10s | %-17s | %-10s%n",
                    truncate(item.getSubjectCode(), 10),
                    truncate(item.getSubjectTitle(), 28),
                    truncate(item.getSection(), 10),
                    truncate(item.getDay(), 10),
                    truncate(timeSlot, 17),
                    truncate(item.getRoom(), 10));
            totalUnits += item.getUnits();
        }

        System.out.println("------------------------------------------------------------------------------------------");
        System.out.println("Total assigned schedules: " + schedules.size() +
                (totalUnits > 0 ? " | Total units: " + totalUnits : ""));

        logActionSafe(userId, "VIEW_SCHEDULE",
                "Teacher " + username + " viewed " + schedules.size() + " assigned schedule(s).");
    }

    private static int resolveUserId(User user) {
        if (user == null) return 3;
        for (String methodName : new String[]{"getUserId", "getId"}) {
            try {
                Method m = user.getClass().getMethod(methodName);
                Object val = m.invoke(user);
                if (val instanceof Number) return ((Number) val).intValue();
            } catch (Exception ignored) {
            }
        }
        return 3;
    }

    private static String resolveUsername(User user) {
        if (user == null) return "teacher";
        try {
            Method m = user.getClass().getMethod("getUsername");
            Object val = m.invoke(user);
            if (val != null) return val.toString();
        } catch (Exception ignored) {
        }
        return "teacher";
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

    private static int readIntInput(Scanner scanner) {
        while (!scanner.hasNextInt()) {
            System.out.print("-> Please enter a valid number: ");
            scanner.next();
        }
        int value = scanner.nextInt();
        scanner.nextLine();
        return value;
    }

    private static void logActionSafe(int userId, String action, String description) {
        try {
            logDao.logAction(userId, action, description);
        } catch (Exception ignored) {
        }
    }
}