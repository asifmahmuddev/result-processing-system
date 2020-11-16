package com.result.security;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class HashedSecretTest {

    @Test
    public void matchesOnlyTheOriginalSecret() {
        HashedSecret hashedSecret = HashedSecret.of("secret123".toCharArray());

        assertTrue(hashedSecret.matches("secret123".toCharArray()));
        assertFalse(hashedSecret.matches("secret124".toCharArray()));
        assertFalse(hashedSecret.matches("".toCharArray()));
    }

    @Test
    public void sameSecretIsHashedWithDifferentSalts() {
        HashedSecret first = HashedSecret.of("secret123".toCharArray());
        HashedSecret second = HashedSecret.of("secret123".toCharArray());

        assertNotEquals(first.getEncodedSalt(), second.getEncodedSalt());
        assertNotEquals(first.getEncodedHash(), second.getEncodedHash());
    }

    @Test
    public void storedSaltAndHashStillVerifyTheSecret() {
        HashedSecret original = HashedSecret.of("secret123".toCharArray());
        HashedSecret restored = HashedSecret.fromEncoded(original.getEncodedSalt(), original.getEncodedHash());

        assertTrue(restored.matches("secret123".toCharArray()));
        assertEquals(original.getEncodedSalt(), restored.getEncodedSalt());
        assertEquals(original.getEncodedHash(), restored.getEncodedHash());
    }

    @Test(expected = IllegalArgumentException.class)
    public void storedValuesMustBeBase64() {
        HashedSecret.fromEncoded("not*base64", "not*base64");
    }
}
