package com.inventory;

import com.inventory.util.PasswordUtil;
import com.inventory.util.ValidationException;
import com.inventory.util.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ValidationAndSecurityTest {

    @Test
    void passwordHashingUsesUniqueSaltsAndVerifiesCorrectly() {
        String hash1 = PasswordUtil.hashPassword("Secret@123");
        String hash2 = PasswordUtil.hashPassword("Secret@123");

        assertNotEquals(hash1, hash2);
        assertTrue(PasswordUtil.verifyPassword("Secret@123", hash1));
        assertTrue(PasswordUtil.verifyPassword("Secret@123", hash2));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash1));
    }

    @Test
    void rejectsInvalidInputsCleanly() {
        assertThrows(ValidationException.class, () -> ValidationUtil.requireNonBlank("   ", "Name"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validateEmail("bad-email"));
        assertThrows(ValidationException.class, () -> ValidationUtil.validatePhone("123"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parseNonNegativeDecimal("-10.50", "Price"));
        assertThrows(ValidationException.class, () -> ValidationUtil.parsePositiveInt("0", "Quantity"));
        assertEquals(new BigDecimal("19.99"), ValidationUtil.parseNonNegativeDecimal("19.99", "Price"));
        assertEquals("SKU-001", ValidationUtil.validateSku("sku-001"));
    }
}
