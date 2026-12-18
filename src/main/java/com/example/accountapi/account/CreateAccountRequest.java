package com.example.accountapi.account;

import java.math.BigDecimal;

/**
 * Request body for creating an account. The owner moves to the logged-in user
 * once security is added.
 *
 * @param owner          the user the account belongs to
 * @param name           a label that tells the owner's accounts apart, such as "Savings"
 * @param initialBalance the starting balance; optional, defaults to zero
 */
public record CreateAccountRequest(String owner, String name, BigDecimal initialBalance) {
}
