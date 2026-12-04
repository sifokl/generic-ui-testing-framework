package org.uitest.acceptance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.Outcome;
import org.uitest.core.application.RunTestFile;
import org.uitest.core.application.ScenarioExecutor;
import org.uitest.yaml.YamlDefinitionLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

class InvalidInputIT {
    private static final String VALID =
            """
            version: "0.1"
            suite:
              id: public-suite
              name: Public suite
              scenarios:
                - id: public-scenario
                  name: Public scenario
                  steps:
                    - id: public-step
                      name: Public step
                      instructions:
                        - navigate: {url: "https://example.test"}
            """;

    record InvalidCase(
            String id, String yaml, String category, String location, boolean stepLabel) {}

    private static List<InvalidCase> cases() {
        return List.of(
                new InvalidCase(
                        "2.1-malformed", "suite: [private-token\n", "YAML_SYNTAX", null, false),
                new InvalidCase(
                        "2.1-missing-instructions",
                        VALID.substring(0, VALID.indexOf("          instructions:")),
                        "SCHEMA",
                        "/instructions",
                        true),
                new InvalidCase(
                        "2.1-wrong-type",
                        VALID.replace("\"https://example.test\"", "true"),
                        "SCHEMA",
                        "/navigate/url",
                        true),
                new InvalidCase(
                        "2.2-invalid-last",
                        VALID + "            - private-token: 'private-value'\n",
                        "SCHEMA",
                        "/instructions/1",
                        true),
                new InvalidCase(
                        "2.2-blank-locator",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "click: {locator: {id: '   '}}"),
                        "SEMANTIC",
                        "/click/locator/id",
                        true),
                new InvalidCase(
                        "2.2-competing",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "{navigate: {url: 'https://example.test'}, click: {locator: {id:"
                                        + " button}}}"),
                        "SCHEMA",
                        "/instructions/0",
                        true),
                new InvalidCase(
                        "2.2-duplicate",
                        VALID.replace(
                                "  name: Public suite",
                                "  'id': private-token\n  name: Public suite"),
                        "DUPLICATE_KEY",
                        "/suite/id",
                        false),
                new InvalidCase(
                        "2.3-version",
                        VALID.replace("\"0.1\"", "'0.2'"),
                        "SCHEMA",
                        "/version",
                        false),
                new InvalidCase(
                        "2.3-cardinality",
                        VALID.substring(0, VALID.indexOf("  scenarios:")) + "  scenarios: []\n",
                        "SCHEMA",
                        "/scenarios",
                        false),
                new InvalidCase(
                        "2.4-identity",
                        VALID.replace("public-step", "'   '"),
                        "SEMANTIC",
                        "/steps/0/id",
                        false),
                new InvalidCase(
                        "2.4-assertion",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "assert: {type: URL, operator: private-token, expected:"
                                        + " 'https://example.test'}"),
                        "SCHEMA",
                        "/assert/operator",
                        true),
                new InvalidCase(
                        "2.5-tag",
                        VALID.replace("\"https://example.test\"", "!private-token 'private-value'"),
                        "YAML_SYNTAX",
                        "/navigate/url",
                        true),
                unicodeFailure("unicode-overflow", "\\UFFFFFFFF"),
                unicodeFailure("unicode-high-surrogate", "\\uD800"),
                unicodeFailure("unicode-low-surrogate", "\\uDC00"),
                new InvalidCase(
                        "unicode-control",
                        "# 😀private-value" + (char) 1 + "\n" + VALID,
                        "YAML_SYNTAX",
                        null,
                        false));
    }

    private static InvalidCase unicodeFailure(String id, String escape) {
        return new InvalidCase(
                id,
                VALID.replace(
                        "navigate: {url: \"https://example.test\"}",
                        "input: {locator: {id: user}, value: \"" + escape + "\"}"),
                "YAML_SYNTAX",
                null,
                true);
    }

    @Test
    void everyInvalidCaseStopsBeforeAnyBrowserFactoryRequest(@TempDir Path temp) throws Exception {
        var attempts = new AtomicInteger();
        var useCase =
                new RunTestFile(
                        new YamlDefinitionLoader(),
                        new ScenarioExecutor(
                                () -> {
                                    attempts.incrementAndGet();
                                    throw new AssertionError(
                                            "Invalid input must never reach browser acquisition");
                                },
                                new BoundedPolling()));
        for (var test : cases()) {
            var file = Files.writeString(temp.resolve("private-token-" + test.id()), test.yaml());
            var result = useCase.run(file);
            assertEquals(Outcome.INVALID_INPUT, result.outcome(), test.id());
            assertEquals(
                    test.category(), result.diagnostics().getFirst().category().name(), test.id());
            assertEquals(0, attempts.get(), test.id());
        }
        System.out.printf(
                "User Story 2: %d invalid definitions, %d factory attempts, 0 instructions%n",
                cases().size(), attempts.get());
    }

    @Test
    void classifiedJarRejectsInvalidInputWithSafeOutputAndCoverage(@TempDir Path temp)
            throws Exception {
        var evidence = new java.util.HashSet<Path>();
        for (var test : cases()) {
            if (!test.id().startsWith("unicode-")
                    && !List.of(
                                    "2.1-malformed",
                                    "2.2-invalid-last",
                                    "2.3-version",
                                    "2.4-identity",
                                    "2.5-tag")
                            .contains(test.id())) continue;
            Path file = Files.writeString(temp.resolve("private-token-" + test.id()), test.yaml());
            var result = PackagedRunner.runWithoutBrowser(file);
            verifyExit(result, test.category());
            assertTrue(
                    result.stderr().matches("(?s).* line=[1-9]\\d* column=[1-9]\\d*.*"),
                    result.stderr());
            if (test.location() != null)
                assertTrue(result.stderr().contains(test.location()), result.stderr());
            assertEquals(
                    test.stepLabel(),
                    result.stderr().contains("step=\"public-step / Public step\""),
                    result.stderr());
            if (test.id().equals("2.4-identity"))
                assertTrue(
                        result.stderr().contains("scenario=\"public-scenario / Public scenario\""),
                        result.stderr());
            if (test.id().equals("2.5-tag"))
                assertTrue(
                        result.stderr().contains("Explicit YAML tags are unsupported"),
                        result.stderr());
            if (test.id().startsWith("unicode-"))
                assertTrue(result.stderr().contains("reason=\"Malformed YAML\""), result.stderr());
            if (test.id().equals("unicode-control"))
                assertTrue(result.stderr().contains(" line=1 column=17 "), result.stderr());
            assertTrue(evidence.add(result.exec()));
        }
        var missing = PackagedRunner.runWithoutBrowser(temp.resolve("private-token-missing"));
        verifyExit(missing, "FILE_INPUT");
        assertTrue(evidence.add(missing.exec()));
        for (Path exec : evidence) assertTrue(Files.size(exec) > 0);
    }

    private static void verifyExit(PackagedRunner.Result result, String category) {
        assertEquals(2, result.code(), result.stderr());
        assertEquals("INVALID_INPUT", result.stdout().strip());
        assertTrue(
                result.stderr().contains("category=" + category + " file=selected-file"),
                result.stderr());
        for (String secret :
                List.of(
                        "private-token",
                        "private-value",
                        "example.test",
                        "Exception",
                        "FFFFFFFF",
                        "\\uD800",
                        "\\uDC00")) {
            assertFalse(result.stderr().contains(secret));
            assertFalse(result.stdout().contains(secret));
        }
    }
}
