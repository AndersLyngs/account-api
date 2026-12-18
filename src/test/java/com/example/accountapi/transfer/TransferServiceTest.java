package com.example.accountapi.transfer;

import com.example.accountapi.TestClock;
import com.example.accountapi.account.Account;
import com.example.accountapi.account.AccountNotFoundException;
import com.example.accountapi.account.InMemoryAccountRepository;
import com.example.accountapi.account.InsufficientFundsException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class TransferServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    private final InMemoryAccountRepository accounts = new InMemoryAccountRepository();
    private final InMemoryTransferRepository transfers = new InMemoryTransferRepository();
    private final TestClock clock = new TestClock(NOW);
    private final TransferService service = new TransferService(accounts, transfers, clock);

    /**
     * Verifies that a transfer moves the amount from the source account to the target account.
     */
    @Test
    void transferMovesFundsBetweenAccounts() {
        Account from = storedAccount("500.00");
        Account to = storedAccount("100.00");

        Transfer transfer = service.transfer(from.getId(), to.getId(), new BigDecimal("200.00"));

        assertThat(transfer.getAmount()).isEqualByComparingTo("200.00");
        assertThat(from.getBalance()).isEqualByComparingTo("300.00");
        assertThat(to.getBalance()).isEqualByComparingTo("300.00");
    }

    /**
     * Verifies that a transfer fails and leaves both balances unchanged when the source account has insufficient funds.
     */
    @Test
    void transferFailsWhenBalanceIsInsufficient() {
        Account from = storedAccount("50.00");
        Account to = storedAccount("0.00");

        InsufficientFundsException ex = catchThrowableOfType(InsufficientFundsException.class,
                () -> service.transfer(from.getId(), to.getId(), new BigDecimal("200.00")));

        assertThat(ex.getAccountId()).isEqualTo(from.getId());
        assertThat(from.getBalance()).isEqualByComparingTo("50.00");
        assertThat(to.getBalance()).isZero();
    }

    /**
     * Verifies that a transfer from an account that does not exist fails with that account's id.
     */
    @Test
    void transferFailsWhenSourceAccountDoesNotExist() {
        UUID unknownId = UUID.randomUUID();
        Account to = storedAccount("0.00");

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.transfer(unknownId, to.getId(), BigDecimal.ONE));

        assertThat(ex.getAccountId()).isEqualTo(unknownId);
    }

    /**
     * Verifies that a transfer to an account that does not exist fails and leaves the source balance unchanged.
     */
    @Test
    void transferFailsWhenTargetAccountDoesNotExist() {
        Account from = storedAccount("10.00");
        UUID unknownId = UUID.randomUUID();

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.transfer(from.getId(), unknownId, BigDecimal.ONE));

        assertThat(ex.getAccountId()).isEqualTo(unknownId);
        assertThat(from.getBalance()).isEqualByComparingTo("10.00");
    }

    /**
     * Verifies that a transfer from an account to itself is rejected.
     */
    @Test
    void transferFailsWhenAccountsAreTheSame() {
        Account account = storedAccount("10.00");

        InvalidTransferException ex = catchThrowableOfType(InvalidTransferException.class,
                () -> service.transfer(account.getId(), account.getId(), BigDecimal.ONE));

        assertThat(ex).hasMessage("Cannot transfer from an account to itself");
    }

    /**
     * Verifies that a transfer of a non-positive amount is rejected and leaves both balances unchanged.
     */
    @Test
    void transferFailsWhenAmountIsNotPositive() {
        Account from = storedAccount("10.00");
        Account to = storedAccount("10.00");

        InvalidTransferException ex = catchThrowableOfType(InvalidTransferException.class,
                () -> service.transfer(from.getId(), to.getId(), new BigDecimal("-5")));

        assertThat(ex).hasMessage("Amount must be positive, was -5");
        assertThat(from.getBalance()).isEqualByComparingTo("10.00");
        assertThat(to.getBalance()).isEqualByComparingTo("10.00");
    }

    /**
     * Verifies that a completed transfer is recorded with its accounts, amount and the current time.
     */
    @Test
    void transferIsRecordedWithTimestamp() {
        Account from = storedAccount("50.00");
        Account to = storedAccount("0.00");

        Transfer transfer = service.transfer(from.getId(), to.getId(), new BigDecimal("20.00"));

        assertThat(transfers.findById(transfer.getId())).contains(transfer);
        assertThat(transfer.getFromAccountId()).isEqualTo(from.getId());
        assertThat(transfer.getToAccountId()).isEqualTo(to.getId());
        assertThat(transfer.getCreatedAt()).isEqualTo(NOW);
    }

    /**
     * Verifies that a failed transfer leaves no record in either account's history.
     */
    @Test
    void failedTransferIsNotRecorded() {
        Account from = storedAccount("5.00");
        Account to = storedAccount("0.00");

        catchThrowableOfType(InsufficientFundsException.class,
                () -> service.transfer(from.getId(), to.getId(), new BigDecimal("10.00")));

        assertThat(transfers.findByAccountId(from.getId())).isEmpty();
        assertThat(transfers.findByAccountId(to.getId())).isEmpty();
    }

    /**
     * Verifies that an account's history holds its outgoing and incoming transfers, newest first, and no others.
     */
    @Test
    void listTransfersForAccountReturnsItsTransfersNewestFirst() {
        Account alice = storedAccount("100.00");
        Account bob = storedAccount("100.00");
        Account carol = storedAccount("100.00");
        Transfer outgoing = service.transfer(alice.getId(), bob.getId(), BigDecimal.ONE);
        clock.advance(Duration.ofMinutes(1));
        Transfer incoming = service.transfer(carol.getId(), alice.getId(), BigDecimal.TEN);
        service.transfer(bob.getId(), carol.getId(), BigDecimal.ONE);

        List<Transfer> history = service.listTransfersForAccount(alice.getId());

        assertThat(history).containsExactly(incoming, outgoing);
    }

    /**
     * Verifies that asking for the history of an account that does not exist fails with that account's id.
     */
    @Test
    void listTransfersForAccountFailsWhenAccountDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.listTransfersForAccount(unknownId));

        assertThat(ex.getAccountId()).isEqualTo(unknownId);
    }

    /**
     * Verifies that getting a transfer with an unknown id throws an exception.
     */
    @Test
    void getTransferThrowsForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        TransferNotFoundException ex = catchThrowableOfType(TransferNotFoundException.class,
                () -> service.getTransfer(unknownId));

        assertThat(ex).hasMessage("Transfer " + unknownId + " not found");
    }

    private Account storedAccount(String balance) {
        return accounts.add(new Account(UUID.randomUUID(), "alice", "Savings", new BigDecimal(balance)));
    }
}
