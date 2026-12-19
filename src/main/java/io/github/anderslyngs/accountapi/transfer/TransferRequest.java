package io.github.anderslyngs.accountapi.transfer;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request body for a transfer.
 *
 * @param fromAccountId the account to take the money from
 * @param toAccountId   the account to put the money into
 * @param amount        the amount to move; positive, with at most two decimals
 */
public record TransferRequest(
        @NotNull UUID fromAccountId,
        @NotNull UUID toAccountId,
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount) {
}
