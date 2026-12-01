package org.uitest.core.application;

import java.util.List;
import java.util.Objects;

public record ExecutionResult(Outcome outcome, List<Diagnostic> diagnostics) {
    public ExecutionResult {
        Objects.requireNonNull(outcome, "outcome");
        diagnostics = List.copyOf(diagnostics);
        if (diagnostics.isEmpty() != (outcome == Outcome.PASSED)) {
            throw new IllegalArgumentException("Only a passing result has no diagnostics");
        }
        if (!diagnostics.isEmpty() && diagnostics.getFirst().category().outcome() != outcome) {
            throw new IllegalArgumentException("Primary diagnostic does not match the outcome");
        }
    }
}
