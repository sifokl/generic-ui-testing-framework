package org.uitest.core.domain;

import java.util.List;
import java.util.Objects;

public record TestSuite(EntityIdentity identity, List<TestScenario> scenarios) {
    public TestSuite {
        Objects.requireNonNull(identity, "identity");
        scenarios = List.copyOf(scenarios);
        if (scenarios.size() != 1) {
            throw new IllegalArgumentException("Expected exactly one scenario");
        }
    }

    @Override
    public String toString() {
        return "TestSuite";
    }
}
