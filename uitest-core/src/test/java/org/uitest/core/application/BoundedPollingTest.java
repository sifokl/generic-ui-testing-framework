package org.uitest.core.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

class BoundedPollingTest {
    @Test
    void browserAndContextShareOneFifteenSecondDeadline() {
        var budget = new BoundedPolling.ReleaseBudget();
        long start = System.nanoTime();
        long first = budget.deadline();
        long after = System.nanoTime();
        long duration = Duration.ofSeconds(15).toNanos();
        assertTrue(first - start >= duration && first - after <= duration);
        assertEquals(first, budget.deadline());
    }

    @Test
    void finalObservationAtDeadlineCountsButLateEqualityDoesNot() throws Exception {
        AtomicLong time = new AtomicLong();
        var clock = new BoundedPolling(time::get, time::addAndGet);
        var deadline = clock.start(Duration.ofMillis(250));
        assertEquals(250_000_000L, deadline.poll(time::get, n -> n == 250_000_000L));
        var late = clock.start(Duration.ofSeconds(5));
        assertEquals(
                250_000_000L,
                late.poll(
                        () ->
                                time.get() == 250_000_000L
                                        ? time.get()
                                        : time.addAndGet(5_000_000_000L),
                        n -> n > 250_000_000L));
        assertFalse(late.canDispatch());
    }

    @Test
    void readinessExpiresAfterTenSecondsInHundredMillisecondIntervals() throws Exception {
        AtomicLong time = new AtomicLong();
        var deadline =
                new BoundedPolling(
                                time::get,
                                nanos -> {
                                    assertEquals(100_000_000L, nanos);
                                    time.addAndGet(nanos);
                                })
                        .start(BoundedPolling.READINESS);
        assertEquals(false, deadline.poll(() -> false, Boolean::booleanValue));
        assertEquals(10_000_000_000L, time.get());
        assertFalse(deadline.canDispatch());
    }
}
