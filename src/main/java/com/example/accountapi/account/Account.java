package com.example.accountapi.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * A bank account, stored as a JPA entity. The balance is mutable because
 * transfers change it; everything else is fixed when the account is created.
 * The fields are not {@code final} only because JPA needs to set them when
 * loading an account; no setters are exposed.
 */
@Entity
public class Account {

    @Id
    private UUID id;

    @Column(nullable = false, length = 100)
    private String owner;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    /** Used by JPA only. */
    protected Account() {
    }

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

    /**
     * Tells whether the account belongs to a user.
     *
     * @param username the user's username
     * @return {@code true} if the user owns the account
     */
    public boolean isOwnedBy(String username) {
        return owner.equals(username);
    }

    /**
     * Takes money out of the account.
     *
     * @param amount the amount to take out; must be positive
     * @throws IllegalArgumentException   if the amount is not positive
     * @throws InsufficientFundsException if the balance is smaller than the amount
     */
    public void withdraw(BigDecimal amount) {
        requirePositive(amount);
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException(id, amount);
        }
        balance = balance.subtract(amount);
    }

    /**
     * Puts money into the account.
     *
     * @param amount the amount to put in; must be positive
     * @throws IllegalArgumentException if the amount is not positive
     */
    public void deposit(BigDecimal amount) {
        requirePositive(amount);
        balance = balance.add(amount);
    }

    private static void requirePositive(BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive, was " + amount.toPlainString());
        }
    }
}
