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
     * Returns the accounts that belong to a user.
     *
     * @param currentUser the logged-in user's username
     * @return the user's accounts, in no particular order
     */
    public List<Account> listAccounts(String currentUser) {
        return repository.findByOwner(currentUser);
    }

    /**
     * Gets one of the user's accounts by its id. Another user's account is
     * reported as not found, so users cannot find out which accounts exist.
     *
     * @param id          the account id
     * @param currentUser the logged-in user's username
     * @return the account
     * @throws AccountNotFoundException if no account has that id, or it belongs to someone else
     */
    public Account getAccount(UUID id, String currentUser) {
        return repository.findById(id)
                .filter(account -> account.isOwnedBy(currentUser))
                .orElseThrow(() -> new AccountNotFoundException(id));
    }
}
