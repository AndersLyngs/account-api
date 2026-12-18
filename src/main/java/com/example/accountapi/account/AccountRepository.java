package com.example.accountapi.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage for accounts. The service only depends on this interface, so the
 * in-memory implementation can later be replaced by a database one.
 */
public interface AccountRepository {

    /**
     * Stores an account, replacing any stored account with the same id.
     *
     * @param account the account to store
     * @return the stored account
     */
    Account save(Account account);

    /**
     * Looks up an account by its id.
     *
     * @param id the account id
     * @return the account, or an empty {@code Optional} if no account has that id
     */
    Optional<Account> findById(UUID id);

    /**
     * Returns all stored accounts, in no particular order.
     *
     * @return an unmodifiable list of accounts, empty if there are none
     */
    List<Account> findAll();
}
