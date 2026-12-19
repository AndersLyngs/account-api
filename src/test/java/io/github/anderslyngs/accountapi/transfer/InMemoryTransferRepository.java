package io.github.anderslyngs.accountapi.transfer;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps transfer records in a map, so unit tests can run the services without
 * a database. Not a CDI bean: the application itself uses {@link JpaTransferRepository}.
 */
public class InMemoryTransferRepository implements TransferRepository {

    private final Map<UUID, Transfer> transfers = new ConcurrentHashMap<>();

    @Override
    public Transfer add(Transfer transfer) {
        if (transfers.putIfAbsent(transfer.getId(), transfer) != null) {
            throw new IllegalArgumentException("Transfer " + transfer.getId() + " already exists");
        }
        return transfer;
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return Optional.ofNullable(transfers.get(id));
    }

    @Override
    public List<Transfer> findByAccountId(UUID accountId) {
        return transfers.values().stream()
                .filter(t -> t.getFromAccountId().equals(accountId) || t.getToAccountId().equals(accountId))
                .sorted(Comparator.comparing(Transfer::getCreatedAt).reversed().thenComparing(Transfer::getId))
                .toList();
    }
}
