package ui;

import dao.DatabaseInitializer;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        DatabaseInitializer.initialize();

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Class Schedule Management System ===");
        System.out.println("\n--- System Authentication ---");

        Authentication.login(scanner);

        String role = Authentication.getLastRole();
        int userId = Authentication.getLastUserId();
        String username = Authentication.getLastUsername();

        if ("ADMIN".equalsIgnoreCase(role)) {
            AdminDashBoard.showAdminMenu(scanner);
        } else if ("TEACHER".equalsIgnoreCase(role)) {
            TeacherDashBoard.showMenu(scanner, null);
        } else {
            StudentDashBoard.showMenu(scanner, userId, username);
        }

        scanner.close();
    }
}