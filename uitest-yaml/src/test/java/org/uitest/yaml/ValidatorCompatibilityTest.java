package org.uitest.yaml;

import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorCompatibilityTest {
    private final SchemaRegistry registry = SchemaRegistry.withDefaultDialect(
            SpecificationVersion.DRAFT_2020_12,
            builder -> builder.schemaLoader(loader -> loader.fetchRemoteResources(false).block(iri -> true)));

    @Test
    void schemaValidatesTheParsedYamlTree() {
        Schema schema = registry.getSchema("""
                {"$defs":{"label":{"type":"string"}},"type":"object","required":["label"],
                 "properties":{"label":{"$ref":"#/$defs/label"}}}
                """, InputFormat.JSON);
        Load yaml = new Load(LoadSettings.builder().build());
        JsonMapper mapper = new JsonMapper();
        JsonNode accepted = mapper.valueToTree(yaml.loadFromString("label: example"));
        JsonNode rejected = mapper.valueToTree(yaml.loadFromString("label: 17"));

        assertTrue(schema.validate(accepted).isEmpty());
        assertFalse(schema.validate(rejected).isEmpty());
    }

    @Test
    void registryDeniesExternalSchemaReferences(@TempDir Path directory) throws IOException {
        Path external = Files.writeString(directory.resolve("external.json"), "{}");
        String reference = "{\"$ref\":\"" + external.toUri() + "\"}";
        assertThrows(com.networknt.schema.SchemaException.class, () -> registry
                .getSchema(reference, InputFormat.JSON)
                .validate(new JsonMapper().createObjectNode()));
    }
}
