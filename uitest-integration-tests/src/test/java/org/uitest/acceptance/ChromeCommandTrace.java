package org.uitest.acceptance;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.regex.Pattern;

/** ChromeDriver's INFO command trace is enabled only for the synthetic packaged fixture. */
final class ChromeCommandTrace {
    private static final Pattern EVENT =
            Pattern.compile(
                    "^\\[(\\d+\\.\\d+)]\\[INFO]: \\[\\w+] (COMMAND|RESPONSE) "
                            + "(ClickElement|GetUrl)(?: (.*))?$");

    record Event(long millis, String kind, String command, String result) {
        boolean response(String name) {
            return kind.equals("RESPONSE") && command.equals(name);
        }

        boolean atPath(String path) {
            return result.endsWith(path + "\"");
        }
    }

    private final Path log;
    private final Path launcher;

    ChromeCommandTrace(Path directory) throws IOException {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        log = directory.resolve("driver.log");
        launcher = directory.resolve(windows ? "trace-driver.cmd" : "trace-driver");
        Files.writeString(
                launcher,
                windows
                        ? "@echo off\r\n"
                              + "setlocal DisableDelayedExpansion\r\n"
                              + "\"%UITEST_TRACE_DRIVER%\" %* \"--log-path=%UITEST_TRACE_LOG%\"\r\n"
                        : "#!/bin/sh\n"
                                + "exec \"$UITEST_TRACE_DRIVER\" \"$@\""
                                + " \"--log-path=$UITEST_TRACE_LOG\"\n");
        if (!windows) {
            Files.setPosixFilePermissions(launcher, PosixFilePermissions.fromString("rwx------"));
        }
    }

    void configure(ProcessBuilder runner) {
        var env = runner.environment();
        String driver = env.get("UITEST_CHROMEDRIVER");
        if (driver == null) throw new IllegalStateException("Provision UITEST_CHROMEDRIVER");
        env.put("UITEST_TRACE_DRIVER", driver);
        env.put("UITEST_TRACE_LOG", log.toString());
        env.put("UITEST_CHROMEDRIVER", launcher.toString());
    }

    boolean observedPendingRedirect() {
        return sawPendingSubmit(assertionReads());
    }

    void verifyAssertion(boolean mismatch, boolean delayed) {
        var observations = assertionReads();
        assertTrue(!observations.isEmpty(), "Expected an assertion read after the click response");
        long sampledMillis = observations.getLast().millis() - observations.getFirst().millis();
        if (mismatch) {
            // The final on-time read can precede the deadline by one poll plus command overhead.
            assertTrue(
                    sampledMillis >= 4750,
                    "Mismatch polling stopped early after " + sampledMillis + " ms");
        }
        if (delayed) {
            assertTrue(
                    sawPendingSubmit(observations),
                    "An assertion read should observe the pending submission before the"
                        + " destination");
            assertTrue(
                    observations.getLast().atPath("/me"),
                    "A subsequent assertion read should see the destination");
        }
        System.out.printf(
                "mismatch=%s delayed=%s URL reads=%d sampledMillis=%d%n",
                mismatch, delayed, observations.size(), sampledMillis);
    }

    private List<Event> assertionReads() {
        return events().stream()
                .dropWhile(event -> !event.response("ClickElement"))
                .skip(1)
                .filter(event -> event.response("GetUrl"))
                .toList();
    }

    private static boolean sawPendingSubmit(List<Event> observations) {
        return observations.stream()
                .takeWhile(event -> !event.atPath("/me"))
                .anyMatch(event -> event.atPath("/submit"));
    }

    private List<Event> events() {
        if (Files.notExists(log)) return List.of();
        try {
            return Files.readAllLines(log).stream()
                    .map(EVENT::matcher)
                    .filter(java.util.regex.Matcher::matches)
                    .map(
                            match ->
                                    new Event(
                                            new BigDecimal(match.group(1))
                                                    .movePointRight(3)
                                                    .longValue(),
                                            match.group(2),
                                            match.group(3),
                                            match.group(4) == null ? "" : match.group(4)))
                    .toList();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
