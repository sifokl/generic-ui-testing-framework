package org.uitest.yaml;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.uitest.core.application.Diagnostic.Reason.BLANK_IDENTITY;
import static org.uitest.core.application.Diagnostic.Reason.BYTE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.CODE_POINT_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.DEPTH_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.EXPLICIT_TAG;
import static org.uitest.core.application.Diagnostic.Reason.FILE_UNAVAILABLE;
import static org.uitest.core.application.Diagnostic.Reason.INTERNAL_FAULT;
import static org.uitest.core.application.Diagnostic.Reason.MALFORMED_YAML;
import static org.uitest.core.application.Diagnostic.Reason.MISSING_FIELD;
import static org.uitest.core.application.Diagnostic.Reason.NODE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.REPEATED_KEY;
import static org.uitest.core.application.Diagnostic.Reason.SCALAR_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.UNEXPECTED_FIELD;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.uitest.core.application.BoundedPolling;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext.SourcePosition;
import org.uitest.core.application.Outcome;
import org.uitest.core.application.RunTestFile;
import org.uitest.core.application.ScenarioExecutor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

class InvalidDefinitionTest {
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
    private static final String STEP = "/suite/scenarios/0/steps/0";
    private static final String INSTRUCTION = STEP + "/instructions/0";
    private static final int LIMIT = 1_048_576;
    @TempDir Path temp;

