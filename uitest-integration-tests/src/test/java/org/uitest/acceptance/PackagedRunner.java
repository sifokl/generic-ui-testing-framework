package org.uitest.acceptance;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

final class PackagedRunner {
    record Result(int code, String stdout, String stderr, Path exec) {}

    private record ObservedProcess(
            long parentPid,
            String executable,
            Instant started,
            Instant firstSeen,
            Instant lastSeen) {
        static ObservedProcess capture(ProcessHandle handle, Instant now) {
            var info = handle.info();
            return new ObservedProcess(
                    handle.parent().map(ProcessHandle::pid).orElse(-1L),
                    info.command()
                            .map(
                                    command ->
                                            Path.of(command)
                                                    .getFileName()
                                                    .toString()
                                                    .replaceAll("[^A-Za-z0-9._-]", "_"))
                            .orElse("unknown"),
                    info.startInstant().orElse(null),
                    now,
                    now);
        }

        boolean isConsoleFor(long pid) {
            return parentPid == pid && executable.equalsIgnoreCase("conhost.exe");
        }

        ObservedProcess seenAt(Instant now) {
            return new ObservedProcess(parentPid, executable, started, firstSeen, now);
        }
    }

    static Result runWithoutBrowser(Path file) throws Exception {
        return run(file, null);
    }

    static Result run(Path file, ChromeCommandTrace trace) throws Exception {
        Path artifacts = Path.of("target/packaged").toAbsolutePath();
        Path directory =
                Files.createDirectories(Path.of("target/phase3/children").toAbsolutePath());
        Path exec = directory.resolve(UUID.randomUUID() + ".exec");
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        // Keep the Windows child attached to the existing pipes without creating a console host
        // whose lifetime is managed by the OS independently of the runner.
        Path java = Path.of(System.getProperty("java.home"), "bin", windows ? "javaw.exe" : "java");
        long start = System.nanoTime();
        var builder =
                new ProcessBuilder(
                        java.toString(),
                        "-Dlogging.config=file:private-sentinel.xml",
                        "-Dspring.main.web-application-type=servlet",
                        "-javaagent:"
                                + artifacts.resolve("agent.jar")
                                + "=destfile="
                                + exec
                                + ",dumponexit=true",
                        "-jar",
                        artifacts.resolve("runner.jar").toString(),
                        "run",
                        file.toAbsolutePath().toString());
        builder.directory(file.toAbsolutePath().getParent().toFile());
        if (trace == null) {
            builder.environment().remove("UITEST_CHROME_BINARY");
            builder.environment().remove("UITEST_CHROMEDRIVER");
        } else {
            trace.configure(builder);
        }
        var child = builder.start();
        var owned = new LinkedHashMap<ProcessHandle, ObservedProcess>();
        try (var readers = Executors.newVirtualThreadPerTaskExecutor()) {
            var out = readers.submit(() -> child.getInputStream().readAllBytes());
            var err = readers.submit(() -> child.getErrorStream().readAllBytes());
            try {
                while (!child.waitFor(100, TimeUnit.MILLISECONDS)) {
                    observe(child, owned);
                    assertTrue(
                            System.nanoTime() - start < Duration.ofSeconds(120).toNanos(),
                            "Packaged runner watchdog");
                }
                Instant runnerExited = Instant.now();
                var residuals =
                        owned.entrySet().stream()
                                .filter(entry -> entry.getKey().isAlive())
                                .map(
                                        entry ->
                                                "pid="
                                                        + entry.getKey().pid()
                                                        + " "
                                                        + entry.getValue()
                                                        + " currentStart="
                                                        + ProcessHandle.of(entry.getKey().pid())
                                                                .flatMap(
                                                                        handle ->
                                                                                handle.info()
                                                                                        .startInstant())
                                                                .orElse(null))
                                .toList();
                assertTrue(
                        residuals.isEmpty(),
                        () ->
                                "Residual owned processes after runner pid="
                                        + child.pid()
                                        + " exit="
                                        + child.exitValue()
                                        + " observedExit="
                                        + runnerExited
                                        + " checkedAt="
                                        + Instant.now()
                                        + " residuals="
                                        + residuals);
                if (windows) {
                    var consoles =
                            owned.values().stream()
                                    .filter(process -> process.isConsoleFor(child.pid()))
                                    .toList();
                    assertTrue(
                            consoles.isEmpty(),
                            () -> "Packaged Windows JVM allocated its own console: " + consoles);
                }
                return new Result(
                        child.exitValue(),
                        new String(out.get(5, TimeUnit.SECONDS), StandardCharsets.UTF_8),
                        new String(err.get(5, TimeUnit.SECONDS), StandardCharsets.UTF_8),
                        exec);
            } finally {
                observe(child, owned);
                owned.forEach(
                        (process, observation) -> {
                            // A descendant without a recorded creation time cannot be safely
                            // terminated by PID.
                            if (observation.started() != null
                                    && process.isAlive()
                                    && process.info()
                                            .startInstant()
                                            .filter(observation.started()::equals)
                                            .isPresent()) {
                                process.destroyForcibly();
                            }
                        });
                if (child.isAlive()) child.destroyForcibly();
            }
        }
    }

    private static void observe(Process child, Map<ProcessHandle, ObservedProcess> owned) {
        Instant now = Instant.now();
        child.descendants()
                .forEach(
                        handle ->
                                owned.compute(
                                        handle,
                                        (process, seen) ->
                                                seen == null
                                                        ? ObservedProcess.capture(process, now)
                                                        : seen.seenAt(now)));
    }
}
