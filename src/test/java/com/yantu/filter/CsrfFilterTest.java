package com.yantu.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CsrfFilterTest {

    @Test
    void detectsStateChangingMethods() {
        assertFalse(CsrfFilter.isStateChangingMethod("GET"));
        assertFalse(CsrfFilter.isStateChangingMethod("HEAD"));
        assertTrue(CsrfFilter.isStateChangingMethod("POST"));
        assertTrue(CsrfFilter.isStateChangingMethod("PUT"));
        assertTrue(CsrfFilter.isStateChangingMethod("PATCH"));
        assertTrue(CsrfFilter.isStateChangingMethod("DELETE"));
    }

    @Test
    void acceptsMatchingFormOrHeaderToken() {
        assertTrue(CsrfFilter.isTokenValid("abc", "abc", null));
        assertTrue(CsrfFilter.isTokenValid("abc", null, "abc"));
    }

    @Test
    void rejectsMissingOrMismatchedToken() {
        assertFalse(CsrfFilter.isTokenValid("abc", null, null));
        assertFalse(CsrfFilter.isTokenValid("abc", "wrong", null));
        assertFalse(CsrfFilter.isTokenValid(null, "abc", null));
    }
}
