package com.example.accountapi.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage for accounts. The services only depend on this interface, so the
 * storage can change without touching them: the application uses a database,
 * and unit tests use an in-memory map.
 * <p>
 * Accounts returned by this repository are live: changes made to them inside a
 * transaction are stored when it commits, so there is no separate update method.
 */
public interface AccountRepository {

    /**
     * Adds a new account. From then on, changes to it are stored as described above.
     *
     * @param account the new account; no stored account may have the same id
     * @return the added account
     */
    Account add(Account account);

    /**
     * Looks up an account by its id.
     *
     * @param id the account id
     * @return the account, or an empty {@code Optional} if no account has that id
     */
    Optional<Account> findById(UUID id);

    /**
     * Looks up an account by its id and locks it until the current transaction
     * ends, so no other transaction can change it in the meantime. Must be called
     * inside a transaction.
     *
     * @param id the account id
     * @return the locked account, or an empty {@code Optional} if no account has that id
     */
    Optional<Account> findByIdWithLock(UUID id);

    /**
     * Returns all stored accounts, in no particular order.
     *
     * @return an unmodifiable list of accounts, empty if there are none
     */
    List<Account> findAll();
}
