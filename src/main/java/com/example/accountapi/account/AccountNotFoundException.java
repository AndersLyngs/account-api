package com.example.accountapi.account;

import java.util.UUID;

/**
 * Thrown when an account that is asked for does not exist.
 */
public class AccountNotFoundException extends RuntimeException {

    private final UUID accountId;

    /**
     * Creates the exception.
     *
     * @param accountId the id that no account has
     */
    public AccountNotFoundException(UUID accountId) {
        super("Account " + accountId + " not found");
        this.accountId = accountId;
    }

    /**
     * Returns the id that no account has.
     *
     * @return the missing account's id
     */
    public UUID getAccountId() {
        return accountId;
    }
}
