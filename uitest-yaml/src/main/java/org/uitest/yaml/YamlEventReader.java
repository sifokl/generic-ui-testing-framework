package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.CODE_POINT_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.DEPTH_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.EXPLICIT_TAG;
import static org.uitest.core.application.Diagnostic.Reason.MALFORMED_YAML;
import static org.uitest.core.application.Diagnostic.Reason.NODE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.REPEATED_KEY;
import static org.uitest.core.application.Diagnostic.Reason.SCALAR_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.UNEXPECTED_FIELD;

import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.common.CharConstants;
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
import org.snakeyaml.engine.v2.exceptions.Mark;
import org.snakeyaml.engine.v2.exceptions.MarkedYamlEngineException;
import org.snakeyaml.engine.v2.exceptions.ReaderException;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;
import org.snakeyaml.engine.v2.nodes.Tag;
import org.snakeyaml.engine.v2.parser.ParserImpl;
import org.snakeyaml.engine.v2.resolver.JsonScalarResolver;
import org.snakeyaml.engine.v2.scanner.ScannerImpl;
import org.snakeyaml.engine.v2.scanner.StreamReader;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.domain.EntityIdentity;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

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
    private static final Pattern ENTITY_PATH =
            Pattern.compile("^(/suite)(?:(/scenarios/[0-9]+)(/steps/[0-9]+)?)?(?:/|$)");
    private static final Pattern INSTRUCTION_PATH =
            Pattern.compile(
                    "^/suite/scenarios/[0-9]+/steps/[0-9]+/instructions/([0-9]+)(?:/(navigate|input|click|assert)(?:/|$))?");
    private final Map<String, DiagnosticContext.SourcePosition> marks = new HashMap<>();
    private final Map<String, DiagnosticContext.SourcePosition> keyMarks = new HashMap<>();
    private final Set<String> ambiguousIdentities = new HashSet<>();
    private final JsonScalarResolver resolver = new JsonScalarResolver();
    private final String text;
    private final StreamReader source;
    private final Iterator<Event> events;
    private final boolean codePointLimitExceeded;
    private int nodes;
    private JsonNode document;

    YamlEventReader(String text) {
        this.text = text;
        codePointLimitExceeded = text.codePointCount(0, text.length()) > 1_048_576;
        var settings = LoadSettings.builder().setUseMarks(true).build();
        source =
                new StreamReader(
                        settings,
                        new StringReader(text) {
                            @Override
                            public int read(char[] buffer, int offset, int length)
                                    throws IOException {
                                // Engine 3.0.1 can overrun its buffer when a read splits a
                                // surrogate pair.
                                mark(length);
                                int count = super.read(buffer, offset, length);
                                if (count > 1
                                        && Character.isHighSurrogate(buffer[offset + count - 1])) {
                                    reset();
                                    skip(--count);
                                }
                                return count;
                            }
                        });
        events = new ParserImpl(settings, source);
    }

    JsonNode read() throws DefinitionLoader.Failure {
        if (codePointLimitExceeded) throw problem(CODE_POINT_LIMIT, "", null);
        require(StreamStartEvent.class);
        require(DocumentStartEvent.class);
        Event root = next("");
        if (root instanceof ScalarEvent scalar
                && scalar.isPlain()
                && scalar.getValue().isEmpty()
                && scalar.getTag().isEmpty()) throw eventProblem(MALFORMED_YAML, "", root);
        node(root, "", 0, value -> document = value);
        require(DocumentEndEvent.class);
        require(StreamEndEvent.class);
        return document;
    }

    private void require(Class<? extends Event> kind) throws DefinitionLoader.Failure {
        Event e = next("");
        if (!kind.isInstance(e)) throw eventProblem(MALFORMED_YAML, "", e);
    }

    private Event next(String path) throws DefinitionLoader.Failure {
        try {
            return events.next();
        } catch (MarkedYamlEngineException invalid) {
            throw problem(
                    MALFORMED_YAML,
                    path,
                    invalid.getProblemMark()
                            .or(invalid::getContextMark)
                            .map(YamlEventReader::position)
                            .orElse(null));
        } catch (ReaderException invalid) {
            throw problem(MALFORMED_YAML, path, sourcePosition(invalid.getPosition()));
        } catch (YamlEngineException invalid) {
            throw problem(MALFORMED_YAML, path, null);
        } catch (NumberFormatException failure) {
            // The pinned scanner parses eight hex digits in a Unicode escape as a signed int.
            if (!isUnicodeEscapeOverflow(failure)) throw failure;
            throw problem(
                    MALFORMED_YAML,
                    path,
                    source.getMark().map(YamlEventReader::position).orElse(null));
        }
    }

    private static boolean isUnicodeEscapeOverflow(NumberFormatException failure) {
        StackTraceElement[] frames = failure.getStackTrace();
        for (int i = 1; i < frames.length; i++) {
            var origin = frames[i];
            var conversion = frames[i - 1];
            if (origin.getClassName().equals(ScannerImpl.class.getName())
                    && origin.getMethodName().equals("scanFlowScalarNonSpaces")
                    && conversion.getClassName().equals(Integer.class.getName())
                    && conversion.getMethodName().equals("parseInt")) return true;
        }
        return false;
    }

    private DiagnosticContext.SourcePosition sourcePosition(int codePointIndex) {
        if (codePointIndex < 0) return null;
        int line = 1;
        int column = 1;
        // ReaderException positions count code points. Match StreamReader's CRLF and BOM handling.
        for (int offset = 0; offset < text.length(); ) {
            if (codePointIndex-- == 0) return new DiagnosticContext.SourcePosition(line, column);
            int cp = text.codePointAt(offset);
            offset += Character.charCount(cp);
            if (CharConstants.LINEBR.has(cp)
                    || cp == '\r' && (offset == text.length() || text.charAt(offset) != '\n')) {
                line++;
                column = 1;
            } else if (cp != '\uFEFF') {
                column++;
            }
        }
        return null;
    }

    private void node(Event e, String path, int depth, Consumer<JsonNode> attach)
            throws DefinitionLoader.Failure {
        count(path, e);
        e.getStartMark().ifPresent(mark -> marks.put(path, position(mark)));
        rejectExplicitTag(e, path);
        if (e instanceof NodeEvent n && n.getAnchor().isPresent())
            throw eventProblem(MALFORMED_YAML, path, e);
        if (e instanceof ScalarEvent scalar) {
            attach.accept(scalar(scalar, path));
            return;
        }
        if (!(e instanceof CollectionStartEvent)) throw eventProblem(MALFORMED_YAML, path, e);
        if (depth >= 64) throw eventProblem(DEPTH_LIMIT, path, e);
        if (e instanceof SequenceStartEvent) {
            var array = JSON.arrayNode();
            attach.accept(array);
            while (true) {
                String itemPath = path + "/" + array.size();
                Event item = next(itemPath);
                if (item instanceof SequenceEndEvent) return;
                node(item, itemPath, depth + 1, array::add);
            }
        }
        var object = JSON.objectNode();
        attach.accept(object);
        for (Event key = next(path); !(key instanceof MappingEndEvent); key = next(path)) {
            count(path, key);
            rejectExplicitTag(key, path);
            if (!(key instanceof ScalarEvent scalar) || scalar.getAnchor().isPresent())
                throw eventProblem(MALFORMED_YAML, path, key);
            JsonNode field = scalar(scalar, path);
            if (!field.isString() || field.stringValue().equals("<<"))
                throw eventProblem(MALFORMED_YAML, path, key);
            String name = field.stringValue();
            if (!FIELDS.contains(name)) throw eventProblem(UNEXPECTED_FIELD, path, key);
            String fieldPath = path + "/" + name;
            if (object.has(name)) {
                if (name.equals("id") || name.equals("name")) ambiguousIdentities.add(path);
                throw eventProblem(REPEATED_KEY, fieldPath, key);
            }
            key.getStartMark().ifPresent(mark -> keyMarks.put(fieldPath, position(mark)));
            node(next(fieldPath), fieldPath, depth + 1, value -> object.set(name, value));
        }
    }

    private void count(String path, Event event) throws DefinitionLoader.Failure {
        if (++nodes > 20_000) throw eventProblem(NODE_LIMIT, path, event);
    }

    private JsonNode scalar(ScalarEvent scalar, String path) throws DefinitionLoader.Failure {
        String value = scalar.getValue();
        if (value.codePointCount(0, value.length()) > 65_536)
            throw eventProblem(SCALAR_LIMIT, path, scalar);
        // codePoints() combines valid pairs and leaves each isolated surrogate detectable.
        if (value.codePoints()
                .anyMatch(cp -> cp >= Character.MIN_SURROGATE && cp <= Character.MAX_SURROGATE))
            throw eventProblem(MALFORMED_YAML, path, scalar);
        var tag = resolver.resolve(value, scalar.isPlain());
        if (tag.equals(Tag.STR)) return JSON.stringNode(value);
        if (tag.equals(Tag.NULL)) return JSON.nullNode();
        if (tag.equals(Tag.BOOL)) return JSON.booleanNode(Boolean.parseBoolean(value));
        // The grammar rejects numbers. Preserve the type without converting an unbounded literal.
        return JSON.numberNode(0);
    }

    private void rejectExplicitTag(Event event, String path) throws DefinitionLoader.Failure {
        if (event instanceof ScalarEvent scalar && scalar.getTag().isPresent()
                || event instanceof CollectionStartEvent collection
                        && collection.getTag().isPresent())
            throw eventProblem(EXPLICIT_TAG, path, event);
    }

    static boolean knownField(String token) {
        return FIELDS.contains(token);
    }

    private static DiagnosticContext.SourcePosition position(Mark mark) {
        return new DiagnosticContext.SourcePosition(mark.getLine() + 1, mark.getColumn() + 1);
    }

    private DefinitionLoader.Failure eventProblem(
            Diagnostic.Reason reason, String path, Event event) {
        return problem(
                reason, path, event.getStartMark().map(YamlEventReader::position).orElse(null));
    }

    DefinitionLoader.Failure unexpectedField(String propertyPath) {
        String parent = propertyPath.substring(0, propertyPath.lastIndexOf('/'));
        return problem(UNEXPECTED_FIELD, parent, keyMarks.get(propertyPath));
    }

    DefinitionLoader.Failure problem(
            Diagnostic.Reason reason, String path, DiagnosticContext.SourcePosition mark) {
        if (mark == null) mark = nearestMark(path);
        var entity = ENTITY_PATH.matcher(path);
        EntityIdentity suite = null;
        EntityIdentity scenario = null;
        EntityIdentity step = null;
        if (entity.find()) {
            suite = identity(entity.group(1));
            if (entity.group(2) != null) scenario = identity(entity.group(1) + entity.group(2));
            if (entity.group(3) != null)
                step = identity(entity.group(1) + entity.group(2) + entity.group(3));
        }
        var instructionPath = INSTRUCTION_PATH.matcher(path);
        Integer instruction = null;
        DiagnosticContext.Operation operation = null;
        if (instructionPath.find()) {
            instruction = Integer.parseInt(instructionPath.group(1)) + 1;
            if (instructionPath.group(2) != null)
                operation =
                        DiagnosticContext.Operation.valueOf(
                                instructionPath.group(2).toUpperCase(java.util.Locale.ROOT));
        }
        return YamlDefinitionLoader.failure(
                reason,
                new DiagnosticContext(
                        true, suite, scenario, step, path, mark, instruction, operation));
    }

    private DiagnosticContext.SourcePosition nearestMark(String path) {
        String current = path;
        while (!marks.containsKey(current) && !current.isEmpty()) {
            current = current.substring(0, current.lastIndexOf('/'));
        }
        return marks.get(current);
    }

    private EntityIdentity identity(String path) {
        if (document == null || ambiguousIdentities.contains(path)) return null;
        var node = document.at(path);
        if (!node.path("id").isString() || !node.path("name").isString()) return null;
        String id = node.get("id").stringValue();
        String name = node.get("name").stringValue();
        return id.isBlank() || name.isBlank() ? null : new EntityIdentity(id, name);
    }
}
