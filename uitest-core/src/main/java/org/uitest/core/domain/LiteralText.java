package org.uitest.core.domain;

import java.util.Objects;

public record LiteralText(String value) {
    public LiteralText {
        Objects.requireNonNull(value, "value");
    }

    @Override
    public String toString() {
        return "LiteralText";
    }
}
