package org.uitest.core.domain;

import java.util.Objects;

public record EntityIdentity(String id, String name) {
    public EntityIdentity {
        requireNonBlank(id);
        requireNonBlank(name);
    }

    static void requireNonBlank(String value) {
        if (Objects.requireNonNull(value).isBlank()) {
            throw new IllegalArgumentException("Expected a nonblank string");
        }
    }

    @Override
    public String toString() {
        return "EntityIdentity";
    }
}
