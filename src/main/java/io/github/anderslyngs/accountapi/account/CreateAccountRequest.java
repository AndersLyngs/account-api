package io.github.anderslyngs.accountapi.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request body for creating an account. There is no owner field: the account
 * always belongs to the logged-in user.
 *
 * @param name           a label that tells the owner's accounts apart, such as "Savings"
 * @param initialBalance the starting balance, with at most two decimals; optional, defaults to zero
 */
public record CreateAccountRequest(
        @NotBlank @Size(max = 100) String name,
        @PositiveOrZero @Digits(integer = 15, fraction = 2) BigDecimal initialBalance) {
}
