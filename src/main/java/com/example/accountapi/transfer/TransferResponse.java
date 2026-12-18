package com.example.accountapi.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * What the API returns for a transfer.
 *
 * @param id            unique id of the transfer
 * @param fromAccountId the account the money was taken from
 * @param toAccountId   the account the money was put into
 * @param amount        the amount moved
 * @param createdAt     when the transfer happened
 */
public record TransferResponse(UUID id, UUID fromAccountId, UUID toAccountId, BigDecimal amount, Instant createdAt) {

    /**
     * Builds the API representation of a transfer.
     *
     * @param transfer the stored transfer
     * @return the response with the transfer's values
     */
    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(transfer.getId(), transfer.getFromAccountId(), transfer.getToAccountId(),
                transfer.getAmount(), transfer.getCreatedAt());
    }
}
