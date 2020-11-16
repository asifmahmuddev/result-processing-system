package com.result.config;

public final class SecurityConfig {

    public static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";
    // The minimum PBKDF2 iteration count recommended by NIST SP 800-63B.
    public static final int HASH_ITERATIONS = 10_000;
    public static final int HASH_LENGTH_BITS = 256;
    public static final int SALT_LENGTH_BYTES = 16;

    private SecurityConfig() {}
}
