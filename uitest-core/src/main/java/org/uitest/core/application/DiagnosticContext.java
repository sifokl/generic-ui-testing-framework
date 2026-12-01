package org.uitest.core.application;

import java.util.Set;
import java.util.regex.Pattern;
import org.uitest.core.domain.EntityIdentity;

/** Optional fields are null when unavailable. The selected-file flag never carries a filesystem path. */
public record DiagnosticContext(boolean selectedFile, EntityIdentity suite, EntityIdentity scenario, EntityIdentity step,
                                String location, SourcePosition position, Integer instruction, Operation operation) {
    private static final Set<String> FIELDS = Set.of("version", "suite", "id", "name", "scenarios", "steps",
            "instructions", "navigate", "input", "click", "assert", "url", "locator", "value", "type", "operator", "expected");
    private static final Pattern INDEX = Pattern.compile("0|[1-9][0-9]*");

    public DiagnosticContext {
        if (instruction != null && instruction < 1) {
            throw new IllegalArgumentException("Instruction positions start at one");
        }
        // JSON Pointer: the empty string identifies the root. Only known grammar keys and indices are public.
        if (location != null && !location.isEmpty()) {
            if (!location.startsWith("/")) {
                throw new IllegalArgumentException("Expected a structural pointer");
            }
            for (String token : location.substring(1).split("/", -1)) {
                if (!FIELDS.contains(token) && !INDEX.matcher(token).matches()) {
                    throw new IllegalArgumentException("Unexpected structural pointer token");
                }
            }
        }
    }

    public enum Operation { NAVIGATE, INPUT, CLICK, ASSERT }

    public record SourcePosition(int line, int column) {
        public SourcePosition {
            if (line < 1 || column < 1) {
                throw new IllegalArgumentException("Source positions start at one");
            }
        }
    }
}
