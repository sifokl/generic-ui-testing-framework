package org.uitest.selenium;

import static org.uitest.core.application.Diagnostic.Reason.RELEASE_FAILED;
import static org.uitest.core.application.Diagnostic.Reason.STARTUP_FAILED;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.BrowserSession;
import org.uitest.core.application.BrowserSessionFactory;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

public final class ChromeBrowserSessionFactory implements BrowserSessionFactory {
    private final Path browser;
    private final Path executable;
    private final Path temp;
    private final java.util.function.Consumer<RemoteWebDriver> initialize;
    private final java.util.function.Supplier<BoundedPolling.ReleaseBudget> budgets;

    public ChromeBrowserSessionFactory(Path browser, Path driver, Path temp) {
        this(browser, driver, temp, ChromeBrowserSessionFactory::configure);
    }

    ChromeBrowserSessionFactory(
            Path browser,
            Path driver,
            Path temp,
            java.util.function.Consumer<RemoteWebDriver> initialized) {
        this(browser, driver, temp, initialized, BoundedPolling.ReleaseBudget::new);
    }

    public ChromeBrowserSessionFactory(
            Path browser, Path driver, Path temp, BoundedPolling.ReleaseBudget budget) {
        this(browser, driver, temp, ChromeBrowserSessionFactory::configure, () -> budget);
    }

    private ChromeBrowserSessionFactory(
            Path browser,
            Path driver,
            Path temp,
            java.util.function.Consumer<RemoteWebDriver> initialized,
            java.util.function.Supplier<BoundedPolling.ReleaseBudget> budgets) {
        this.browser = browser;
        this.executable = driver;
        this.temp = temp;
        this.initialize = initialized;
        this.budgets = budgets;
    }

    static void configure(RemoteWebDriver driver) {
        driver.manage()
                .timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(Duration.ofSeconds(30));
    }

    public BrowserSession open() throws BrowserSession.Failure {
        long end = System.nanoTime() + Duration.ofSeconds(60).toNanos();
        var owned = new Resources(budgets.get());
        boolean interrupted = false;
        try {
            if (browser == null
                    || executable == null
                    || !Files.isExecutable(browser)
                    || !Files.isExecutable(executable))
                throw new IOException("Browser prerequisites unavailable");
            owned.profile = Files.createTempDirectory(temp, "uitest-");
            owned.service =
                    new ProcessBuilder(executable.toString(), "--port=0")
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start();
            Runtime.getRuntime().addShutdownHook(owned.hook);
            int port = bounded(owned::listeningPort, end);
            ChromeOptions options =
                    new ChromeOptions()
                            .setBinary(browser.toFile())
                            .addArguments("--headless", "--user-data-dir=" + owned.profile);
            options.setPageLoadStrategy(PageLoadStrategy.NORMAL);
            URL endpoint = URI.create("http://127.0.0.1:" + port).toURL();
            var driver = bounded(() -> SeleniumTransport.connect(endpoint, options), end);
            owned.driver = driver;
            owned.capture();
            bounded(
                    () -> {
                        initialize.accept(driver);
                        return null;
                    },
                    end);
            return new ChromeBrowserSession(driver, new BoundedPolling(), owned::close);
        } catch (Exception failure) {
            interrupted = failure instanceof InterruptedException;
            var startup = ChromeBrowserSession.fault(STARTUP_FAILED, failure);
            try {
                owned.close();
            } catch (BrowserSession.Failure cleanup) {
                var diagnostics = new ArrayList<>(startup.result().diagnostics());
                diagnostics.addAll(cleanup.result().diagnostics());
                throw new BrowserSession.Failure(
                        new ExecutionResult(Outcome.TECHNICAL_ERROR, diagnostics), failure);
            }
            throw startup;
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }

    private static <T> T bounded(Callable<T> work, long deadline) throws Exception {
        var task = new FutureTask<>(work);
        Thread.startVirtualThread(task);
        try {
            return task.get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } finally {
            task.cancel(true);
        }
    }

    private static final class Resources {
        Path profile;
        Process service;
        RemoteWebDriver driver;
        final BoundedPolling.ReleaseBudget budget;

        Resources(BoundedPolling.ReleaseBudget budget) {
            this.budget = budget;
        }

        final Set<ProcessHandle> processes = new HashSet<>();
        final Thread hook =
                new Thread(
                        () -> {
                            try {
                                close();
                            } catch (BrowserSession.Failure ignored) {
                            }
                        });
        boolean closed;

        int listeningPort() throws IOException {
            var ready =
                    java.util.regex.Pattern.compile(
                            "ChromeDriver was started successfully on port ([0-9]{1,5})\\.");
            var output = service.inputReader();
            for (String line; (line = output.readLine()) != null; ) {
                var match = ready.matcher(line);
                if (match.matches()) {
                    // Keep the private service pipe drained throughout the session.
                    Thread.startVirtualThread(
                            () -> {
                                try (output) {
                                    output.transferTo(java.io.Writer.nullWriter());
                                } catch (IOException stopped) {
                                    /* The owned service has closed its output. */
                                }
                            });
                    return Integer.parseInt(match.group(1));
                }
            }
            throw new IOException("Driver stopped during startup");
        }

        void capture() {
            if (service != null) {
                processes.add(service.toHandle());
                service.descendants().forEach(processes::add);
            }
        }

        synchronized void close() throws BrowserSession.Failure {
            if (closed) return;
            closed = true;
            long deadline = budget.deadline();
            boolean failed = false;
            boolean interrupted = Thread.interrupted();
            capture();
            if (driver != null) {
                try {
                    bounded(
                            () -> {
                                driver.quit();
                                return null;
                            },
                            Math.min(
                                    deadline, System.nanoTime() + Duration.ofSeconds(5).toNanos()));
                } catch (Exception error) {
                    failed = true;
                    interrupted |= error instanceof InterruptedException;
                }
            }
            capture();
            for (var process : processes) {
                try {
                    if (process.isAlive()) process.destroyForcibly();
                } catch (RuntimeException failure) {
                    failed = true;
                }
            }
            try {
                for (var process : processes)
                    if (process.isAlive())
                        process.onExit()
                                .get(
                                        Math.max(0, deadline - System.nanoTime()),
                                        TimeUnit.NANOSECONDS);
                if (profile != null) {
                    bounded(
                            () -> {
                                try (var files = Files.walk(profile)) {
                                    for (var path :
                                            files.sorted(Comparator.reverseOrder()).toList())
                                        Files.deleteIfExists(path);
                                }
                                return null;
                            },
                            deadline);
                }
            } catch (Exception error) {
                failed = true;
                interrupted |= error instanceof InterruptedException;
            }
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException shuttingDown) {
            }
            if (interrupted) Thread.currentThread().interrupt();
            if (failed) throw ChromeBrowserSession.fault(RELEASE_FAILED, null);
        }
    }
}
