package io.github.anderslyngs.accountapi.account;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores accounts in the database through JPA. Accounts it returns are managed
 * entities, so Hibernate writes their changes when the transaction commits.
 */
@ApplicationScoped
class JpaAccountRepository implements AccountRepository {

    private final EntityManager entityManager;

    JpaAccountRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Account add(Account account) {
        entityManager.persist(account);
        return account;
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(Account.class, id));
    }

    /**
     * {@inheritDoc}
     * <p>
     * If the account was already loaded earlier in the transaction, a plain
     * {@code find} with a lock would lock the row but keep the old, possibly
     * stale values. Refreshing with the lock re-reads the row with
     * {@code SELECT ... FOR UPDATE}, so the caller always gets the current balance.
     */
    @Override
    public Optional<Account> findByIdWithLock(UUID id) {
        Account account = entityManager.find(Account.class, id);
        if (account == null) {
            return Optional.empty();
        }
        entityManager.refresh(account, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(account);
    }

    @Override
    public List<Account> findByOwner(String owner) {
        return List.copyOf(entityManager.createQuery("from Account where owner = :owner", Account.class)
                .setParameter("owner", owner)
                .getResultList());
    }
}
