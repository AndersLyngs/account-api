package io.github.anderslyngs.accountapi.account;

import java.util.UUID;

/**
 * Thrown when an account that is asked for does not exist.
 */
public class AccountNotFoundException extends RuntimeException {

    private final UUID accountId;

    public AccountNotFoundException(UUID accountId) {
        super("Account " + accountId + " not found");
        this.accountId = accountId;
    }

    public UUID getAccountId() {
        return accountId;
    }
}
