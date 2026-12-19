package io.github.anderslyngs.accountapi.transfer;

import io.github.anderslyngs.accountapi.TestClock;
import io.github.anderslyngs.accountapi.account.Account;
import io.github.anderslyngs.accountapi.account.AccountNotFoundException;
import io.github.anderslyngs.accountapi.account.InMemoryAccountRepository;
import io.github.anderslyngs.accountapi.account.InsufficientFundsException;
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

        Transfer transfer = service.transfer("alice", from.getId(), to.getId(), new BigDecimal("200.00"));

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
                () -> service.transfer("alice", from.getId(), to.getId(), new BigDecimal("200.00")));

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
                () -> service.transfer("alice", unknownId, to.getId(), BigDecimal.ONE));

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
                () -> service.transfer("alice", from.getId(), unknownId, BigDecimal.ONE));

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
                () -> service.transfer("alice", account.getId(), account.getId(), BigDecimal.ONE));

        assertThat(ex).hasMessage("Cannot transfer from an account to itself");
    }

    /**
     * Verifies that a transfer of a non-positive amount is rejected and leaves both balances unchanged.
     */
    @Test
    void transferFailsWhenAmountIsNotPositive() {
        Account from = storedAccount("10.00");
        Account to = storedAccount("10.00");

        IllegalArgumentException ex = catchThrowableOfType(IllegalArgumentException.class,
                () -> service.transfer("alice", from.getId(), to.getId(), new BigDecimal("-5")));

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

        Transfer transfer = service.transfer("alice", from.getId(), to.getId(), new BigDecimal("20.00"));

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
                () -> service.transfer("alice", from.getId(), to.getId(), new BigDecimal("10.00")));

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
        Transfer outgoing = service.transfer("alice", alice.getId(), bob.getId(), BigDecimal.ONE);
        clock.advance(Duration.ofMinutes(1));
        Transfer incoming = service.transfer("alice", carol.getId(), alice.getId(), BigDecimal.TEN);
        service.transfer("alice", bob.getId(), carol.getId(), BigDecimal.ONE);

        List<Transfer> history = service.listTransfersForAccount(alice.getId(), "alice");

        assertThat(history).containsExactly(incoming, outgoing);
    }

    /**
     * Verifies that asking for the history of an account that does not exist fails with that account's id.
     */
    @Test
    void listTransfersForAccountFailsWhenAccountDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.listTransfersForAccount(unknownId, "alice"));

        assertThat(ex.getAccountId()).isEqualTo(unknownId);
    }

    /**
     * Verifies that getting a transfer with an unknown id throws an exception.
     */
    @Test
    void getTransferThrowsForUnknownId() {
        UUID unknownId = UUID.randomUUID();

        TransferNotFoundException ex = catchThrowableOfType(TransferNotFoundException.class,
                () -> service.getTransfer(unknownId, "alice"));

        assertThat(ex).hasMessage("Transfer " + unknownId + " not found");
    }

    /**
     * Verifies that a transfer from another user's account fails as if the account did not exist and moves no money.
     */
    @Test
    void transferFailsWhenSourceAccountBelongsToAnotherUser() {
        Account bobsAccount = storedAccount("bob", "50.00");
        Account alicesAccount = storedAccount("10.00");

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.transfer("alice", bobsAccount.getId(), alicesAccount.getId(), BigDecimal.ONE));

        assertThat(ex.getAccountId()).isEqualTo(bobsAccount.getId());
        assertThat(bobsAccount.getBalance()).isEqualByComparingTo("50.00");
        assertThat(alicesAccount.getBalance()).isEqualByComparingTo("10.00");
    }

    /**
     * Verifies that a transfer into another user's account is allowed.
     */
    @Test
    void transferAllowsTargetAccountOfAnotherUser() {
        Account alicesAccount = storedAccount("10.00");
        Account bobsAccount = storedAccount("bob", "0.00");

        service.transfer("alice", alicesAccount.getId(), bobsAccount.getId(), new BigDecimal("4.00"));

        assertThat(bobsAccount.getBalance()).isEqualByComparingTo("4.00");
    }

    /**
     * Verifies that the owner of the target account can see a transfer they received.
     */
    @Test
    void getTransferIsVisibleToRecipient() {
        Account alicesAccount = storedAccount("10.00");
        Account bobsAccount = storedAccount("bob", "0.00");
        Transfer sent = service.transfer("alice", alicesAccount.getId(), bobsAccount.getId(), BigDecimal.ONE);

        Transfer transfer = service.getTransfer(sent.getId(), "bob");

        assertThat(transfer).isSameAs(sent);
    }

    /**
     * Verifies that a user who owns neither account of a transfer cannot see it.
     */
    @Test
    void getTransferThrowsForUserNotInvolved() {
        Account savings = storedAccount("10.00");
        Account checking = storedAccount("0.00");
        Transfer sent = service.transfer("alice", savings.getId(), checking.getId(), BigDecimal.ONE);

        TransferNotFoundException ex = catchThrowableOfType(TransferNotFoundException.class,
                () -> service.getTransfer(sent.getId(), "bob"));

        assertThat(ex).hasMessage("Transfer " + sent.getId() + " not found");
    }

    /**
     * Verifies that asking for the history of another user's account fails as if the account did not exist.
     */
    @Test
    void listTransfersForAccountFailsForAnotherUsersAccount() {
        Account bobsAccount = storedAccount("bob", "10.00");

        AccountNotFoundException ex = catchThrowableOfType(AccountNotFoundException.class,
                () -> service.listTransfersForAccount(bobsAccount.getId(), "alice"));

        assertThat(ex.getAccountId()).isEqualTo(bobsAccount.getId());
    }

    private Account storedAccount(String balance) {
        return storedAccount("alice", balance);
    }

    private Account storedAccount(String owner, String balance) {
        return accounts.add(new Account(UUID.randomUUID(), owner, "Savings", new BigDecimal(balance)));
    }
}
