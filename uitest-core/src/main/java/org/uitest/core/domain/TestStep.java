package org.uitest.core.domain;

import java.util.List;
import java.util.Objects;

public record TestStep(EntityIdentity identity, List<Instruction> instructions) {
    public TestStep {
        Objects.requireNonNull(identity, "identity");
        instructions = List.copyOf(instructions);
        if (instructions.isEmpty()) {
            throw new IllegalArgumentException("Expected at least one instruction");
        }
    }

    @Override
    public String toString() {
        return "TestStep";
    }
}
