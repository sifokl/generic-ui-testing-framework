package org.uitest.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.application.Outcome;
import org.uitest.core.domain.EntityIdentity;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Set;

class DiagnosticRendererTest {
    @Test
    void displaysOnlyEscapedPublicMetadataAndProtectedDetails() {
        var id = new EntityIdentity("id", "name\n\u001b");
        var ctx =
                new DiagnosticContext(
                        true, id, id, id, null, null, 1, DiagnosticContext.Operation.ASSERT);
        var diagnostic =
                new Diagnostic(
                        Diagnostic.Reason.URL_DIFFERED,
                        ctx,
                        new Diagnostic.UrlDifference(
                                "http://localhost", "<non-http-url>", Set.of()),
                        null);
        for (var outcome : Outcome.values()) {
            var out = new ByteArrayOutputStream();
            var err = new ByteArrayOutputStream();
            var diagnostics =
                    switch (outcome) {
                        case PASSED -> List.<Diagnostic>of();
                        case ASSERTION_FAILED -> List.of(diagnostic);
                        case INVALID_INPUT ->
                                List.of(new Diagnostic(Diagnostic.Reason.INVALID_ARGUMENTS, ctx));
                        case TECHNICAL_ERROR ->
                                List.of(new Diagnostic(Diagnostic.Reason.INTERNAL_FAULT, ctx));
                    };
            assertEquals(
                    switch (outcome) {
                        case PASSED -> 0;
                        case ASSERTION_FAILED -> 1;
                        case INVALID_INPUT -> 2;
                        case TECHNICAL_ERROR -> 3;
                    },
                    DiagnosticRenderer.render(
                            new ExecutionResult(outcome, diagnostics),
                            new PrintStream(out),
                            new PrintStream(err)));
            assertEquals(outcome.name(), out.toString().strip());
            assertFalse(err.toString().contains("name\n"));
            assertFalse(err.toString().contains("\u001b"));
            if (outcome == Outcome.ASSERTION_FAILED) {
                assertTrue(err.toString().contains("<non-http-url>"));
                assertTrue(err.toString().contains("file=selected-file"));
            }
        }
    }
}
