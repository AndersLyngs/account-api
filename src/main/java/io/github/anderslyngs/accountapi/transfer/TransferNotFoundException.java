package io.github.anderslyngs.accountapi.transfer;

import java.util.UUID;

/**
 * Thrown when a transfer that is asked for does not exist.
 */
public class TransferNotFoundException extends RuntimeException {

    public TransferNotFoundException(UUID transferId) {
        super("Transfer " + transferId + " not found");
    }
}
