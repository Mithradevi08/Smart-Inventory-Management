package com.inventory.util;

import com.inventory.model.User;

/**
 * Tracks the currently authenticated user session and enforces authorization.
 */
public final class SessionManager {

    private static User currentUser;

    private SessionManager() {
    }

    public static synchronized void login(User user) {
        currentUser = user;
    }

    public static synchronized void logout() {
        currentUser = null;
    }

    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    public static synchronized boolean isLoggedIn() {
        return currentUser != null;
    }

    public static synchronized boolean isAdmin() {
        return currentUser != null && currentUser.getRole() == User.Role.ADMIN;
    }

    public static synchronized User requireAuthenticated() {
        if (currentUser == null) {
            throw new ValidationException("Authentication required. Please log in.");
        }
        return currentUser;
    }
}
