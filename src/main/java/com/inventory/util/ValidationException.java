package com.inventory.util;

/**
 * Exception thrown when user input or business rules fail validation.
 */
public class ValidationException extends AppException {
    public ValidationException(String message) {
        super(message);
    }
}
