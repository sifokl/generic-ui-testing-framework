package org.uitest.acceptance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.uitest.fixture.LoginFixture;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

class LoginPackagedIT {
    @Test
    void packagedExamplePassesMismatchesAndObservesDelayedRedirect(@TempDir Path temp)
            throws Exception {
        String example = Files.readString(Path.of("../examples/login.yaml"));
        var evidence = new HashSet<Path>();
        for (String mode : java.util.List.of("pass", "mismatch", "delayed", "sentinel")) {
            Path work = Files.createDirectory(temp.resolve(mode));
            Files.writeString(
                    work.resolve("application.properties"),
                    "spring.config.import=file:private-sentinel.properties\n");
            var trace = new ChromeCommandTrace(work);
            boolean delayed = mode.equals("delayed");
            try (var fixture =
                    new LoginFixture(0, delayed ? trace::observedPendingRedirect : null)) {
                String yaml = example.replace("http://localhost:8080", fixture.origin());
                boolean mismatch = mode.equals("mismatch") || mode.equals("sentinel");
                if (mismatch) yaml = yaml.replace("/me\"", "/other\"");
                if (mode.equals("sentinel"))
                    yaml =
                            yaml.replace(
                                            "Verify successful authentication",
                                            "'Verify \"authentication\"'")
                                    + "            - navigate:\n                url: \""
                                    + fixture.origin()
                                    + "/forbidden\"\n";
                Path file = Files.writeString(work.resolve(mode + ".yaml"), yaml);
                var result = PackagedRunner.run(file, trace);
                assertFalse(result.stdout().contains("private-sentinel"));
                assertFalse(result.stderr().contains("private-sentinel"));
                assertEquals(mismatch ? 1 : 0, result.code(), result.stderr());
                assertEquals(mismatch ? "ASSERTION_FAILED" : "PASSED", result.stdout().strip());
                if (mismatch) {
                    for (String field :
                            java.util.List.of(
                                    "URL_MISMATCH",
                                    "expected=",
                                    "observed=",
                                    "/<path-1>",
                                    "/<path-2>",
                                    "authentication / Authentication tests",
                                    "login-success / Successful login",
                                    "instruction=1",
                                    mode.equals("sentinel")
                                            ? "verify-login / Verify \\\"authentication\\\""
                                            : "verify-login / Verify successful authentication"))
                        assertTrue(result.stderr().contains(field), field);
                } else assertEquals("", result.stderr());
                trace.verifyAssertion(mismatch, delayed);
                assertEquals(1, fixture.submissions());
                assertEquals(0, fixture.forbiddenVisits());
                assertTrue(fixture.destinationReached());
                assertTrue(evidence.add(result.exec()));
                byte[] data = Files.readAllBytes(result.exec());
                assertArrayEquals(
                        new byte[] {1, (byte) 0xc0, (byte) 0xc0}, java.util.Arrays.copyOf(data, 3));
                String classes = new String(data, java.nio.charset.StandardCharsets.ISO_8859_1);
                assertTrue(classes.contains("org/uitest/core/application/RunTestFile"));
                assertTrue(classes.contains("org/uitest/selenium/ChromeBrowserSession"));
            }
        }
    }
}
