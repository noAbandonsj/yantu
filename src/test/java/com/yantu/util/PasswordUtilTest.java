package com.yantu.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void hashesAndVerifiesPasswordWithCost12() {
        String rawPassword = "abc12345";

        String hash = PasswordUtil.hash(rawPassword);

        assertNotEquals(rawPassword, hash);
        assertTrue(hash.startsWith("$2a$12$"));
        assertTrue(PasswordUtil.verify(rawPassword, hash));
        assertFalse(PasswordUtil.verify("wrong12345", hash));
    }
}
