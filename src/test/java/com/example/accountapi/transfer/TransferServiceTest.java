package com.example.accountapi.transfer;

import com.example.accountapi.account.Account;
import com.example.accountapi.account.AccountNotFoundException;
import com.example.accountapi.account.InMemoryAccountRepository;
import com.example.accountapi.account.InsufficientFundsException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class TransferServiceTest {

    private final InMemoryAccountRepository repository = new InMemoryAccountRepository();
    private final TransferService service = new TransferService(repository);

    /**
     * Verifies that a transfer moves the amount from the source account to the target account.
     */
    @Test
    void transferMovesFundsBetweenAccounts() {
        Account from = storedAccount("500.00");
        Account to = storedAccount("100.00");

        Transfer transfer = service.transfer(from.getId(), to.getId(), new BigDecimal("200.00"));

        assertThat(transfer).isEqualTo(new Transfer(from.getId(), to.getId(), new BigDecimal("200.00")));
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

    private Account storedAccount(String balance) {
        return repository.save(new Account(UUID.randomUUID(), "alice", "Savings", new BigDecimal(balance)));
    }
}
