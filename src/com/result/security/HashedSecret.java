package com.result.security;

import com.result.config.SecurityConfig;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class HashedSecret {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final char[] WARM_UP_SECRET = "warm-up".toCharArray();

    private final byte[] salt;
    private final byte[] hash;

    private HashedSecret(byte[] salt, byte[] hash) {
        this.salt = salt;
        this.hash = hash;
    }

    public static HashedSecret of(char[] secret) {
        byte[] salt = new byte[SecurityConfig.SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        return new HashedSecret(salt, computeHash(secret, salt));
    }

    /**
     * Restores a hash from its Base64-encoded salt and hash, as stored in the database.
     */
    public static HashedSecret fromEncoded(String encodedSalt, String encodedHash) {
        Base64.Decoder decoder = Base64.getDecoder();
        return new HashedSecret(decoder.decode(encodedSalt), decoder.decode(encodedHash));
    }

    /**
     * Loads the hash algorithm and seeds the random generator, which can take seconds the first time in a JVM. The hash algorithm is
     * loaded first because every login needs it.
     */
    public static void warmUp() {
        computeHash(WARM_UP_SECRET, new byte[SecurityConfig.SALT_LENGTH_BYTES]);
        SECURE_RANDOM.nextBytes(new byte[SecurityConfig.SALT_LENGTH_BYTES]);
    }

    /**
     * Compares in constant time, so the time taken does not reveal how much of the hash matched.
     */
    public boolean matches(char[] candidate) {
        return MessageDigest.isEqual(hash, computeHash(candidate, salt));
    }

    public String getEncodedSalt() {
        return Base64.getEncoder().encodeToString(salt);
    }

    public String getEncodedHash() {
        return Base64.getEncoder().encodeToString(hash);
    }

    private static byte[] computeHash(char[] secret, byte[] salt) {
        PBEKeySpec keySpec = new PBEKeySpec(secret, salt, SecurityConfig.HASH_ITERATIONS, SecurityConfig.HASH_LENGTH_BITS);
        try {
            return SecretKeyFactory.getInstance(SecurityConfig.HASH_ALGORITHM).generateSecret(keySpec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(SecurityConfig.HASH_ALGORITHM + " is not supported by this JVM.", e);
        } finally {
            keySpec.clearPassword();
        }
    }
}
