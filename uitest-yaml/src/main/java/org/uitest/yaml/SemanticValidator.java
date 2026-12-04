package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.BLANK_IDENTITY;
import static org.uitest.core.application.Diagnostic.Reason.BLANK_LOCATOR;
import static org.uitest.core.application.Diagnostic.Reason.DUPLICATE_ID;
import static org.uitest.core.application.Diagnostic.Reason.INVALID_URL;
import static org.uitest.core.domain.Instruction.Assert;
import static org.uitest.core.domain.Instruction.AssertionType;
import static org.uitest.core.domain.Instruction.Click;
import static org.uitest.core.domain.Instruction.ComparisonOperator;
import static org.uitest.core.domain.Instruction.Input;
import static org.uitest.core.domain.Instruction.Navigate;

import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.domain.DirectLocator;
import org.uitest.core.domain.DslVersion;
import org.uitest.core.domain.EntityIdentity;
import org.uitest.core.domain.HttpUrl;
import org.uitest.core.domain.Instruction;
import org.uitest.core.domain.LiteralText;
import org.uitest.core.domain.TestDefinition;
import org.uitest.core.domain.TestScenario;
import org.uitest.core.domain.TestStep;
import org.uitest.core.domain.TestSuite;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

final class SemanticValidator {
    private static EntityIdentity identity(JsonNode node, String path, YamlEventReader reader)
            throws DefinitionLoader.Failure {
        String id = text(node, "id");
        String name = text(node, "name");
        if (id.isBlank()) throw reader.problem(BLANK_IDENTITY, path + "/id", null);
        if (name.isBlank()) throw reader.problem(BLANK_IDENTITY, path + "/name", null);
        return new EntityIdentity(id, name);
    }

    private static String text(JsonNode node, String key) {
        return node.get(key).stringValue();
    }

    TestDefinition map(JsonNode root, YamlEventReader reader) throws DefinitionLoader.Failure {
        var suite = root.get("suite");
        var suiteId = identity(suite, "/suite", reader);
        var scenario = suite.get("scenarios").get(0);
        var scenarioId = identity(scenario, "/suite/scenarios/0", reader);
        var steps = new ArrayList<TestStep>();
        var ids = new HashSet<String>();
        for (var step : scenario.get("steps")) {
            String stepPath = "/suite/scenarios/0/steps/" + steps.size();
            var stepId = identity(step, stepPath, reader);
            if (!ids.add(stepId.id())) throw reader.problem(DUPLICATE_ID, stepPath + "/id", null);
            var instructions = new ArrayList<Instruction>();
            for (var instruction : step.get("instructions")) {
                String path = stepPath + "/instructions/" + instructions.size();
                instructions.add(operation(instruction, path, reader));
            }
            steps.add(new TestStep(stepId, instructions));
        }
        return new TestDefinition(
                DslVersion.parse(text(root, "version")),
                new TestSuite(suiteId, List.of(new TestScenario(scenarioId, steps))));
    }

    private Instruction operation(JsonNode instruction, String path, YamlEventReader reader)
            throws DefinitionLoader.Failure {
        String key = instruction.propertyNames().iterator().next();
        var operands = instruction.get(key);
        String operationPath = path + "/" + key;
        return switch (key) {
            case "navigate" ->
                    new Navigate(url(text(operands, "url"), operationPath + "/url", reader));
            case "input" ->
                    new Input(
                            locator(operands, operationPath, reader),
                            new LiteralText(text(operands, "value")));
            case "click" -> new Click(locator(operands, operationPath, reader));
            case "assert" ->
                    new Assert(
                            AssertionType.valueOf(text(operands, "type")),
                            ComparisonOperator.valueOf(text(operands, "operator")),
                            url(text(operands, "expected"), operationPath + "/expected", reader));
            default -> throw new IllegalStateException("Unexpected validated operation");
        };
    }

    private DirectLocator locator(JsonNode operands, String path, YamlEventReader reader)
            throws DefinitionLoader.Failure {
        String id = text(operands.get("locator"), "id");
        if (id.isBlank()) throw reader.problem(BLANK_LOCATOR, path + "/locator/id", null);
        return new DirectLocator(id);
    }

    private HttpUrl url(String value, String path, YamlEventReader reader)
            throws DefinitionLoader.Failure {
        try {
            return new HttpUrl(value);
        } catch (IllegalArgumentException invalid) {
            throw reader.problem(INVALID_URL, path, null);
        }
    }
}
