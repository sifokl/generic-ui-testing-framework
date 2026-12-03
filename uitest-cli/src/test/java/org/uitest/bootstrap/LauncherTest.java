package org.uitest.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

class LauncherTest {
    @Test
    void invalidUsageBootstrapsWithoutAFileOrBrowserAndHidesArguments() {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        int code =
                Launcher.run(
                        new String[] {"secret-argument"},
                        new PrintStream(out),
                        new PrintStream(err));
        assertEquals(2, code);
        assertEquals("INVALID_INPUT", out.toString().strip());
        assertFalse(err.toString().contains("secret-argument"));
        assertTrue(err.toString().contains("USAGE"));
    }

    @Test
    void failedContextCloseRetainsTheOriginalOutcome() {
        var original =
                new org.uitest.core.application.ExecutionResult(
                        org.uitest.core.application.Outcome.PASSED, java.util.List.of());
        var failure =
                Launcher.close(
                        original,
                        () -> {
                            throw new IllegalStateException("private-cause");
                        });
        assertEquals(org.uitest.core.application.Outcome.TECHNICAL_ERROR, failure.outcome());
        assertEquals(original.outcome(), failure.diagnostics().getFirst().originalOutcome());
        assertFalse(failure.toString().contains("private-cause"));
    }
}
