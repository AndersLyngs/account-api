package io.github.anderslyngs.accountapi.account;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps accounts in a map, so unit tests can run the services without a database.
 * It returns the stored objects themselves, so changes to them are kept, as the
 * {@link AccountRepository} contract requires. Not a CDI bean: the application
 * itself uses {@link JpaAccountRepository}.
 */
public class InMemoryAccountRepository implements AccountRepository {

    private final Map<UUID, Account> accounts = new ConcurrentHashMap<>();

    @Override
    public Account add(Account account) {
        if (accounts.putIfAbsent(account.getId(), account) != null) {
            throw new IllegalArgumentException("Account " + account.getId() + " already exists");
        }
        return account;
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return Optional.ofNullable(accounts.get(id));
    }

    /** Same as {@link #findById}: unit tests are single-threaded, so nothing needs locking. */
    @Override
    public Optional<Account> findByIdWithLock(UUID id) {
        return findById(id);
    }

    @Override
    public List<Account> findByOwner(String owner) {
        return accounts.values().stream()
                .filter(account -> account.getOwner().equals(owner))
                .toList();
    }
}
