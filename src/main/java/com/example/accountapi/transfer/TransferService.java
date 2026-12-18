package com.example.accountapi.transfer;

import com.example.accountapi.account.Account;
import com.example.accountapi.account.AccountNotFoundException;
import com.example.accountapi.account.AccountRepository;
import com.example.accountapi.account.InsufficientFundsException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Moves money between accounts and keeps the record of every transfer.
 * Knows nothing about HTTP.
 */
@ApplicationScoped
public class TransferService {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param accounts  where accounts are stored
     * @param transfers where transfer records are stored
     * @param clock     the clock used to timestamp transfers
     */
    public TransferService(AccountRepository accounts, TransferRepository transfers, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.clock = clock;
    }

    /**
     * Moves an amount from one account to another and records the transfer.
     * Runs in one database transaction, so either both balances change and the
     * transfer is recorded, or nothing happens; the changes are stored when the
     * transaction commits.
     * <p>
     * Both accounts are locked before their balances are read, so concurrent
     * transfers cannot overdraw an account or lose an update. They are always
     * locked in the same order (by id), so two opposite transfers between the
     * same accounts cannot deadlock by each holding one lock and waiting for the other.
     * <p>
     * The user must own the source account. The target account may belong to
     * anyone, since paying someone else is the point of a transfer.
     *
     * @param currentUser   the logged-in user's username
     * @param fromAccountId the account to take the money from
     * @param toAccountId   the account to put the money into
     * @param amount        the amount to move; must be positive
     * @return the recorded transfer
     * @throws InvalidTransferException   if the accounts are the same or the amount is not positive
     * @throws AccountNotFoundException   if either account does not exist, or the source account
     *                                    belongs to someone else
     * @throws InsufficientFundsException if the source account's balance is smaller than the amount
     */
    @Transactional
    public Transfer transfer(String currentUser, UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidTransferException("Cannot transfer from an account to itself");
        }
        if (amount.signum() <= 0) {
            throw new InvalidTransferException("Amount must be positive, was " + amount.toPlainString());
        }
        UUID firstId = fromAccountId.compareTo(toAccountId) < 0 ? fromAccountId : toAccountId;
        UUID secondId = firstId.equals(fromAccountId) ? toAccountId : fromAccountId;
        Account first = lockAccount(firstId);
        Account second = lockAccount(secondId);
        Account from = first.getId().equals(fromAccountId) ? first : second;
        Account to = from == first ? second : first;
        if (!from.isOwnedBy(currentUser)) {
            throw new AccountNotFoundException(fromAccountId);
        }
        from.withdraw(amount);
        to.deposit(amount);
        Transfer transfer = new Transfer(UUID.randomUUID(), fromAccountId, toAccountId, amount, clock.instant());
        return transfers.add(transfer);
    }

    /**
     * Gets a transfer by its id. A user can see a transfer if they own either
     * of its accounts; other transfers are reported as not found.
     *
     * @param id          the transfer id
     * @param currentUser the logged-in user's username
     * @return the transfer
     * @throws TransferNotFoundException if no transfer has that id, or the user owns neither account
     */
    public Transfer getTransfer(UUID id, String currentUser) {
        return transfers.findById(id)
                .filter(transfer -> ownsAccount(transfer.getFromAccountId(), currentUser)
                        || ownsAccount(transfer.getToAccountId(), currentUser))
                .orElseThrow(() -> new TransferNotFoundException(id));
    }

    /**
     * Returns the history of one of the user's accounts: every transfer into or
     * out of it, newest first.
     *
     * @param accountId   the account id
     * @param currentUser the logged-in user's username
     * @return the account's transfers, empty if there are none
     * @throws AccountNotFoundException if the account does not exist, or it belongs to someone else
     */
    public List<Transfer> listTransfersForAccount(UUID accountId, String currentUser) {
        requireOwnAccount(accountId, currentUser);
        return transfers.findByAccountId(accountId);
    }

    private boolean ownsAccount(UUID accountId, String currentUser) {
        return accounts.findById(accountId).filter(account -> account.isOwnedBy(currentUser)).isPresent();
    }

    /** Another user's account is reported as not found, so users cannot find out which accounts exist. */
    private void requireOwnAccount(UUID accountId, String currentUser) {
        if (!ownsAccount(accountId, currentUser)) {
            throw new AccountNotFoundException(accountId);
        }
    }

    private Account lockAccount(UUID id) {
        return accounts.findByIdWithLock(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
