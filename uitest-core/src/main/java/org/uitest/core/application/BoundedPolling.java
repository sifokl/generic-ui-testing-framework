package org.uitest.core.application;

import java.time.Duration;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public final class BoundedPolling {
    public static final Duration READINESS = Duration.ofSeconds(10);
    public static final Duration ASSERTION = Duration.ofSeconds(5);

    public interface Pause {
        void sleep(long nanos) throws InterruptedException;
    }

    public interface Probe<T> {
        T read() throws BrowserSession.Failure;
    }

    /** One release window shared by the browser owner and application context of an invocation. */
    public static final class ReleaseBudget {
        private Long deadline;

        public synchronized long deadline() {
            if (deadline == null) deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
            return deadline;
        }
    }

    private final LongSupplier ticker;
    private final Pause pause;

    public BoundedPolling() {
        this(System::nanoTime, java.util.concurrent.TimeUnit.NANOSECONDS::sleep);
    }

    public BoundedPolling(LongSupplier ticker, Pause pause) {
        this.ticker = ticker;
        this.pause = pause;
    }

    public Deadline start(Duration duration) {
        return new Deadline(duration.toNanos());
    }

    public final class Deadline {
        private final long start = ticker.getAsLong();
        private final long budget;

        Deadline(long budget) {
            this.budget = budget;
        }

        public boolean canDispatch() {
            return ticker.getAsLong() - start < budget;
        }

        public void pauseBeforeRetry() throws InterruptedException {
            long remaining = budget - (ticker.getAsLong() - start);
            if (remaining > 0) pause.sleep(Math.min(100_000_000L, remaining));
        }

        public <T> T poll(Probe<T> probe, Predicate<T> ready)
                throws BrowserSession.Failure, InterruptedException {
            T last = null;
            while (ticker.getAsLong() - start <= budget) {
                if (Thread.interrupted()) throw new InterruptedException();
                T observation = probe.read();
                long remaining = budget - (ticker.getAsLong() - start);
                if (remaining < 0) break;
                last = observation;
                if (ready.test(last) || remaining == 0) break;
                pause.sleep(Math.min(100_000_000L, remaining));
            }
            return last;
        }
    }
}
