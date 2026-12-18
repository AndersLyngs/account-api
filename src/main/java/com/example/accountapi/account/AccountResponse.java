package com.example.accountapi.account;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * What the API returns for an account. Kept separate from {@link Account} so
 * the domain model can change without changing the API.
 *
 * @param id      unique id of the account
 * @param owner   the user the account belongs to
 * @param name    a label that tells the owner's accounts apart
 * @param balance the current balance
 */
public record AccountResponse(UUID id, String owner, String name, BigDecimal balance) {

    /**
     * Builds the API representation of an account.
     *
     * @param account the domain account
     * @return the response with the account's current values
     */
    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getOwner(), account.getName(), account.getBalance());
    }
}
