package com.example.accountapi.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request body for creating an account. The owner moves to the logged-in user
 * once security is added.
 *
 * @param owner          the user the account belongs to
 * @param name           a label that tells the owner's accounts apart, such as "Savings"
 * @param initialBalance the starting balance, with at most two decimals; optional, defaults to zero
 */
public record CreateAccountRequest(
        @NotBlank @Size(max = 100) String owner,
        @NotBlank @Size(max = 100) String name,
        @PositiveOrZero @Digits(integer = 15, fraction = 2) BigDecimal initialBalance) {
}
