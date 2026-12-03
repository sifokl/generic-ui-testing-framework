package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.DEPTH_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.EXPLICIT_TAG;
import static org.uitest.core.application.Diagnostic.Reason.INVALID_STRUCTURE;
import static org.uitest.core.application.Diagnostic.Reason.MALFORMED_YAML;
import static org.uitest.core.application.Diagnostic.Reason.NODE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.REPEATED_KEY;
import static org.uitest.core.application.Diagnostic.Reason.SCALAR_LIMIT;

import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.api.lowlevel.Parse;
import org.snakeyaml.engine.v2.events.CollectionStartEvent;
import org.snakeyaml.engine.v2.events.DocumentEndEvent;
import org.snakeyaml.engine.v2.events.DocumentStartEvent;
import org.snakeyaml.engine.v2.events.Event;
import org.snakeyaml.engine.v2.events.MappingEndEvent;
import org.snakeyaml.engine.v2.events.NodeEvent;
import org.snakeyaml.engine.v2.events.ScalarEvent;
import org.snakeyaml.engine.v2.events.SequenceEndEvent;
import org.snakeyaml.engine.v2.events.SequenceStartEvent;
import org.snakeyaml.engine.v2.events.StreamEndEvent;
import org.snakeyaml.engine.v2.events.StreamStartEvent;
import org.snakeyaml.engine.v2.nodes.Tag;
import org.snakeyaml.engine.v2.resolver.JsonScalarResolver;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

final class YamlEventReader {
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
    private static final Set<String> FIELDS =
            Set.of(
                    "version",
                    "suite",
                    "id",
                    "name",
                    "scenarios",
                    "steps",
                    "instructions",
                    "navigate",
                    "input",
                    "click",
                    "assert",
                    "url",
                    "locator",
                    "value",
                    "type",
                    "operator",
                    "expected");
    private final Map<String, DiagnosticContext.SourcePosition> marks = new HashMap<>();
    private final JsonScalarResolver resolver = new JsonScalarResolver();
    private final Iterator<Event> events;
    private int nodes;
    private JsonNode document;

    YamlEventReader(String text) {
        events =
                new Parse(
                                LoadSettings.builder()
                                        .setUseMarks(true)
                                        .setCodePointLimit(1048576)
                                        .build())
                        .parseString(text)
                        .iterator();
    }

    JsonNode read() throws DefinitionLoader.Failure {
        require(StreamStartEvent.class);
        require(DocumentStartEvent.class);
        document = node(events.next(), "", 0);
        require(DocumentEndEvent.class);
        require(StreamEndEvent.class);
        return document;
    }

    private void require(Class<? extends Event> kind) throws DefinitionLoader.Failure {
        Event e = events.next();
        if (!kind.isInstance(e)) throw problem(MALFORMED_YAML, "", e);
    }

    private JsonNode node(Event e, String path, int depth) throws DefinitionLoader.Failure {
        if (++nodes > 20000) throw problem(NODE_LIMIT, path, e);
        e.getStartMark()
                .ifPresent(
                        m ->
                                marks.put(
                                        path,
                                        new DiagnosticContext.SourcePosition(
                                                m.getLine() + 1, m.getColumn() + 1)));
        rejectExplicitTag(e, path);
        if (e instanceof NodeEvent n && n.getAnchor().isPresent())
            throw problem(MALFORMED_YAML, path, e);
        if (e instanceof ScalarEvent scalar) {
            String value = scalar.getValue();
            if (value.codePointCount(0, value.length()) > 65536)
                throw problem(SCALAR_LIMIT, path, e);
            var tag = resolver.resolve(value, scalar.isPlain());
            if (tag.equals(Tag.STR)) return JSON.stringNode(value);
            if (tag.equals(Tag.NULL)) return JSON.nullNode();
            if (tag.equals(Tag.BOOL)) return JSON.booleanNode(Boolean.parseBoolean(value));
            // Numeric operands are outside this grammar. Preserve the JSON type without unbounded
            // conversion.
            return JSON.numberNode(0);
        }
        if (!(e instanceof CollectionStartEvent)) throw problem(MALFORMED_YAML, path, e);
        if (depth >= 64) throw problem(DEPTH_LIMIT, path, e);
        if (e instanceof SequenceStartEvent) {
            var array = JSON.arrayNode();
            for (Event item = events.next();
                    !(item instanceof SequenceEndEvent);
                    item = events.next())
                array.add(node(item, path + "/" + array.size(), depth + 1));
            return array;
        }
        var object = JSON.objectNode();
        for (Event key = events.next(); !(key instanceof MappingEndEvent); key = events.next()) {
            if (!(key instanceof ScalarEvent)) {
                rejectExplicitTag(key, path);
                throw problem(MALFORMED_YAML, path, key);
            }
            var saved = marks.get(path);
            JsonNode field = node(key, path, depth + 1);
            marks.put(path, saved);
            if (!field.isString()) throw problem(MALFORMED_YAML, path, key);
            String name = field.stringValue();
            if (!FIELDS.contains(name)) throw problem(INVALID_STRUCTURE, path, key);
            if (object.has(name)) throw problem(REPEATED_KEY, path + "/" + name, key);
            object.set(name, node(events.next(), path + "/" + name, depth + 1));
        }
        return object;
    }

    private void rejectExplicitTag(Event event, String path) throws DefinitionLoader.Failure {
        if (event instanceof ScalarEvent scalar && scalar.getTag().isPresent()
                || event instanceof CollectionStartEvent collection
                        && collection.getTag().isPresent())
            throw problem(EXPLICIT_TAG, path, event);
    }

    DefinitionLoader.Failure problem(Diagnostic.Reason reason, String path, Event event) {
        var mark =
                event == null
                        ? marks.get(path)
                        : event.getStartMark()
                                .map(
                                        m ->
                                                new DiagnosticContext.SourcePosition(
                                                        m.getLine() + 1, m.getColumn() + 1))
                                .orElse(null);
        var suite = document == null ? null : document.get("suite");
        var scenario = ancestor(path, "/suite/scenarios/");
        String steps = "/suite/scenarios/0/steps/";
        var step = ancestor(path, steps);
        return YamlDefinitionLoader.failure(
                reason,
                new DiagnosticContext(
                        true,
                        path.startsWith("/suite") ? identity(suite) : null,
                        identity(scenario),
                        identity(step),
                        path,
                        mark,
                        null,
                        null));
    }

    private JsonNode ancestor(String path, String prefix) {
        if (document == null || !path.startsWith(prefix)) return null;
        int next = path.indexOf('/', prefix.length());
        return document.at(next < 0 ? path : path.substring(0, next));
    }

    private static org.uitest.core.domain.EntityIdentity identity(JsonNode node) {
        if (node == null || !node.path("id").isString() || !node.path("name").isString())
            return null;
        String id = node.get("id").stringValue();
        String name = node.get("name").stringValue();
        return id.isBlank() || name.isBlank()
                ? null
                : new org.uitest.core.domain.EntityIdentity(id, name);
    }
}