    static Stream<Arguments> invalidDocuments() {
        return Stream.of(
                Arguments.of("syntax", VALID.replace("{url:", "[{url:"), MALFORMED_YAML),
                Arguments.of("no document", "# private-token\n", MALFORMED_YAML),
                Arguments.of("second document", VALID + "---\n{}", MALFORMED_YAML),
                Arguments.of(
                        "anchor", VALID.replace("suite:", "suite: &private-token"), MALFORMED_YAML),
                Arguments.of("alias", VALID.replace("\"0.1\"", "*private-token"), MALFORMED_YAML),
                Arguments.of(
                        "merge",
                        VALID.replace("suite:", "suite:\n  <<: {id: private-token}"),
                        MALFORMED_YAML),
                Arguments.of(
                        "mixed keys",
                        VALID.replace("suite:", "suite:\n  42: private-token"),
                        MALFORMED_YAML),
                Arguments.of("complex key", VALID + "? [private-token]\n: value\n", MALFORMED_YAML),
                Arguments.of(
                        "decoded duplicate",
                        VALID.replace(
                                "  name: Public suite",
                                "  'id': private-token\n  name: Public suite"),
                        REPEATED_KEY),
                Arguments.of("schema selection", VALID + "$schema: file:///private-token\n", null),
                Arguments.of(
                        "external reference",
                        VALID + "$ref: https://example.test/private-token\n",
                        null),
                Arguments.of("include", VALID + "include: private-token\n", null),
                Arguments.of("shell key", VALID.replace("navigate:", "shell:"), null),
                Arguments.of("javascript key", VALID.replace("navigate:", "javascript:"), null),
                Arguments.of(
                        "embedded object reference",
                        VALID.replace("\"https://example.test\"", "{\u0024ref: private-token}"),
                        null),
                Arguments.of("missing version", VALID.substring(VALID.indexOf("suite:")), null),
                Arguments.of("numeric version", VALID.replace("\"0.1\"", "0.1"), null),
                Arguments.of("unsupported version", VALID.replace("\"0.1\"", "'0.2'"), null),
                Arguments.of(
                        "no scenarios",
                        VALID.substring(0, VALID.indexOf("  scenarios:")) + "  scenarios: []\n",
                        null),
                Arguments.of(
                        "two scenarios",
                        VALID + VALID.substring(VALID.indexOf("    - id: public-scenario")),
                        null),
                Arguments.of(
                        "no instructions",
                        VALID.substring(0, VALID.indexOf("          instructions:"))
                                + "          instructions: []\n",
                        null),
                Arguments.of(
                        "missing instructions",
                        VALID.substring(0, VALID.indexOf("          instructions:")),
                        null),
                Arguments.of(
                        "boolean URL", VALID.replace("\"https://example.test\"", "true"), null),
                Arguments.of(
                        "missing operand",
                        VALID.replace("{url: \"https://example.test\"}", "{}"),
                        null),
                Arguments.of("blank identity", VALID.replace("public-step", "'  '"), null),
                Arguments.of(
                        "missing name", VALID.replace("          name: Public step\n", ""), null),
                Arguments.of(
                        "duplicate sibling ID",
                        VALID + VALID.substring(VALID.indexOf("        - id: public-step")),
                        null),
                Arguments.of(
                        "blank locator",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "click: {locator: {id: ' '}}"),
                        null),
                Arguments.of(
                        "invalid URI",
                        VALID.replace("https://example.test", "file:///private-token"),
                        null),
                Arguments.of(
                        "wrong assertion type",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "assert: {type: TEXT, operator: EQ, expected:"
                                        + " 'https://example.test'}"),
                        null),
                Arguments.of(
                        "wrong assertion operator",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "assert: {type: URL, operator: NE, expected:"
                                        + " 'https://example.test'}"),
                        null),
                Arguments.of(
                        "competing operations",
                        VALID.replace(
                                "navigate: {url: \"https://example.test\"}",
                                "{navigate: {url: 'https://example.test'}, click: {locator: {id:"
                                        + " button}}}"),
                        null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidDocuments")
    void rejectsWholeInvalidDocumentBeforeOpeningBrowser(
            String description, String yaml, Diagnostic.Reason reason) throws IOException {
        Diagnostic diagnostic = rejects(write(yaml), new YamlDefinitionLoader());
        if (reason != null) assertEquals(reason, diagnostic.reason());
        assertNotNull(diagnostic.context().position(), description);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "id: public-suite", "name: Public suite", "id: public-scenario",
                "name: Public scenario", "id: public-step", "name: Public step"
            })
    void reportsMissingOrBlankIdentityFieldsAtEachLevel(String field) throws IOException {
        String identity = field.substring(0, field.indexOf(':'));
        String parent =
                field.endsWith("suite")
                        ? "/suite"
                        : field.endsWith("scenario") ? "/suite/scenarios/0" : STEP;
        // Put sequence markers on their own line so identity removal leaves the item structural.
        String base =
                VALID.replaceFirst("(?m)^    - id:", "    -\n      id:")
                        .replaceFirst("(?m)^        - id:", "        -\n          id:");
        String absent = base.replaceFirst("(?m)^ +" + Pattern.quote(field) + "\\R", "");
        var loader = new YamlDefinitionLoader();
        var missing = rejects(write(absent), loader);
        assertEquals(MISSING_FIELD, missing.reason());
        assertEquals(parent + "/" + identity, missing.context().location());
        var blank = rejects(write(base.replace(field, identity + ": '   '")), loader);
        assertEquals(BLANK_IDENTITY, blank.reason());
        assertEquals(parent + "/" + identity, blank.context().location());
    }

    @Test
    void emitsDuplicateKeyAtTheSecondDecodedNestedKey() throws IOException {
        var diagnostic =
                rejects(
                        write(
                                VALID.replace(
                                        "{url: \"https://example.test\"}",
                                        "{url: 'https://example.test', 'url':"
                                                + " 'https://private-token.test'}")),
                        new YamlDefinitionLoader());
        assertEquals(REPEATED_KEY, diagnostic.reason());
        assertEquals(INSTRUCTION + "/navigate/url", diagnostic.context().location());
        assertEquals("public-step", diagnostic.context().step().id());
    }

    @Test
    void preservesEarlierLabelsOnMalformedFinalOperand() throws IOException {
        var diagnostic =
                rejects(
                        write(VALID + "            - navigate: {url: 'private-token\n"),
                        new YamlDefinitionLoader());
        assertEquals(MALFORMED_YAML, diagnostic.reason());
        assertTrue(diagnostic.context().location().startsWith(STEP + "/instructions/1"));
        assertEquals("public-step", diagnostic.context().step().id());
        assertNotNull(diagnostic.context().position());
    }

    @Test
    void acceptsMatchingDisplayNamesWhenSiblingIdsDiffer() throws Exception {
        String secondStep =
                VALID.substring(VALID.indexOf("        - id: public-step"))
                        .replace("public-step", "second-step");
        var definition = new YamlDefinitionLoader().load(write(VALID + secondStep));
        assertEquals(2, definition.suite().scenarios().getFirst().steps().size());
    }

    @Test
    void deniesExplicitTagsOnEveryNodeKind() throws IOException {
        try (var in = getClass().getResourceAsStream("/invalid-definitions/explicit-tags.yaml")) {
            assertNotNull(in);
            for (String snippet :
                    new String(in.readAllBytes(), StandardCharsets.UTF_8).split("(?m)^---\\R")) {
                var diagnostic = rejects(write(snippet), new YamlDefinitionLoader());
                assertEquals(EXPLICIT_TAG, diagnostic.reason());
                assertEquals(1, diagnostic.context().position().line());
            }
        }
    }

    @Test
    void locatesMissingOperandAtClosestMappingAndRetainsEnclosingLabels() throws IOException {
        var diagnostic =
                rejects(
                        write(VALID.replace("{url: \"https://example.test\"}", "{}")),
                        new YamlDefinitionLoader());
        assertEquals(INSTRUCTION + "/navigate/url", diagnostic.context().location());
        assertEquals(12, diagnostic.context().position().line());
        assertEquals("public-step", diagnostic.context().step().id());
    }

    @Test
    void locatesInvalidUrlAtOperandAndDoesNotRetainRawValue() throws IOException {
        var diagnostic =
                rejects(
                        write(VALID.replace("https://example.test", "file:///private-token")),
                        new YamlDefinitionLoader());
        assertEquals(INSTRUCTION + "/navigate/url", diagnostic.context().location());
        assertEquals("public-step", diagnostic.context().step().id());
    }

    @Test
    void locatesUnexpectedKeyAtItsMarkAndRetainsOnlyReliableLabels() throws IOException {
        var diagnostic =
                rejects(
                        write(VALID + "            - private-token: secret\n"),
                        new YamlDefinitionLoader());
        assertEquals(STEP + "/instructions/1", diagnostic.context().location());
        assertEquals(13, diagnostic.context().position().line());
        assertEquals("public-step", diagnostic.context().step().id());
        assertTrue(diagnostic.reason().text().contains("Unexpected field"));
    }

    @Test
    void marksARecognizedFieldInTheWrongMappingWithoutPublishingItsValue() throws IOException {
        var diagnostic =
                rejects(
                        write(
                                VALID.replace(
                                        "  name: Public suite",
                                        "  name: Public suite\n  expected: private-token")),
                        new YamlDefinitionLoader());
        assertEquals(UNEXPECTED_FIELD, diagnostic.reason());
        assertEquals("/suite", diagnostic.context().location());
        assertEquals(5, diagnostic.context().position().line());
    }

    @Test
    void omitsAmbiguousIdentityAfterDuplicateField() throws IOException {
        var diagnostic =
                rejects(
                        write(
                                VALID.replace(
                                        "  name: Public suite",
                                        "  name: Public suite\n  'id': private-token")),
                        new YamlDefinitionLoader());
        assertEquals(REPEATED_KEY, diagnostic.reason());
        assertNull(diagnostic.context().suite());
        assertEquals(5, diagnostic.context().position().line());
    }

    @Test
    void treatsUnavailableOrBrokenBundledSchemaAsTechnical() throws IOException {
        Path selection = write(VALID);
        for (var schema :
                java.util.List.of(
                        new SchemaValidator(() -> null),
                        new SchemaValidator(
                                () -> {
                                    throw new NumberFormatException("private-token");
                                }),
                        new SchemaValidator(
                                () ->
                                        new java.io.ByteArrayInputStream(
                                                "{ private-token"
                                                        .getBytes(StandardCharsets.UTF_8))))) {
            var failure =
                    assertThrows(
                            DefinitionLoader.Failure.class,
                            () -> new YamlDefinitionLoader(null, schema).load(selection));
            assertEquals(Outcome.TECHNICAL_ERROR, failure.result().outcome());
            assertEquals(INTERNAL_FAULT, failure.result().diagnostics().getFirst().reason());
            assertNotNull(failure.getCause());
            assertFalse(failure.result().toString().contains("private-token"));
        }
    }

    @Test
    void rejectsMalformedUtf8WithoutPublishingBytes() throws IOException {
        Path file = write(VALID);
        Files.write(file, new byte[] {(byte) 0xc3, 0x28});
        assertEquals(MALFORMED_YAML, rejects(file, new YamlDefinitionLoader()).reason());
    }

    @Test
    void boundsBytesAndCodePointsIncludingTheByteOrderMark() throws Exception {
        var loader = new YamlDefinitionLoader();
        String boundary = VALID + "#" + "x".repeat(LIMIT - VALID.length() - 1);
        assertDoesNotThrow(() -> loader.load(write(boundary)));
        assertEquals(BYTE_LIMIT, rejects(write(boundary + "x"), loader).reason());
        assertDoesNotThrow(() -> loader.load(write("\uFEFF" + boundary.substring(0, LIMIT - 3))));
        assertEquals(
                BYTE_LIMIT,
                rejects(write("\uFEFF" + boundary.substring(0, LIMIT - 2)), loader).reason());
        // The byte cap wins at the file boundary. Exercise the decoded-code-point guard directly.
        assertDoesNotThrow(() -> new YamlEventReader(boundary).read());
        var limit =
                assertThrows(
                        DefinitionLoader.Failure.class,
                        () -> new YamlEventReader(boundary + "x").read());
        assertEquals(CODE_POINT_LIMIT, limit.result().diagnostics().getFirst().reason());
    }

    @Test
    void boundsSupplementaryScalarCharactersAndNestedCollections() throws Exception {
        var loader = new YamlDefinitionLoader();
        String name = "😀".repeat(65_536);
        assertDoesNotThrow(
                () -> loader.load(write(VALID.replace("Public step", "'" + name + "'"))));
        assertEquals(
                SCALAR_LIMIT,
                rejects(write(VALID.replace("Public step", "'" + name + "😀'")), loader).reason());
        assertDoesNotThrow(
                () -> new YamlEventReader("[".repeat(64) + "null" + "]".repeat(64)).read());
        assertEquals(
                DEPTH_LIMIT,
                rejects(write("[".repeat(65) + "null" + "]".repeat(65)), loader).reason());
    }

    @Test
    void countsEveryNodeAndAdmitsTheLargestInstructionSequence() throws Exception {
        String items = "null,".repeat(19_998) + "null";
        assertDoesNotThrow(() -> new YamlEventReader("[" + items + "]").read());
        var loader = new YamlDefinitionLoader();
        assertEquals(NODE_LIMIT, rejects(write("[" + items + ",null]"), loader).reason());
        int max = (20_000 - 25) / 5;
        String entry = "            - navigate: {url: 'https://example.test'}\n";
        String largest =
                VALID.substring(0, VALID.indexOf("            - navigate:")) + entry.repeat(max);
        var definition = loader.load(write(largest));
        assertEquals(
                max,
                definition.suite().scenarios().getFirst().steps().getFirst().instructions().size());
        assertEquals(NODE_LIMIT, rejects(write(largest + entry), loader).reason());
    }

    @Test
    void deniesMissingNonregularAndOutOfBoundarySelections() throws Exception {
        Path authorized = Files.createDirectory(temp.resolve("authorized"));
        var loader = new YamlDefinitionLoader(authorized);
        assertEquals(FILE_UNAVAILABLE, rejects(write(VALID), loader).reason());
        assertEquals(FILE_UNAVAILABLE, rejects(authorized, loader).reason());
        assertEquals(
                FILE_UNAVAILABLE,
                rejects(authorized.resolve("absent-private-token"), loader).reason());
        Path inside = Files.writeString(authorized.resolve("valid"), VALID);
        assertDoesNotThrow(() -> loader.load(inside));
        assertDoesNotThrow(
                () -> loader.load(authorized.resolve("..").resolve("authorized").resolve("valid")));
    }

    @Test
    void authorizesTheResolvedTargetWhereSymbolicLinksCanBeCreated() throws IOException {
        Path authorized = Files.createDirectory(temp.resolve("authorized"));
        Path outside = write(VALID);
        Path inside = Files.writeString(authorized.resolve("valid"), VALID);
        var loader = new YamlDefinitionLoader(authorized);
        Path escape = authorized.resolve("escape");
        try {
            Files.createSymbolicLink(escape, outside);
        } catch (UnsupportedOperationException | java.nio.file.AccessDeniedException unavailable) {
            System.out.println("Symbolic link creation unavailable for this account or provider");
            return;
        } catch (java.nio.file.FileSystemException unavailable) {
            if (!System.getProperty("os.name").startsWith("Windows")) throw unavailable;
            System.out.println("Windows account could not create the symbolic link");
            return;
        }
        assertEquals(FILE_UNAVAILABLE, rejects(escape, loader).reason());
        Path allowedLink = Files.createSymbolicLink(temp.resolve("safe-link"), inside);
        assertDoesNotThrow(() -> loader.load(allowedLink));
        System.out.println("Resolved-target authorization checked with inside and outside links");
    }

    @ParameterizedTest
    @ValueSource(strings = {"\\UFFFFFFFF", "\\U80000000", "\\U00110000", "\\uZZZZ"})
    void malformedUnicodeEscapesAreYamlErrors(String escape) throws IOException {
        var diagnostic = rejects(write(withInputValue(escape)), new YamlDefinitionLoader());
        assertEquals(MALFORMED_YAML, diagnostic.reason());
        assertNotNull(diagnostic.context().position());
        assertFalse(diagnostic.toString().contains(escape.substring(1)));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"\\uD800", "\\uDC00", "\\uDC00\\uD800", "\\uD800\\uD800", "\\uD800x\\uDC00"})
    void rejectsUnpairedSurrogatesInBothScalarValuesAndKeys(String escape) throws IOException {
        var loader = new YamlDefinitionLoader();
        var value = rejects(write(withInputValue(escape)), loader);
        assertEquals(MALFORMED_YAML, value.reason());
        assertEquals(INSTRUCTION + "/input/value", value.context().location());
        var key = rejects(write(VALID + "\"" + escape + "\": private-token\n"), loader);
        assertEquals(MALFORMED_YAML, key.reason());
        assertEquals(new SourcePosition(13, 1), key.context().position());
    }

    @ParameterizedTest
    @ValueSource(strings = {"😀", "\\U0001F600", "\\uD83D\\uDE00"})
    void preservesValidSupplementaryScalarsExactly(String spelling) throws Exception {
        var definition = new YamlDefinitionLoader().load(write(withInputValue(spelling)));
        var instruction =
                definition
                        .suite()
                        .scenarios()
                        .getFirst()
                        .steps()
                        .getFirst()
                        .instructions()
                        .getFirst();
        var input = (org.uitest.core.domain.Instruction.Input) instruction;
        assertEquals("😀", input.value().value());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1000})
    void reportsRawControlPositionUsingCodePointsAcrossReaderBuffers(int padding)
            throws IOException {
        String prefix = " \uD83D\uDE00private-token";
        String yaml =
                "# "
                        + "😀".repeat(padding)
                        + "\r\n# comment\r\n#"
                        + prefix
                        + (char) 1
                        + "\n"
                        + VALID;
        var diagnostic = rejects(write(yaml), new YamlDefinitionLoader());
        assertEquals(MALFORMED_YAML, diagnostic.reason());
        assertEquals(
                new SourcePosition(3, 2 + prefix.codePointCount(0, prefix.length())),
                diagnostic.context().position());
    }

    private static String withInputValue(String spelling) {
        return VALID.replace(
                "navigate: {url: \"https://example.test\"}",
                "input: {locator: {id: user}, value: \"" + spelling + "\"}");
    }

    private Path write(String yaml) throws IOException {
        return Files.writeString(temp.resolve("private-token.yaml"), yaml);
    }

    private static Diagnostic rejects(Path file, DefinitionLoader loader) {
        var attempts = new AtomicInteger();
        var useCase =
                new RunTestFile(
                        loader,
                        new ScenarioExecutor(
                                () -> {
                                    attempts.incrementAndGet();
                                    throw new AssertionError(
                                            "Browser acquisition attempted for invalid input");
                                },
                                new BoundedPolling()));
        var result = useCase.run(file);
        assertEquals(0, attempts.get());
        assertEquals(Outcome.INVALID_INPUT, result.outcome(), result::toString);
        var diagnostic = result.diagnostics().getFirst();
        assertFalse(diagnostic.toString().contains("private-token"), diagnostic::toString);
        return diagnostic;
    }
}
