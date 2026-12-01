package org.uitest.core.domain;

import java.util.Objects;

public sealed interface Instruction {
    enum AssertionType { URL }
    enum ComparisonOperator { EQ }

    record Navigate(HttpUrl url) implements Instruction {
        public Navigate {
            Objects.requireNonNull(url, "url");
        }

        @Override
        public String toString() {
            return "Navigate";
        }
    }

    record Input(DirectLocator locator, LiteralText value) implements Instruction {
        public Input {
            Objects.requireNonNull(locator, "locator");
            Objects.requireNonNull(value, "value");
        }

        @Override
        public String toString() {
            return "Input";
        }
    }

    record Click(DirectLocator locator) implements Instruction {
        public Click {
            Objects.requireNonNull(locator, "locator");
        }

        @Override
        public String toString() {
            return "Click";
        }
    }

    record Assert(AssertionType type, ComparisonOperator operator, HttpUrl expected) implements Instruction {
        public Assert {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(operator, "operator");
            Objects.requireNonNull(expected, "expected");
        }

        @Override
        public String toString() {
            return "Assert";
        }
    }
}
