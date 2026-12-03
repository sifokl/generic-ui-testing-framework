package org.uitest.core.application;

import static org.uitest.core.application.Diagnostic.Reason.INTERNAL_FAULT;
import static org.uitest.core.application.Diagnostic.Reason.RELEASE_FAILED;
import static org.uitest.core.application.Diagnostic.Reason.WAIT_INTERRUPTED;

import org.uitest.core.domain.TestDefinition;

import java.util.ArrayList;
import java.util.List;

public final class ScenarioExecutor {
    private final BrowserSessionFactory factory;
    private final InstructionHandlers handlers;

    public ScenarioExecutor(BrowserSessionFactory factory, BoundedPolling clock) {
        this.factory = factory;
        handlers = new InstructionHandlers(InstructionHandlers.defaults(clock));
    }

    public ExecutionResult execute(TestDefinition definition) {
        var suite = definition.suite();
        var scenario = suite.scenarios().getFirst();
        var context =
                new DiagnosticContext(
                        true, suite.identity(), scenario.identity(), null, null, null, null, null);
        var evidence = new ArrayList<Diagnostic>();
        BrowserSession session = null;
        boolean interrupted = false;
        try {
            session = factory.open();
            execution:
            for (var step : scenario.steps()) {
                var cursor =
                        new ExecutionContext(
                                suite.identity(), scenario.identity(), step.identity());
                int number = 0;
                for (var instruction : step.instructions()) {
                    context = cursor.at(++number, instruction);
                    if (Thread.interrupted()) throw new InterruptedException();
                    var diagnostic = handlers.dispatch(instruction, session, context);
                    if (diagnostic != null) {
                        evidence.add(diagnostic);
                        break execution;
                    }
                }
            }
        } catch (BrowserSession.Failure failure) {
            for (var d : failure.result().diagnostics())
                evidence.add(
                        new Diagnostic(
                                d.reason(), context, d.urlDifference(), d.originalOutcome()));
        } catch (InterruptedException failure) {
            interrupted = true;
            evidence.add(new Diagnostic(WAIT_INTERRUPTED, context));
        } catch (RuntimeException failure) {
            evidence.add(new Diagnostic(INTERNAL_FAULT, context));
        } finally {
            interrupted |= Thread.interrupted();
            if (session != null) {
                try {
                    session.close();
                } catch (BrowserSession.Failure | RuntimeException failure) {
                    var previous = outcome(evidence);
                    if (previous == Outcome.TECHNICAL_ERROR)
                        evidence.add(new Diagnostic(RELEASE_FAILED, context));
                    else evidence.addFirst(new Diagnostic(RELEASE_FAILED, context, null, previous));
                }
            }
            if (interrupted) Thread.currentThread().interrupt();
        }
        return new ExecutionResult(outcome(evidence), evidence);
    }

    private static Outcome outcome(List<Diagnostic> evidence) {
        return evidence.isEmpty() ? Outcome.PASSED : evidence.getFirst().category().outcome();
    }
}
