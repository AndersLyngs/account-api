package io.github.anderslyngs.accountapi.account;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class AccountTest {

    /**
     * Verifies that a withdrawal reduces the balance by the withdrawn amount.
     */
    @Test
    void withdrawReducesBalance() {
        Account account = accountWithBalance("100.00");

        account.withdraw(new BigDecimal("30.50"));

        assertThat(account.getBalance()).isEqualByComparingTo("69.50");
    }

    /**
     * Verifies that withdrawing the entire balance is allowed and leaves the account at zero.
     */
    @Test
    void withdrawAllowsTakingTheEntireBalance() {
        Account account = accountWithBalance("40.00");

        account.withdraw(new BigDecimal("40.00"));

        assertThat(account.getBalance()).isZero();
    }

    /**
     * Verifies that a withdrawal larger than the balance fails and leaves the balance unchanged.
     */
    @Test
    void withdrawFailsWhenBalanceIsInsufficient() {
        Account account = accountWithBalance("10.00");

        InsufficientFundsException ex = catchThrowableOfType(InsufficientFundsException.class,
                () -> account.withdraw(new BigDecimal("10.01")));

        assertThat(ex.getAccountId()).isEqualTo(account.getId());
        assertThat(account.getBalance()).isEqualByComparingTo("10.00");
    }

    /**
     * Verifies that a deposit increases the balance by the deposited amount.
     */
    @Test
    void depositIncreasesBalance() {
        Account account = accountWithBalance("5.00");

        account.deposit(new BigDecimal("2.25"));

        assertThat(account.getBalance()).isEqualByComparingTo("7.25");
    }

    /**
     * Verifies that depositing a non-positive amount is rejected.
     */
    @Test
    void depositFailsWhenAmountIsNotPositive() {
        Account account = accountWithBalance("5.00");

        IllegalArgumentException ex = catchThrowableOfType(IllegalArgumentException.class,
                () -> account.deposit(BigDecimal.ZERO));

        assertThat(ex).hasMessage("Amount must be positive, was 0");
    }

    private static Account accountWithBalance(String balance) {
        return new Account(UUID.randomUUID(), "alice", "Savings", new BigDecimal(balance));
    }
}
