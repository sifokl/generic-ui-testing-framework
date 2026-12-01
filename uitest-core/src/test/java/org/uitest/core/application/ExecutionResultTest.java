package org.uitest.core.application;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.uitest.core.domain.EntityIdentity;

import static org.junit.jupiter.api.Assertions.*;
import static org.uitest.core.application.Diagnostic.*;
import static org.uitest.core.application.DiagnosticContext.*;

class ExecutionResultTest {
    private static final DiagnosticContext SOURCE = new DiagnosticContext(true, null, null, null,
            "/suite/scenarios/0", new SourcePosition(2, 5), null, null);

    @Test
    void terminalOutcomesAreClosedAndPassingHasNoFailure() {
        assertEquals(Set.of("PASSED", "ASSERTION_FAILED", "INVALID_INPUT", "TECHNICAL_ERROR"),
                Arrays.stream(Outcome.values()).map(Enum::name).collect(java.util.stream.Collectors.toSet()));
        assertEquals(List.of(), new ExecutionResult(Outcome.PASSED, List.of()).diagnostics());
        var diagnostic = new Diagnostic(Reason.INVALID_DEFINITION, SOURCE);
        assertThrows(IllegalArgumentException.class, () -> new ExecutionResult(Outcome.PASSED, List.of(diagnostic)));
        for (Outcome outcome : List.of(Outcome.TECHNICAL_ERROR, Outcome.ASSERTION_FAILED, Outcome.INVALID_INPUT)) {
            assertThrows(IllegalArgumentException.class, () -> new ExecutionResult(outcome, List.of()));
        }
        assertThrows(IllegalArgumentException.class, () -> new ExecutionResult(Outcome.TECHNICAL_ERROR, List.of(diagnostic)));
    }

    @Test
    void aFailureOwnsAnOrderedSnapshotOfPrimaryAndSecondaryEvidence() {
        var primary = new Diagnostic(Reason.RELEASE_FAILED, SOURCE, null, Outcome.INVALID_INPUT);
        var secondary = new Diagnostic(Reason.INVALID_DEFINITION, SOURCE);
        var diagnostics = new ArrayList<>(List.of(primary, secondary));
        var result = new ExecutionResult(Outcome.TECHNICAL_ERROR, diagnostics);
        diagnostics.clear();

        assertEquals(List.of(primary, secondary), result.diagnostics());
        assertEquals(Category.CLEANUP_FAILED, primary.category());
        assertEquals(Outcome.INVALID_INPUT, primary.originalOutcome());
        assertEquals(Reason.INVALID_DEFINITION, secondary.reason());
        assertThrows(UnsupportedOperationException.class, result.diagnostics()::clear);
    }

