package org.uitest.core.application;

import java.nio.file.Path;
import org.uitest.core.domain.TestDefinition;

@FunctionalInterface
public interface DefinitionLoader {
    /** Returns the complete validated definition or a classified failure for the selected file. */
    TestDefinition load(Path file) throws Failure;

    final class Failure extends Exception {
        private final ExecutionResult result;

        public Failure(ExecutionResult result, Throwable cause) {
            super("Definition loading failed", cause);
            if (result.outcome() != Outcome.INVALID_INPUT && result.outcome() != Outcome.TECHNICAL_ERROR) {
                throw new IllegalArgumentException("Expected an input or technical failure");
            }
            this.result = result;
        }

        public ExecutionResult result() {
            return result;
        }
    }
}
