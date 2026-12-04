package org.uitest.core.application;

import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public record Diagnostic(Reason reason, DiagnosticContext context, UrlDifference urlDifference, Outcome originalOutcome) {
    public enum Category {
        USAGE(Outcome.INVALID_INPUT), FILE_INPUT(Outcome.INVALID_INPUT), YAML_SYNTAX(Outcome.INVALID_INPUT),
        DUPLICATE_KEY(Outcome.INVALID_INPUT), RESOURCE_LIMIT(Outcome.INVALID_INPUT), SCHEMA(Outcome.INVALID_INPUT),
        SEMANTIC(Outcome.INVALID_INPUT), URL_MISMATCH(Outcome.ASSERTION_FAILED),
        AMBIGUOUS_TARGET(Outcome.TECHNICAL_ERROR), TARGET_MISSING(Outcome.TECHNICAL_ERROR),
        TARGET_NOT_READY(Outcome.TECHNICAL_ERROR), NAVIGATION_TIMEOUT(Outcome.TECHNICAL_ERROR),
        BROWSER_STARTUP(Outcome.TECHNICAL_ERROR), SESSION_LOST(Outcome.TECHNICAL_ERROR),
        ACTION_OUTCOME_UNCERTAIN(Outcome.TECHNICAL_ERROR), CLEANUP_FAILED(Outcome.TECHNICAL_ERROR),
        INTERRUPTED(Outcome.TECHNICAL_ERROR), INTERNAL_ERROR(Outcome.TECHNICAL_ERROR),
        DRIVER_COMMAND_FAILED(Outcome.TECHNICAL_ERROR);

        private final Outcome outcome;

        Category(Outcome outcome) {
            this.outcome = outcome;
        }

        public Outcome outcome() {
            return outcome;
        }
    }

    /** A closed vocabulary prevents adapter or parser messages from becoming result data. */
    public enum Reason {
        INVALID_ARGUMENTS(Category.USAGE, "Expected one selected file"),
        FILE_UNAVAILABLE(Category.FILE_INPUT, "Cannot read the selected file"),
        MALFORMED_YAML(Category.YAML_SYNTAX, "Malformed YAML"),
        EXPLICIT_TAG(Category.YAML_SYNTAX, "Explicit YAML tags are unsupported"),
        REPEATED_KEY(Category.DUPLICATE_KEY, "Duplicate mapping key"),
        LIMIT_EXCEEDED(Category.RESOURCE_LIMIT, "Definition exceeds a resource limit"),
        BYTE_LIMIT(Category.RESOURCE_LIMIT, "File exceeds the byte limit"),
        CODE_POINT_LIMIT(Category.RESOURCE_LIMIT, "Document exceeds the code point limit"),
        DEPTH_LIMIT(Category.RESOURCE_LIMIT, "Collection nesting exceeds the depth limit"),
        NODE_LIMIT(Category.RESOURCE_LIMIT, "Document exceeds the node limit"),
        SCALAR_LIMIT(Category.RESOURCE_LIMIT, "Scalar exceeds the code point limit"),
        INVALID_STRUCTURE(Category.SCHEMA, "Definition violates the schema"),
        MISSING_FIELD(Category.SCHEMA, "Required field is missing"),
        UNEXPECTED_FIELD(Category.SCHEMA, "Unexpected field"),
        WRONG_FIELD_TYPE(Category.SCHEMA, "Field has the wrong type"),
        UNSUPPORTED_FIELD_VALUE(Category.SCHEMA, "Unsupported field value"),
        INVALID_DEFINITION(Category.SEMANTIC, "Invalid definition value"),
        BLANK_IDENTITY(Category.SEMANTIC, "Identity must not be blank"),
        DUPLICATE_ID(Category.SEMANTIC, "Duplicate ID within its parent"),
        BLANK_LOCATOR(Category.SEMANTIC, "Locator ID must not be blank"),
        INVALID_URL(Category.SEMANTIC, "Expected an absolute HTTP or HTTPS URL"),
        URL_DIFFERED(Category.URL_MISMATCH, "URL differed at deadline"),
        MULTIPLE_MATCHES(Category.AMBIGUOUS_TARGET, "Multiple elements match the locator"),
        NO_MATCH(Category.TARGET_MISSING, "No element matched before the deadline"),
        UNSUITABLE_TARGET(Category.TARGET_NOT_READY, "Element was not ready before the deadline"),
        LOAD_TIMED_OUT(Category.NAVIGATION_TIMEOUT, "Page load timed out"),
        STARTUP_FAILED(Category.BROWSER_STARTUP, "Browser startup failed"),
        SESSION_UNAVAILABLE(Category.SESSION_LOST, "Browser session lost"),
        CLEAR_UNCERTAIN(Category.ACTION_OUTCOME_UNCERTAIN, "Clear outcome uncertain"),
        TYPE_INCOMPLETE(Category.ACTION_OUTCOME_UNCERTAIN, "Text replacement incomplete"),
        CLICK_UNCERTAIN(Category.ACTION_OUTCOME_UNCERTAIN, "Click outcome uncertain"),
        RELEASE_FAILED(Category.CLEANUP_FAILED, "Resource release failed"),
        WAIT_INTERRUPTED(Category.INTERRUPTED, "Wait interrupted"),
        INTERNAL_FAULT(Category.INTERNAL_ERROR, "Internal runner error"),
        COMMAND_FAILED(Category.DRIVER_COMMAND_FAILED, "Browser command failed");

        private final Category category;
        private final String text;

        Reason(Category category, String text) {
            this.category = category;
            this.text = text;
        }

        public String text() {
            return text;
        }
    }

    public enum Component { SCHEME, AUTHORITY, PATH, QUERY, FRAGMENT, SPELLING }

    /** Carries projections produced by the assertion handler, never the URLs used for comparison. */
    public record UrlDifference(String expected, String observed, Set<Component> differingComponents) {
        private static final Pattern PUBLIC_URL = Pattern.compile(
                "https?://(?:(?:localhost|127\\.0\\.0\\.1|\\[::1\\])(?::([0-9]{1,5}))?|<authority-[12]>)(?:/<path-[12]>)?");

        public UrlDifference {
            if (!safeHttpDisplay(expected) || !(safeHttpDisplay(observed) || "<non-http-url>".equals(observed)
                    || "<unparseable-url>".equals(observed))) {
                throw new IllegalArgumentException("Expected protected URL displays");
            }
            differingComponents = Set.copyOf(differingComponents);
            if (expected.equals(observed) && differingComponents.isEmpty()) {
                throw new IllegalArgumentException("Coincident displays need a differing component");
            }
        }

        private static boolean safeHttpDisplay(String display) {
            var match = PUBLIC_URL.matcher(Objects.requireNonNull(display));
            if (!match.matches()) {
                return false;
            }
            if (match.group(1) == null) {
                return true;
            }
            int port = Integer.parseInt(match.group(1));
            return port >= 1 && port <= 65535;
        }
    }

    public Diagnostic {
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(context, "context");
        if ((reason.category == Category.URL_MISMATCH) != (urlDifference != null)) {
            throw new IllegalArgumentException("Only a URL mismatch carries URL difference details");
        }
        if (originalOutcome != null && reason.category != Category.CLEANUP_FAILED) {
            throw new IllegalArgumentException("Only a cleanup diagnostic carries an overridden outcome");
        }
    }

    public Diagnostic(Reason reason, DiagnosticContext context) {
        this(reason, context, null, null);
    }

    public Category category() {
        return reason.category;
    }
}
