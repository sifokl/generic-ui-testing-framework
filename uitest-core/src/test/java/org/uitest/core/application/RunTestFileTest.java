package org.uitest.core.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.uitest.core.application.Diagnostic.Reason.COMMAND_FAILED;
import static org.uitest.core.application.Diagnostic.Reason.INVALID_DEFINITION;
import static org.uitest.core.application.Diagnostic.Reason.RELEASE_FAILED;
import static org.uitest.core.application.Diagnostic.Reason.URL_DIFFERED;
import static org.uitest.core.application.Diagnostic.Reason.WAIT_INTERRUPTED;

import org.junit.jupiter.api.Test;
import org.uitest.core.domain.DirectLocator;
import org.uitest.core.domain.DslVersion;
import org.uitest.core.domain.EntityIdentity;
import org.uitest.core.domain.HttpUrl;
import org.uitest.core.domain.Instruction;
import org.uitest.core.domain.LiteralText;
import org.uitest.core.domain.TestDefinition;
import org.uitest.core.domain.TestScenario;
import org.uitest.core.domain.TestStep;
import org.uitest.core.domain.TestSuite;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

class RunTestFileTest {
    final List<String> events = new ArrayList<>();
    final AtomicLong time = new AtomicLong();
    BoundedPolling clock = new BoundedPolling(time::get, time::addAndGet);
    boolean readFault, closeFault;
    String observed = "http://localhost/";
    static final HttpUrl URL = new HttpUrl("http://localhost");
    static final EntityIdentity ID = new EntityIdentity("id", "name");
    static final DirectLocator FIELD = new DirectLocator("field");
    static final Instruction.Assert ASSERT =
            new Instruction.Assert(
                    Instruction.AssertionType.URL, Instruction.ComparisonOperator.EQ, URL);
    static final DiagnosticContext SOURCE =
            new DiagnosticContext(true, null, null, null, null, null, null, null);

    BrowserSession open() {
        events.add("open");
        return new BrowserSession() {
            public void navigate(HttpUrl url) {
                events.add("navigate");
            }

            public void replaceText(DirectLocator locator, LiteralText value) {
                events.add("input");
            }

            public void click(DirectLocator locator) {
                events.add("click");
            }

            public String currentUrl() throws Failure {
                if (readFault) throw fault(COMMAND_FAILED);
                return observed;
            }

            public void close() throws Failure {
                assertFalse(Thread.currentThread().isInterrupted());
                events.add("close");
                if (closeFault) throw fault(RELEASE_FAILED);
            }
        };
    }

    BrowserSession.Failure fault(Diagnostic.Reason reason) {
        return new BrowserSession.Failure(
                new ExecutionResult(
                        Outcome.TECHNICAL_ERROR, List.of(new Diagnostic(reason, SOURCE))),
                null);
    }

    ExecutionResult run(Instruction... operations) {
        var step = new TestStep(ID, List.of(operations));
        var suite = new TestSuite(ID, List.of(new TestScenario(ID, List.of(step))));
        return new RunTestFile(
                        path -> new TestDefinition(DslVersion.V0_1, suite),
                        new ScenarioExecutor(this::open, clock))
                .run(Path.of("selected"));
    }

    @Test
    void invalidDefinitionNeverAcquires() {
        var invalid =
                new ExecutionResult(
                        Outcome.INVALID_INPUT, List.of(new Diagnostic(INVALID_DEFINITION, SOURCE)));
        var useCase =
                new RunTestFile(
                        path -> {
                            throw new DefinitionLoader.Failure(invalid, null);
                        },
                        new ScenarioExecutor(this::open, clock));
        assertEquals(invalid, useCase.run(Path.of("selected")));
        assertTrue(events.isEmpty());
    }

    @Test
    void operationsRunInOrderAndMismatchStopsTheScenario() {
        var result =
                run(
                        new Instruction.Navigate(URL),
                        new Instruction.Input(FIELD, new LiteralText("v")),
                        new Instruction.Click(FIELD),
                        ASSERT,
                        new Instruction.Click(FIELD));
        assertEquals(Outcome.ASSERTION_FAILED, result.outcome());
        assertEquals(List.of("open", "navigate", "input", "click", "close"), events);
        assertEquals(4, result.diagnostics().getFirst().context().instruction());
        assertEquals(5_000_000_000L, time.get());
    }

    @Test
    void exactUrlPassesImmediately() {
        observed = URL.value();
        assertEquals(Outcome.PASSED, run(ASSERT).outcome());
        assertEquals(0, time.get());
    }

    @Test
    void nonHttpObservationNeverPublishesItsRawValue() {
        observed = "about:private-sentinel";
        var result = run(ASSERT);
        assertEquals(Outcome.ASSERTION_FAILED, result.outcome());
        var difference = result.diagnostics().getFirst().urlDifference();
        assertEquals("<non-http-url>", difference.observed());
        assertFalse(result.toString().contains("private-sentinel"));
    }

    @Test
    void firstPrivateAuthorityReceivesFirstOpaqueLabel() {
        observed = "https://private.example/login";
        assertEquals(
                "https://<authority-1>/<path-1>",
                run(ASSERT).diagnostics().getFirst().urlDifference().observed());
    }

    @Test
    void firstNonemptyPathReceivesFirstOpaqueLabel() {
        observed = "http://localhost/private";
        assertEquals(
                "http://localhost/<path-1>",
                run(ASSERT).diagnostics().getFirst().urlDifference().observed());
    }

    @Test
    void cleanupOverridesMismatchAndPreservesSafeEvidence() {
        closeFault = true;
        var result = run(ASSERT);
        assertEquals(Outcome.TECHNICAL_ERROR, result.outcome());
        assertEquals(Outcome.ASSERTION_FAILED, result.diagnostics().getFirst().originalOutcome());
        assertEquals(URL_DIFFERED, result.diagnostics().getLast().reason());
    }

    @Test
    void readFaultRemainsPrimaryAfterCleanupFault() {
        readFault = closeFault = true;
        var result = run(ASSERT);
        assertEquals(
                List.of(COMMAND_FAILED, RELEASE_FAILED),
                result.diagnostics().stream().map(Diagnostic::reason).toList());
    }

    @Test
    void interruptionReleasesBeforeRestoringFlag() {
        clock =
                new BoundedPolling(
                        time::get,
                        n -> {
                            throw new InterruptedException();
                        });
        try {
            assertEquals(WAIT_INTERRUPTED, run(ASSERT).diagnostics().getFirst().reason());
            assertTrue(Thread.currentThread().isInterrupted());
            assertEquals(List.of("open", "close"), events);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void registriesRejectMissingAndDuplicateHandlers() {
        var handlers = InstructionHandlers.defaults(clock);
        assertThrows(IllegalStateException.class, () -> new InstructionHandlers(List.of()));
        var duplicate = new ArrayList<>(handlers);
        duplicate.add(handlers.getFirst());
        assertThrows(IllegalStateException.class, () -> new InstructionHandlers(duplicate));
    }
}
