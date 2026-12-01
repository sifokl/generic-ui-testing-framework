package org.uitest.core.domain;

import java.util.Objects;

public record TestDefinition(DslVersion version, TestSuite suite) {
    public TestDefinition {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(suite, "suite");
    }

    @Override
    public String toString() {
        return "TestDefinition";
    }
}
