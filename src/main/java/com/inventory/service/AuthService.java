package com.inventory.service;

import com.inventory.dao.UserDao;
import com.inventory.model.User;
import com.inventory.util.PasswordUtil;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;
import com.inventory.util.ValidationUtil;

/**
 * Handles authentication, user registration, password hashing, and session lifecycle.
 */
public class AuthService {

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User login(String username, String password) {
        String cleanUser = ValidationUtil.requireNonBlank(username, "Username");
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }

        User user = userDao.findByUsername(cleanUser)
                .orElseThrow(() -> new ValidationException("Invalid username or password."));

        if (!user.isActive()) {
            throw new ValidationException("This account is disabled. Contact an administrator.");
        }

        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new ValidationException("Invalid username or password.");
        }

        SessionManager.login(user);
        return user;
    }

    public User register(String username, String fullName, String email,
                         String password, String confirmPassword, User.Role role) {
        String cleanUsername = ValidationUtil.validateUsername(username);
        String cleanFullName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String cleanEmail = ValidationUtil.validateEmail(email);
        ValidationUtil.validatePasswordStrength(password);

        if (!password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }

        if (userDao.findByUsername(cleanUsername).isPresent()) {
            throw new ValidationException("Username '" + cleanUsername + "' is already taken.");
        }
        if (userDao.findByEmail(cleanEmail).isPresent()) {
            throw new ValidationException("Email '" + cleanEmail + "' is already registered.");
        }

        User.Role assignedRole = role != null ? role : User.Role.STAFF;
        String hash = PasswordUtil.hashPassword(password);
        User user = new User(cleanUsername, cleanFullName, cleanEmail, hash, assignedRole);
        user.setActive(true);
        return userDao.create(user);
    }

    public void logout() {
        SessionManager.logout();
    }
}
