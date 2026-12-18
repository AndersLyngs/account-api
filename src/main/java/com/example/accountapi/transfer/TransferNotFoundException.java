package com.example.accountapi.transfer;

import java.util.UUID;

/**
 * Thrown when a transfer that is asked for does not exist.
 */
public class TransferNotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param transferId the id that no transfer has
     */
    public TransferNotFoundException(UUID transferId) {
        super("Transfer " + transferId + " not found");
    }
}
