package com.example.accountapi.account;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        assertNotNull(account.getId());
        assertEquals("alice", account.getOwner());
        assertEquals("Savings", account.getName());
        assertEquals(initialBalance, account.getBalance());
        assertEquals(Optional.of(account), repository.findById(account.getId()));
    }

    /**
     * Verifies that a new account gets a balance of zero when no initial balance is given.
     */
    @Test
    void createAccountDefaultsBalanceToZeroWhenNoneIsGiven() {
        Account account = service.createAccount("alice", "Budget", null);

        assertEquals(BigDecimal.ZERO, account.getBalance());
    }

    /**
     * Verifies that listing accounts returns every account that has been created.
     */
    @Test
    void listAccountsReturnsAllCreatedAccounts() {
        Account savings = service.createAccount("alice", "Savings", BigDecimal.TEN);
        Account checking = service.createAccount("bob", "Checking", BigDecimal.ONE);

        List<Account> accounts = service.listAccounts();

        assertEquals(2, accounts.size());
        assertTrue(accounts.containsAll(List.of(savings, checking)));
    }

    /**
     * Verifies that looking up an account by an unknown id returns no account.
     */
    @Test
    void findAccountReturnsEmptyForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        Optional<Account> account = service.findAccount(unknownId);

        assertTrue(account.isEmpty());
    }
}
