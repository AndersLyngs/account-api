package com.example.accountapi.transfer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A completed transfer of money from one account to another, stored as the
 * audit record of that transfer. It is written in the same database
 * transaction as the balance changes, so a transfer is recorded if and only
 * if it happened. Records are never changed or deleted.
 */
@Entity
@Table(indexes = {
        @Index(name = "transfer_from_account", columnList = "fromAccountId"),
        @Index(name = "transfer_to_account", columnList = "toAccountId")
})
public class Transfer {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID fromAccountId;

    @Column(nullable = false, updatable = false)
    private UUID toAccountId;

    @Column(nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** Used by JPA only. */
    protected Transfer() {
    }

    /**
     * Creates a transfer record.
     *
     * @param id            unique id of the transfer
     * @param fromAccountId the account the money was taken from
     * @param toAccountId   the account the money was put into
     * @param amount        the amount moved
     * @param createdAt     when the transfer happened
     * @throws NullPointerException if any argument is null
     */
    public Transfer(UUID id, UUID fromAccountId, UUID toAccountId, BigDecimal amount, Instant createdAt) {
        this.id = Objects.requireNonNull(id);
        this.fromAccountId = Objects.requireNonNull(fromAccountId);
        this.toAccountId = Objects.requireNonNull(toAccountId);
        this.amount = Objects.requireNonNull(amount);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /**
     * Returns the unique id of the transfer.
     *
     * @return the transfer id
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the account the money was taken from.
     *
     * @return the source account id
     */
    public UUID getFromAccountId() {
        return fromAccountId;
    }

    /**
     * Returns the account the money was put into.
     *
     * @return the target account id
     */
    public UUID getToAccountId() {
        return toAccountId;
    }

    /**
     * Returns the amount moved.
     *
     * @return the amount
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Returns when the transfer happened.
     *
     * @return the time of the transfer
     */
    public Instant getCreatedAt() {
        return createdAt;
    }
}
