package org.uitest.yaml;

import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class SchemaValidator {
    private final Schema schema;

    SchemaValidator() {
        try (var stream =
                getClass().getResourceAsStream("/schema/0.1/test-definition.schema.json")) {
            if (stream == null) throw new IllegalStateException("Bundled schema unavailable");
            var registry =
                    SchemaRegistry.withDefaultDialect(
                            SpecificationVersion.DRAFT_2020_12,
                            b ->
                                    b.schemaLoader(
                                            l -> l.fetchRemoteResources(false).block(iri -> true)));
            schema =
                    registry.getSchema(
                            new String(stream.readAllBytes(), StandardCharsets.UTF_8),
                            InputFormat.JSON);
        } catch (IOException failure) {
            throw new IllegalStateException("Bundled schema unreadable", failure);
        }
    }

    void validate(JsonNode root, YamlEventReader reader) throws DefinitionLoader.Failure {
        var errors =
                schema.validate(
                        root,
                        context ->
                                context.executionConfig(
                                        config ->
                                                config.failFast(true)
                                                        .maxEvaluationSteps(2_000_000)
                                                        .maxEvaluationDepth(128)));
        if (!errors.isEmpty()) {
            var location = errors.iterator().next().getInstanceLocation();
            var path = new StringBuilder();
            for (int i = 0; i < location.getNameCount(); i++)
                path.append('/').append(location.getElement(i));
            throw reader.problem(Diagnostic.Reason.INVALID_STRUCTURE, path.toString(), null);
        }
    }
}
