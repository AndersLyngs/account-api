package com.example.accountapi.transfer;

/**
 * Thrown when a transfer request breaks a business rule, such as moving money
 * from an account to itself.
 */
public class InvalidTransferException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message what is wrong with the transfer
     */
    public InvalidTransferException(String message) {
        super(message);
    }
}
