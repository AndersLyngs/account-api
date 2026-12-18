package com.example.accountapi.account;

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

    @Override
    public Optional<Account> findByIdWithLock(UUID id) {
        return Optional.ofNullable(entityManager.find(Account.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    @Override
    public List<Account> findAll() {
        return List.copyOf(entityManager.createQuery("from Account", Account.class).getResultList());
    }
}
