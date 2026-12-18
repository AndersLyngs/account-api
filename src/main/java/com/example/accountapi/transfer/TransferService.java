package com.example.accountapi.transfer;

import com.example.accountapi.account.Account;
import com.example.accountapi.account.AccountNotFoundException;
import com.example.accountapi.account.AccountRepository;
import com.example.accountapi.account.InsufficientFundsException;
import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Moves money between accounts. Knows nothing about HTTP.
 */
@ApplicationScoped
public class TransferService {

    private final AccountRepository accounts;

    /**
     * Creates the service.
     *
     * @param accounts where accounts are stored
     */
    public TransferService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    /**
     * Moves an amount from one account to another. Either both balances change
     * or neither does.
     * <p>
     * The method is {@code synchronized} so concurrent transfers cannot interleave
     * while accounts live in memory. Once accounts are stored in a database, a
     * transaction with row locks takes over that job.
     *
     * @param fromAccountId the account to take the money from
     * @param toAccountId   the account to put the money into
     * @param amount        the amount to move; must be positive
     * @return the completed transfer
     * @throws InvalidTransferException   if the accounts are the same or the amount is not positive
     * @throws AccountNotFoundException   if either account does not exist
     * @throws InsufficientFundsException if the source account's balance is smaller than the amount
     */
    public synchronized Transfer transfer(UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidTransferException("Cannot transfer from an account to itself");
        }
        if (amount.signum() <= 0) {
            throw new InvalidTransferException("Amount must be positive, was " + amount.toPlainString());
        }
        Account from = getAccount(fromAccountId);
        Account to = getAccount(toAccountId);
        from.withdraw(amount);
        to.deposit(amount);
        accounts.save(from);
        accounts.save(to);
        return new Transfer(fromAccountId, toAccountId, amount);
    }

    private Account getAccount(UUID id) {
        return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
