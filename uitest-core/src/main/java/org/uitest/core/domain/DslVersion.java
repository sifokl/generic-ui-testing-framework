package org.uitest.core.domain;

public enum DslVersion {
    V0_1;

    public String spelling() {
        return "0.1";
    }

    public static DslVersion parse(String value) {
        if (!V0_1.spelling().equals(value)) {
            throw new IllegalArgumentException("Unsupported DSL version");
        }
        return V0_1;
    }
}
