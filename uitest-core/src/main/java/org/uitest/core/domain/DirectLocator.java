package org.uitest.core.domain;

public record DirectLocator(String id) {
    public DirectLocator {
        EntityIdentity.requireNonBlank(id);
    }

    @Override
    public String toString() {
        return "DirectLocator";
    }
}