    @Test
    void nullResultsAndUnclassifiedDiagnosticsCannotEscape() {
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new ExecutionResult(null, List.of())),
                () -> assertThrows(NullPointerException.class, () -> new ExecutionResult(Outcome.PASSED, null)),
                () -> assertThrows(NullPointerException.class, () -> new ExecutionResult(Outcome.INVALID_INPUT,
                        Arrays.asList(new Diagnostic(Reason.INVALID_DEFINITION, SOURCE), null))),
                () -> assertThrows(NullPointerException.class, () -> new Diagnostic(null, SOURCE)),
                () -> assertThrows(NullPointerException.class, () -> new Diagnostic(Reason.RELEASE_FAILED, null)));
    }

    @Test
    void onlyApprovedMetadataAndKnownPositionsAreAvailableToTheRenderer() {
        var suite = new EntityIdentity("ID", "public\nname");
        var context = new DiagnosticContext(true, suite, null, null, "/suite/scenarios/0", null, 2, Operation.INPUT);
        assertTrue(context.selectedFile());
        assertEquals(suite, context.suite());
        assertEquals(2, context.instruction());
        assertEquals(Operation.INPUT, context.operation());
        assertEquals("/suite/scenarios/0", SOURCE.location());
        assertEquals(new SourcePosition(2, 5), SOURCE.position());
        assertNull(SOURCE.step());
        assertFalse(context.toString().contains("\n"));
        assertThrows(IllegalArgumentException.class, () -> new SourcePosition(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new SourcePosition(1, -1));
        assertThrows(IllegalArgumentException.class, () -> new DiagnosticContext(true, null, null, null, null, null, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new DiagnosticContext(true, null, null, null,
                "/suite/secret-key", null, null, null));
    }

    @Test
    void aMismatchOwnsOnlySafeDisplaysAndTheNamesOfDifferingComponents() {
        String display = "http://localhost:8080/<path-1>";
        var components = EnumSet.of(Component.QUERY);
        var difference = new UrlDifference(display, display, components);
        var diagnostic = new Diagnostic(Reason.URL_DIFFERED, SOURCE, difference, null);
        var result = new ExecutionResult(Outcome.ASSERTION_FAILED, List.of(diagnostic));
        components.clear();

        assertEquals(display, result.diagnostics().getFirst().urlDifference().expected());
        assertEquals(display, difference.observed());
        assertEquals(Set.of(Component.QUERY), difference.differingComponents());
        assertThrows(UnsupportedOperationException.class, difference.differingComponents()::clear);
        assertThrows(IllegalArgumentException.class, () -> new UrlDifference(display, display, Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostic(Reason.URL_DIFFERED, SOURCE));
        assertThrows(IllegalArgumentException.class, () -> new Diagnostic(Reason.RELEASE_FAILED, SOURCE, difference, null));
        assertDoesNotThrow(() -> new UrlDifference("https://<authority-1>/<path-1>", "<non-http-url>", Set.of()));
        assertDoesNotThrow(() -> new UrlDifference("https://[::1]:65535", "<unparseable-url>", Set.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://secret.example", "https://user@localhost", "https://localhost/secret",
            "http://127.0.0.1?secret", "http://localhost#secret", "http://localhost:65536", "about:secret"})
    void rawUrlDetailsCannotEnterAMismatchSnapshot(String unsafe) {
        assertThrows(IllegalArgumentException.class, () -> new UrlDifference(unsafe, "<non-http-url>", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new UrlDifference("http://localhost", unsafe, Set.of()));
    }

    @Test
    void loaderCanReportInputOrInternalFailureWithoutPublishingItsCause() {
        var cause = new IllegalArgumentException("secret-parser-input");
        var invalid = new ExecutionResult(Outcome.INVALID_INPUT, List.of(new Diagnostic(Reason.INVALID_DEFINITION, SOURCE)));
        DefinitionLoader loader = file -> { throw new DefinitionLoader.Failure(invalid, cause); };
        var failure = assertThrows(DefinitionLoader.Failure.class, () -> loader.load(java.nio.file.Path.of("input")));
        assertSame(invalid, failure.result());
        assertSame(cause, failure.getCause());
        assertFalse(failure.result().toString().contains("secret-parser-input"));
        var technical = new ExecutionResult(Outcome.TECHNICAL_ERROR, List.of(new Diagnostic(Reason.INTERNAL_FAULT, SOURCE)));
        assertDoesNotThrow(() -> new DefinitionLoader.Failure(technical, null));
        assertThrows(IllegalArgumentException.class, () -> new DefinitionLoader.Failure(
                new ExecutionResult(Outcome.PASSED, List.of()), cause));
    }

    @Test
    void browserAcquisitionAndReleaseFaultsCarryOnlyTechnicalResults() {
        var cause = new IllegalStateException("secret-driver-payload");
        var startup = new ExecutionResult(Outcome.TECHNICAL_ERROR, List.of(
                new Diagnostic(Reason.STARTUP_FAILED, SOURCE), new Diagnostic(Reason.RELEASE_FAILED, SOURCE)));
        BrowserSessionFactory factory = () -> { throw new BrowserSession.Failure(startup, cause); };
        var failure = assertThrows(BrowserSession.Failure.class, factory::open);
        assertSame(cause, failure.getCause());
        assertEquals(startup.diagnostics(), failure.result().diagnostics());
        assertFalse(failure.result().toString().contains("secret-driver-payload"));
        var invalid = new ExecutionResult(Outcome.INVALID_INPUT, List.of(new Diagnostic(Reason.INVALID_DEFINITION, SOURCE)));
        assertThrows(IllegalArgumentException.class, () -> new BrowserSession.Failure(invalid, null));
    }
}
