package ru.up.pustobaev.service;

public class SessionManager {
    private static String currentUserEmail;
    private static String currentUserFio;
    private static int currentUserId;
    private static String currentUserRole;

    public static void setCurrentUser(String email, String fio, int userId, String role) {
        currentUserEmail = email;
        currentUserFio = fio;
        currentUserId = userId;
        currentUserRole = role;
    }

    public static String getCurrentUserEmail() { return currentUserEmail; }
    public static String getCurrentUserFio() { return currentUserFio; }
    public static int getCurrentUserId() { return currentUserId; }
    public static String getCurrentUserRole() { return currentUserRole; }
    public static boolean isAdmin() { return "Admin".equals(currentUserRole); }
    public static boolean isLoggedIn() { return currentUserEmail != null; }

    public static void logout() {
        currentUserEmail = null;
        currentUserFio = null;
        currentUserId = 0;
        currentUserRole = null;
    }
}