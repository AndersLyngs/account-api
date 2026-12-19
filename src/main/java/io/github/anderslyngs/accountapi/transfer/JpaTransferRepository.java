package io.github.anderslyngs.accountapi.transfer;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores transfer records in the database through JPA.
 */
@ApplicationScoped
class JpaTransferRepository implements TransferRepository {

    private final EntityManager entityManager;

    JpaTransferRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Transfer add(Transfer transfer) {
        entityManager.persist(transfer);
        return transfer;
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return Optional.ofNullable(entityManager.find(Transfer.class, id));
    }

    @Override
    public List<Transfer> findByAccountId(UUID accountId) {
        return List.copyOf(entityManager.createQuery("""
                        from Transfer
                        where fromAccountId = :accountId or toAccountId = :accountId
                        order by createdAt desc, id""", Transfer.class)
                .setParameter("accountId", accountId)
                .getResultList());
    }
}
