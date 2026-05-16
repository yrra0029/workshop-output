package com.example.test_student_management.util;

/**
 * Simple application-scoped session holder.
 * Set the username once after a successful login; read it anywhere.
 */
public final class Session {
    private static String currentUsername = "unknown";

    private Session() {}

    public static String getCurrentUsername() {
        return currentUsername;
    }

    public static void setCurrentUsername(String username) {
        currentUsername = (username != null && !username.isBlank()) ? username : "unknown";
    }
}
