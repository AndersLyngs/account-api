package io.github.anderslyngs.accountapi.transfer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage for transfer records. It is append-only on purpose: there are no
 * methods to change or delete a transfer, so the history cannot be rewritten.
 */
public interface TransferRepository {

    /**
     * Adds a new transfer record.
     *
     * @param transfer the transfer; no stored transfer may have the same id
     * @return the added transfer
     */
    Transfer add(Transfer transfer);

    /**
     * Looks up a transfer by its id.
     *
     * @param id the transfer id
     * @return the transfer, or an empty {@code Optional} if no transfer has that id
     */
    Optional<Transfer> findById(UUID id);

    /**
     * Returns every transfer into or out of an account, newest first.
     *
     * @param accountId the account id
     * @return an unmodifiable list of transfers, empty if there are none
     */
    List<Transfer> findByAccountId(UUID accountId);
}
