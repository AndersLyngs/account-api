package com.example.accountapi.account;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Business logic for accounts. Knows nothing about HTTP.
 */
@ApplicationScoped
public class AccountService {

    private final AccountRepository repository;

    /**
     * Creates the service.
     *
     * @param repository where accounts are stored
     */
    public AccountService(AccountRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates and stores a new account with a generated id.
     *
     * @param owner          the user the account belongs to
     * @param name           a label that tells the owner's accounts apart
     * @param initialBalance the starting balance, or {@code null} for zero
     * @return the created account
     * @throws NullPointerException if {@code owner} or {@code name} is null
     */
    @Transactional
    public Account createAccount(String owner, String name, BigDecimal initialBalance) {
        BigDecimal balance = initialBalance == null ? BigDecimal.ZERO : initialBalance;
        Account account = new Account(UUID.randomUUID(), owner, name, balance);
        return repository.add(account);
    }

    /**
     * Returns all accounts.
     *
     * @return the accounts, in no particular order
     */
    public List<Account> listAccounts() {
        return repository.findAll();
    }

    /**
     * Gets an account by its id.
     *
     * @param id the account id
     * @return the account
     * @throws AccountNotFoundException if no account has that id
     */
    public Account getAccount(UUID id) {
        return repository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
