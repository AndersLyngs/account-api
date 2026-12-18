package com.example.accountapi.transfer;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * A completed transfer of money from one account to another.
 *
 * @param fromAccountId the account the money was taken from
 * @param toAccountId   the account the money was put into
 * @param amount        the amount moved
 */
public record Transfer(UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
}
