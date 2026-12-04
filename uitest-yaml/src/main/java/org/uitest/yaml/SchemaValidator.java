package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.INVALID_STRUCTURE;
import static org.uitest.core.application.Diagnostic.Reason.MISSING_FIELD;
import static org.uitest.core.application.Diagnostic.Reason.UNSUPPORTED_FIELD_VALUE;
import static org.uitest.core.application.Diagnostic.Reason.WRONG_FIELD_TYPE;

import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import org.uitest.core.application.DefinitionLoader;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

final class SchemaValidator {
    private final Schema schema;
    private final Exception compilationFailure;

    SchemaValidator(Supplier<InputStream> source) {
        Schema compiled = null;
        Exception failure = null;
        try (var stream = source.get()) {
            if (stream == null) throw new IllegalStateException("Bundled schema unavailable");
            var registry =
                    SchemaRegistry.withDefaultDialect(
                            SpecificationVersion.DRAFT_2020_12,
                            b ->
                                    b.schemaLoader(
                                            l -> l.fetchRemoteResources(false).block(iri -> true)));
            compiled =
                    registry.getSchema(
                            new String(stream.readAllBytes(), StandardCharsets.UTF_8),
                            InputFormat.JSON);
        } catch (IOException | RuntimeException invalid) {
            failure = invalid;
        }
        schema = compiled;
        compilationFailure = failure;
    }

    void requireAvailable() {
        if (compilationFailure != null)
            throw new IllegalStateException("Bundled schema unavailable", compilationFailure);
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
            var error = errors.iterator().next();
            var location = error.getInstanceLocation();
            var path = new StringBuilder();
            for (int i = 0; i < location.getNameCount(); i++) {
                var segment = location.getElement(i);
                if (segment instanceof Number || YamlEventReader.knownField(segment.toString())) {
                    path.append('/').append(segment);
                } else {
                    break;
                }
            }
            String property = error.getProperty();
            boolean knownProperty = property != null && YamlEventReader.knownField(property);
            if (error.getKeyword().equals("additionalProperties") && knownProperty)
                throw reader.unexpectedField(path + "/" + property);
            if (error.getKeyword().equals("required") && knownProperty)
                path.append('/').append(property);
            var reason =
                    switch (error.getKeyword()) {
                        case "required" -> MISSING_FIELD;
                        case "type" -> WRONG_FIELD_TYPE;
                        case "const" -> UNSUPPORTED_FIELD_VALUE;
                        default -> INVALID_STRUCTURE;
                    };
            throw reader.problem(reason, path.toString(), null);
        }
    }
}
