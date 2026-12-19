package io.github.anderslyngs.accountapi.account;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Thrown when an account does not have enough money for a withdrawal.
 */
public class InsufficientFundsException extends RuntimeException {

    private final UUID accountId;

    public InsufficientFundsException(UUID accountId, BigDecimal requested) {
        super("Account " + accountId + " has insufficient funds for " + requested.toPlainString());
        this.accountId = accountId;
    }

    public UUID getAccountId() {
        return accountId;
    }
}
