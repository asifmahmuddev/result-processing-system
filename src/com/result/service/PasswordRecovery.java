package com.result.service;

/**
 * Proof that a user answered the security question correctly. Only AccountService.verifyRecovery creates one, and resetPassword needs it.
 */
public final class PasswordRecovery {

    private final String accountId;

    PasswordRecovery(String accountId) {
        this.accountId = accountId;
    }

    public String getAccountId() {
        return accountId;
    }
}
