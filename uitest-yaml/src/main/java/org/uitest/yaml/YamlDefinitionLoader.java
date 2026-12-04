package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.BYTE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.FILE_UNAVAILABLE;
import static org.uitest.core.application.Diagnostic.Reason.INTERNAL_FAULT;
import static org.uitest.core.application.Diagnostic.Reason.MALFORMED_YAML;

import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.domain.TestDefinition;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class YamlDefinitionLoader implements DefinitionLoader {
    private static final int LIMIT = 1048576;
    private static final DiagnosticContext SOURCE =
            new DiagnosticContext(true, null, null, null, null, null, null, null);
    private static final SchemaValidator BUNDLED_SCHEMA =
            new SchemaValidator(
                    () ->
                            YamlDefinitionLoader.class.getResourceAsStream(
                                    "/schema/0.1/test-definition.schema.json"));
    private final SchemaValidator schema;
    private final Path authorizedRoot;

    public YamlDefinitionLoader() {
        this(null);
    }

    public YamlDefinitionLoader(Path authorizedRoot) {
        this(authorizedRoot, BUNDLED_SCHEMA);
    }

    YamlDefinitionLoader(Path authorizedRoot, SchemaValidator schema) {
        this.authorizedRoot = authorizedRoot;
        this.schema = schema;
    }

    public TestDefinition load(Path file) throws Failure {
        byte[] bytes;
        try {
            Path target = file.toRealPath();
            if (authorizedRoot != null && !target.startsWith(authorizedRoot.toRealPath()))
                throw failure(FILE_UNAVAILABLE, SOURCE);
            if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)
                    || !Files.isReadable(target)) throw failure(FILE_UNAVAILABLE, SOURCE);
            try (var in = openResolved(target)) {
                bytes = in.readNBytes(LIMIT + 1);
            }
        } catch (IOException | SecurityException unavailable) {
            throw failure(FILE_UNAVAILABLE, SOURCE);
        }
        if (bytes.length > LIMIT) throw failure(BYTE_LIMIT, SOURCE);
        try {
            schema.requireAvailable();
            String text =
                    StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            if (text.startsWith("\uFEFF")) text = text.substring(1);
            var reader = new YamlEventReader(text);
            var root = reader.read();
            schema.validate(root, reader);
            return new SemanticValidator().map(root, reader);
        } catch (CharacterCodingException invalid) {
            throw failure(MALFORMED_YAML, SOURCE);
        } catch (RuntimeException defect) {
            throw failure(INTERNAL_FAULT, SOURCE, defect);
        }
    }

    static Failure failure(Diagnostic.Reason reason, DiagnosticContext where) {
        return failure(reason, where, null);
    }

    private static Failure failure(
            Diagnostic.Reason reason, DiagnosticContext where, Throwable cause) {
        var diagnostic = new Diagnostic(reason, where);
        return new Failure(
                new ExecutionResult(diagnostic.category().outcome(), List.of(diagnostic)), cause);
    }

    private static java.io.InputStream openResolved(Path path) throws IOException {
        try (var root = Files.newDirectoryStream(path.getRoot())) {
            if (root instanceof SecureDirectoryStream<Path> secure)
                return openRelative(secure, path, 0);
            return Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS);
        }
    }

    private static java.io.InputStream openRelative(
            SecureDirectoryStream<Path> parent, Path path, int index) throws IOException {
        Path name = path.getName(index);
        if (index + 1 == path.getNameCount())
            return java.nio.channels.Channels.newInputStream(
                    parent.newByteChannel(
                            name,
                            java.util.Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)));
        try (var child = parent.newDirectoryStream(name, LinkOption.NOFOLLOW_LINKS)) {
            return openRelative(child, path, index + 1);
        }
    }
}
