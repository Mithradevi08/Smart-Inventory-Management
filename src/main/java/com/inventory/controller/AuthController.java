package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.service.AuthService;
import com.inventory.util.SessionManager;

/**
 * Controller coordinating login, user registration, and session logout actions.
 */
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public User login(String username, String password) {
        return authService.login(username, password);
    }

    public User register(String username, String fullName, String email,
                         String password, String confirmPassword, User.Role role) {
        return authService.register(username, fullName, email, password, confirmPassword, role);
    }

    public void logout() {
        authService.logout();
    }

    public User getCurrentUser() {
        return SessionManager.getCurrentUser();
    }
}
