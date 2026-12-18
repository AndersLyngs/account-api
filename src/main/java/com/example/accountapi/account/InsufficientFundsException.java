package com.example.accountapi.account;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Thrown when an account does not have enough money for a withdrawal.
 */
public class InsufficientFundsException extends RuntimeException {

    private final UUID accountId;

    /**
     * Creates the exception.
     *
     * @param accountId the account that lacks funds
     * @param requested the amount that was asked for
     */
    public InsufficientFundsException(UUID accountId, BigDecimal requested) {
        super("Account " + accountId + " has insufficient funds for " + requested.toPlainString());
        this.accountId = accountId;
    }

    /**
     * Returns the account that lacks funds.
     *
     * @return the account id
     */
    public UUID getAccountId() {
        return accountId;
    }
}
