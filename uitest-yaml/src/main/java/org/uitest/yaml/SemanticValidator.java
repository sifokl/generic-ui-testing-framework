package org.uitest.yaml;

import static org.uitest.core.domain.Instruction.Assert;
import static org.uitest.core.domain.Instruction.AssertionType;
import static org.uitest.core.domain.Instruction.Click;
import static org.uitest.core.domain.Instruction.ComparisonOperator;
import static org.uitest.core.domain.Instruction.Input;
import static org.uitest.core.domain.Instruction.Navigate;

import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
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

final class SemanticValidator {
    private static EntityIdentity identity(JsonNode node) {
        return new EntityIdentity(text(node, "id"), text(node, "name"));
    }

    private static String text(JsonNode node, String key) {
        return node.get(key).stringValue();
    }

    TestDefinition map(JsonNode root, YamlEventReader reader) throws DefinitionLoader.Failure {
        String path = "/suite";
        try {
            var suite = root.get("suite");
            var suiteId = identity(suite);
            path += "/scenarios/0";
            var scenario = suite.get("scenarios").get(0);
            var scenarioId = identity(scenario);
            var steps = new ArrayList<TestStep>();
            var ids = new java.util.HashSet<String>();
            for (var step : scenario.get("steps")) {
                String stepPath = "/suite/scenarios/0/steps/" + steps.size();
                path = stepPath;
                var stepId = identity(step);
                if (!ids.add(stepId.id())) throw new IllegalArgumentException();
                var instructions = new ArrayList<Instruction>();
                for (var instruction : step.get("instructions")) {
                    path = stepPath + "/instructions/" + instructions.size();
                    instructions.add(operation(instruction));
                }
                steps.add(new TestStep(stepId, instructions));
            }
            return new TestDefinition(
                    DslVersion.parse(text(root, "version")),
                    new TestSuite(suiteId, java.util.List.of(new TestScenario(scenarioId, steps))));
        } catch (IllegalArgumentException invalid) {
            throw reader.problem(Diagnostic.Reason.INVALID_DEFINITION, path, null);
        }
    }

    private Instruction operation(JsonNode instruction) {
        String key = instruction.propertyNames().iterator().next();
        var operands = instruction.get(key);
        return switch (key) {
            case "navigate" -> new Navigate(new HttpUrl(text(operands, "url")));
            case "input" -> new Input(locator(operands), new LiteralText(text(operands, "value")));
            case "click" -> new Click(locator(operands));
            case "assert" ->
                    new Assert(
                            AssertionType.valueOf(text(operands, "type")),
                            ComparisonOperator.valueOf(text(operands, "operator")),
                            new HttpUrl(text(operands, "expected")));
            default -> throw new IllegalStateException("Unexpected validated operation");
        };
    }

    private DirectLocator locator(JsonNode operands) {
        return new DirectLocator(text(operands.get("locator"), "id"));
    }
}
