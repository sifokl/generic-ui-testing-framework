package org.uitest.core.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record TestScenario(EntityIdentity identity, List<TestStep> steps) {
    public TestScenario {
        Objects.requireNonNull(identity, "identity");
        steps = List.copyOf(steps);
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("Expected at least one step");
        }
        var ids = new HashSet<String>();
        for (TestStep step : steps) {
            if (!ids.add(step.identity().id())) {
                throw new IllegalArgumentException("Duplicate step ID");
            }
        }
    }

    @Override
    public String toString() {
        return "TestScenario";
    }
}
