package io.github.anderslyngs.accountapi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;

/**
 * Provides the clock the application uses for timestamps. Code asks for a
 * {@link Clock} instead of calling {@code Instant.now()} directly, so unit
 * tests can pass a fixed clock and check exact times.
 */
@ApplicationScoped
public class ClockProducer {

    @Produces
    @ApplicationScoped
    public Clock clock() {
        return Clock.systemUTC();
    }
}
