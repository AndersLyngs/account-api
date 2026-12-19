package io.github.anderslyngs.accountapi.transfer;

import io.github.anderslyngs.accountapi.account.Account;
import io.github.anderslyngs.accountapi.account.AccountService;
import io.github.anderslyngs.accountapi.account.InsufficientFundsException;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs many transfers at the same time against the real database, to check
 * that row locking keeps balances correct.
 */
@QuarkusTest
class TransferConcurrencyTest {

    private static final int THREADS = 20;

    @Inject
    TransferService transferService;

    @Inject
    AccountService accountService;

    /**
     * Verifies that concurrent transfers never overdraw the source account, never lose money, and record only the transfers that succeeded.
     */
    @Test
    void concurrentTransfersNeverOverdrawTheSourceAccount() {
        UUID from = accountService.createAccount("alice", "Savings", new BigDecimal("100.00")).getId();
        UUID to = accountService.createAccount("bob", "Checking", BigDecimal.ZERO).getId();

        List<Object> outcomes = runConcurrently(i -> () -> transferService.transfer("alice", from, to, BigDecimal.TEN));

        assertThat(outcomes).filteredOn(Transfer.class::isInstance).hasSize(10);
        assertThat(outcomes).filteredOn(InsufficientFundsException.class::isInstance).hasSize(10);
        assertThat(balanceOf(from, "alice")).isZero();
        assertThat(balanceOf(to, "bob")).isEqualByComparingTo("100.00");
        assertThat(transferService.listTransfersForAccount(from, "alice")).hasSize(10);
    }

    /**
     * Verifies that concurrent transfers in opposite directions between two accounts all complete without deadlocking.
     */
    @Test
    void oppositeConcurrentTransfersDoNotDeadlock() {
        UUID first = accountService.createAccount("alice", "Savings", new BigDecimal("100.00")).getId();
        UUID second = accountService.createAccount("bob", "Checking", new BigDecimal("100.00")).getId();

        List<Object> outcomes = runConcurrently(i -> i % 2 == 0
                ? () -> transferService.transfer("alice", first, second, BigDecimal.ONE)
                : () -> transferService.transfer("bob", second, first, BigDecimal.ONE));

        assertThat(outcomes).allMatch(Transfer.class::isInstance);
        assertThat(balanceOf(first, "alice")).isEqualByComparingTo("100.00");
        assertThat(balanceOf(second, "bob")).isEqualByComparingTo("100.00");
    }

    private BigDecimal balanceOf(UUID accountId, String owner) {
        Account account = accountService.getAccount(accountId, owner);
        return account.getBalance();
    }

    /**
     * Starts {@link #THREADS} tasks at the same moment and waits for all of them.
     * Each outcome is the task's result, or the exception it threw.
     */
    private static List<Object> runConcurrently(IntFunction<Callable<?>> taskForIndex) {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(THREADS)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Callable<?> task = taskForIndex.apply(i);
                futures.add(executor.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<Object> outcomes = new ArrayList<>();
            for (Future<?> future : futures) {
                outcomes.add(outcomeOf(future));
            }
            return outcomes;
        }
    }

    private static Object outcomeOf(Future<?> future) {
        try {
            return future.get();
        } catch (ExecutionException e) {
            return e.getCause();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
