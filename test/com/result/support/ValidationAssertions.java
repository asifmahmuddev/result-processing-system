package com.result.support;

import com.result.exception.ValidationException;
import org.junit.function.ThrowingRunnable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public final class ValidationAssertions {

    private ValidationAssertions() {}

    public static void assertRejected(String expectedMessage, ThrowingRunnable work) {
        assertEquals(expectedMessage, assertThrows(ValidationException.class, work).getMessage());
    }
}
