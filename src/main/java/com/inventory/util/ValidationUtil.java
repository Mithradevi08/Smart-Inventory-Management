package com.inventory.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Centralized input validation utilities for forms and services.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+]?[0-9\\s()-]{7,20}$");
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[A-Za-z0-9_.-]{3,50}$");
    private static final Pattern SKU_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{2,60}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateUsername(String username) {
        String clean = requireNonBlank(username, "Username");
        if (!USERNAME_PATTERN.matcher(clean).matches()) {
            throw new ValidationException(
                    "Username must be 3-50 characters using letters, numbers, '.', '_' or '-'.");
        }
        return clean;
    }

    public static String validatePasswordStrength(String password) {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
        return password;
    }

    public static String validateEmail(String email) {
        String clean = requireNonBlank(email, "Email");
        if (!EMAIL_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return clean;
    }

    public static String validatePhone(String phone) {
        String clean = requireNonBlank(phone, "Phone number");
        if (!PHONE_PATTERN.matcher(clean).matches()) {
            throw new ValidationException("Please enter a valid phone number (7-20 digits).");
        }
        return clean;
    }

    public static String validateSku(String sku) {
        String clean = requireNonBlank(sku, "SKU").toUpperCase();
        if (!SKU_PATTERN.matcher(clean).matches()) {
            throw new ValidationException(
                    "SKU must be 2-60 characters using letters, numbers, '-' or '_'.");
        }
        return clean;
    }

    public static BigDecimal parseNonNegativeDecimal(String text, String fieldName) {
        String clean = requireNonBlank(text, fieldName);
        try {
            BigDecimal value = new BigDecimal(clean);
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException(fieldName + " cannot be negative.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid decimal number.");
        }
    }

    public static BigDecimal requireNonNegativeDecimal(BigDecimal value, String fieldName) {
        if (value == null) {
            throw new ValidationException(fieldName + " is required.");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
        return value;
    }

    public static int parseNonNegativeInt(String text, String fieldName) {
        String clean = requireNonBlank(text, fieldName);
        try {
            int value = Integer.parseInt(clean);
            if (value < 0) {
                throw new ValidationException(fieldName + " cannot be negative.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a whole number.");
        }
    }

    public static int parsePositiveInt(String text, String fieldName) {
        int value = parseNonNegativeInt(text, fieldName);
        if (value <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return value;
    }
}
