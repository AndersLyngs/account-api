package com.example.accountapi.account;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class AccountServiceTest {

    private final InMemoryAccountRepository repository = new InMemoryAccountRepository();
    private final AccountService service = new AccountService(repository);

    /**
     * Verifies that creating an account stores it with the given owner, name and initial balance.
     */
    @Test
    void createAccountStoresAccountWithGivenDetails() {
        BigDecimal initialBalance = new BigDecimal("250.00");

        Account account = service.createAccount("alice", "Savings", initialBalance);

        assertThat(account.getId()).isNotNull();
        assertThat(account.getOwner()).isEqualTo("alice");
        assertThat(account.getName()).isEqualTo("Savings");
        assertThat(account.getBalance()).isEqualByComparingTo(initialBalance);
        assertThat(repository.findById(account.getId())).contains(account);
    }

    /**
     * Verifies that a new account gets a balance of zero when no initial balance is given.
     */
    @Test
    void createAccountDefaultsBalanceToZeroWhenNoneIsGiven() {
        Account account = service.createAccount("alice", "Budget", null);

        assertThat(account.getBalance()).isZero();
    }

    /**
     * Verifies that listing accounts returns every account that has been created.
     */
    @Test
    void listAccountsReturnsAllCreatedAccounts() {
        Account savings = service.createAccount("alice", "Savings", BigDecimal.TEN);
        Account checking = service.createAccount("bob", "Checking", BigDecimal.ONE);

        List<Account> accounts = service.listAccounts();

        assertThat(accounts).containsExactlyInAnyOrder(savings, checking);
    }

    /**
     * Verifies that getting an account by its id returns that account.
     */
    @Test
    void getAccountReturnsAccountById() {
        Account created = service.createAccount("alice", "Savings", BigDecimal.TEN);

        Account account = service.getAccount(created.getId());

        assertThat(account).isSameAs(created);
    }

    /**
     * Verifies that getting an account with an unknown id throws an exception naming that id.
     */
    @Test
    void getAccountThrowsForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.getAccount(unknownId));

        assertThat(ex.getAccountId()).isEqualTo(unknownId);
    }
}
