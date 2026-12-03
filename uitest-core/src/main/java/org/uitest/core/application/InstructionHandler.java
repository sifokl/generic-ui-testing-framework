package org.uitest.core.application;

import org.uitest.core.domain.Instruction;

public interface InstructionHandler<T extends Instruction> {
    Class<T> key();

    Diagnostic handle(T instruction, BrowserSession session, DiagnosticContext context)
            throws BrowserSession.Failure, InterruptedException;
}
