package io.github.anderslyngs.accountapi.transfer;

/**
 * Thrown when a transfer request breaks a business rule, such as moving money
 * from an account to itself.
 */
public class InvalidTransferException extends RuntimeException {

    public InvalidTransferException(String message) {
        super(message);
    }
}
