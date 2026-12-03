package org.uitest.core.application;

import org.uitest.core.domain.EntityIdentity;
import org.uitest.core.domain.Instruction;

import java.util.Locale;

record ExecutionContext(EntityIdentity suite, EntityIdentity scenario, EntityIdentity step) {
    DiagnosticContext at(int number, Instruction instruction) {
        var operation =
                DiagnosticContext.Operation.valueOf(
                        instruction.getClass().getSimpleName().toUpperCase(Locale.ROOT));
        return new DiagnosticContext(true, suite, scenario, step, null, null, number, operation);
    }
}
