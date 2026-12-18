package com.example.accountapi.account;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * A bank account. The balance is mutable because transfers change it;
 * everything else is fixed when the account is created.
 */
public class Account {

    private final UUID id;
    private final String owner;
    private final String name;
    private BigDecimal balance;

    /**
     * Creates an account.
     *
     * @param id      unique id of the account
     * @param owner   the user the account belongs to
     * @param name    a label that tells the owner's accounts apart, such as "Savings"
     * @param balance the current balance
     * @throws NullPointerException if any argument is null
     */
    public Account(UUID id, String owner, String name, BigDecimal balance) {
        this.id = Objects.requireNonNull(id);
        this.owner = Objects.requireNonNull(owner);
        this.name = Objects.requireNonNull(name);
        this.balance = Objects.requireNonNull(balance);
    }

    /**
     * Returns the unique id of the account.
     *
     * @return the account id
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the user the account belongs to.
     *
     * @return the owner's username
     */
    public String getOwner() {
        return owner;
    }

    /**
     * Returns the label that tells the owner's accounts apart.
     *
     * @return the account name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the current balance.
     *
     * @return the balance
     */
    public BigDecimal getBalance() {
        return balance;
    }
}
