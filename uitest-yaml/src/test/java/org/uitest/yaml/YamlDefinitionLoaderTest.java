package org.uitest.yaml;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.Outcome;
import org.uitest.core.domain.Instruction;

import java.nio.file.Files;
import java.nio.file.Path;

class YamlDefinitionLoaderTest {
    @TempDir Path directory;
    static final String VALID =
            """
            version: "0.1"
            suite:
              id: s
              name: Suite
              scenarios:
              - id: a
                name: A
                steps:
                - id: st
                  name: Step
                  instructions:
                  - input: {locator: {id: ' a '}, value: ' 001 '}
            """;
    final DefinitionLoader loader = new YamlDefinitionLoader();

    @Test
    void canonicalExampleContainsTheFiveOperationsInDeclarationOrder() throws Exception {
        var suite = loader.load(Path.of("../examples/login.yaml")).suite();
        var operations =
                suite.scenarios().getFirst().steps().stream()
                        .flatMap(step -> step.instructions().stream())
                        .map(Object::getClass)
                        .toList();
        assertEquals(
                java.util.List.of(
                        Instruction.Navigate.class,
                        Instruction.Input.class,
                        Instruction.Input.class,
                        Instruction.Click.class,
                        Instruction.Assert.class),
                operations);
    }

    Path file(String yaml) throws Exception {
        return Files.writeString(directory.resolve("input"), yaml);
    }

    @Test
    void preservesParsedStringAndLocatorExactly() throws Exception {
        var definition = loader.load(file(VALID));
        var input =
                (Instruction.Input)
                        definition
                                .suite()
                                .scenarios()
                                .getFirst()
                                .steps()
                                .getFirst()
                                .instructions()
                                .getFirst();
        assertEquals(" 001 ", input.value().value());
        assertEquals(" a ", input.locator().id());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "version: !!str '0.1'",
                "version: 0.1",
                "version: '1'",
                "version: &v '0.1'",
                "!!str version: '0.1'",
                "version: '0.1'\n'version': '0.1'",
                "alien: secret",
                "version: !foo '0.1'"
            })
    void rejectsUnsupportedDataBeforePublishing(String line) throws Exception {
        invalid(VALID.replace("version: \"0.1\"", line));
    }

    void invalid(String yaml) throws Exception {
        var failure = assertThrows(DefinitionLoader.Failure.class, () -> loader.load(file(yaml)));
        assertEquals(Outcome.INVALID_INPUT, failure.result().outcome());
        assertFalse(failure.result().toString().contains("secret"));
    }

    @Test
    void rejectsMultipleDocumentsAndInvalidFinalInstruction() throws Exception {
        invalid(VALID + "---\n{}");
        invalid(VALID + "      - execute: {secret: 1}");
        invalid(VALID.replace("id: st", "id: ' '"));
        invalid(VALID.replace("value: ' 001 '", "value: {$ref: secret}"));
    }

    @Test
    void scalarAndFileLimitsAreInclusive() throws Exception {
        String scalar = "x".repeat(65536);
        assertDoesNotThrow(() -> loader.load(file(VALID.replace(" 001 ", scalar))));
        invalid(VALID.replace(" 001 ", scalar + "x"));
        String padded = VALID + "#" + "x".repeat(1048576 - VALID.length() - 1);
        assertDoesNotThrow(() -> loader.load(file(padded)));
        invalid(padded + "x");
    }

    @Test
    void unreadableSelectionIsClassified() {
        var failure = assertThrows(DefinitionLoader.Failure.class, () -> loader.load(directory));
        assertEquals(
                Diagnostic.Category.FILE_INPUT,
                failure.result().diagnostics().getFirst().category());
    }

    @Test
    void depthAndNodeBudgetsIncludeTheirUpperBoundary() throws Exception {
        assertDoesNotThrow(
                () -> new YamlEventReader("[".repeat(64) + "null" + "]".repeat(64)).read());
        var depth =
                assertThrows(
                        DefinitionLoader.Failure.class,
                        () -> new YamlEventReader("[".repeat(65) + "null" + "]".repeat(65)).read());
        assertEquals(
                Diagnostic.Category.RESOURCE_LIMIT,
                depth.result().diagnostics().getFirst().category());
        String values = "null,".repeat(19998) + "null";
        assertDoesNotThrow(() -> new YamlEventReader("[" + values + "]").read());
        var count =
                assertThrows(
                        DefinitionLoader.Failure.class,
                        () -> new YamlEventReader("[" + values + ",null]").read());
        assertEquals(
                Diagnostic.Category.RESOURCE_LIMIT,
                count.result().diagnostics().getFirst().category());
    }

    @Test
    void schemaAdmitsLargestSequenceOfMinimalInstructionsWithinNodeBudget() throws Exception {
        String prefix = VALID.substring(0, VALID.indexOf("      - input"));
        String item = "      - navigate: {url: 'http://localhost'}\n";
        // 26 enclosing nodes and five nodes per navigate entry.
        int entries = (20000 - 26) / 5;
        var definition = loader.load(file(prefix + item.repeat(entries)));
        assertEquals(
                entries,
                definition.suite().scenarios().getFirst().steps().getFirst().instructions().size());
    }

    @Test
    void restrictedSelectionRejectsOutsideTargets() throws Exception {
        Path authorized = Files.createDirectory(directory.resolve("authorized"));
        Path outside = file(VALID);
        var restricted = new YamlDefinitionLoader(authorized);
        var failure = assertThrows(DefinitionLoader.Failure.class, () -> restricted.load(outside));
        assertEquals(
                Diagnostic.Category.FILE_INPUT,
                failure.result().diagnostics().getFirst().category());
        assertDoesNotThrow(
                () -> restricted.load(Files.writeString(authorized.resolve("selected"), VALID)));
    }

    @Test
    void explicitTagOnCollectionKeyReceivesTheExplicitTagReason() throws Exception {
        var selected = file("? !!seq [secret]\n: value\n");
        var failure = assertThrows(DefinitionLoader.Failure.class, () -> loader.load(selected));
        var diagnostic = failure.result().diagnostics().getFirst();
        assertEquals(Diagnostic.Reason.EXPLICIT_TAG, diagnostic.reason());
        assertEquals(1, diagnostic.context().position().line());
        assertFalse(diagnostic.toString().contains("secret"));
    }

    @Test
    void schemaReferencesAndExplicitCollectionTagsCannotSelectResources() throws Exception {
        invalid(VALID + "$schema: file:///secret\n");
        invalid(VALID.replace("suite:\n", "suite: !!map\n"));
        invalid(VALID.replace("scenarios:\n", "scenarios: !!seq\n"));
    }
}
